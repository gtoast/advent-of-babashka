(ns new-day
  (:require
   [babashka.cli :as cli]
   [babashka.curl :as curl]
   [babashka.fs :as fs]
   [clojure.java.io :as io]
   [clojure.string :as str]))

(defn strip-leading-zero [day]
  (str/replace day #"^0" ""))

(defn ensure-leading-zero [day]
  (if (= 1 (count day))
    (str "0" day)
    day))

(defn new-day
  {:org.babashka/cli {:coerce {:day :string
                               :year :string
                               :part :string}}}
  [{:keys [year day part]
    :or {year "26" part "1"}}]
  (when-not day
    (binding [*out* *err*]
      (println "Error: --day is required. Example: aoc-bb new-day --year 26 --day 1"))
    (System/exit 1))
  (let [new-year (str "aoc" year)
        day-number day
        new-day (str "day"
                     (ensure-leading-zero day-number) "-part" part)
        day01 (slurp (io/resource "aoc22/day01.cljc"))
        replaced (str/replace day01 "aoc22" new-year)
        replaced (str/replace replaced "day01" new-day)]
    (fs/create-dirs (fs/path "src" new-year))
    (fs/create-dirs (fs/path "resources" new-year))
    (let [new-day-resource (fs/file "resources" new-year (str new-day ".txt"))]
      (if-not (fs/exists? new-day-resource)
        (if-let [session (System/getenv "AOC_SESSION")]
          (let [input-url (format "https://adventofcode.com/20%s/day/%s/input" year (strip-leading-zero day-number))]
            (println "Retrieving input from" input-url)
            (let [body (:body (curl/get input-url {:headers {"Cookie" (str "session=" session)
                                                             "User-Agent" "github.com/borkdude/advent-of-babashka-template by michielborkent@gmail.com"}}))]
              (spit new-day-resource body)))
          (do (println "Tip: set the AOC_SESSION environment variable to the Advent of Code session cookie to retrieve your input automatically!")
              (println "For now, a copy of the input of day 1 is copied as a stub.")
              (spit new-day-resource (slurp (io/resource "aoc22/day01.txt")))))
        (println (format "File %s already exists." (str new-day-resource)))))
    (let [new-day (fs/file "src" new-year (str new-day ".cljc"))]
      (if-not (fs/exists? new-day)
        (spit new-day replaced)
        (println (format "File %s/%s already exists." new-year new-day))))))

(defn part2
  {:org.babashka/cli {:coerce {:day :string
                               :year :string}}}
  [{:keys [year day]
    :or {year "26"}}]
  (when-not day
    (binding [*out* *err*]
      (println "Error: --day is required. Example: aoc-bb part2 --year 26 --day 1"))
    (System/exit 1))
  (let [new-year (str "aoc" year)
        day-number day
        part1 (str "day" (ensure-leading-zero day-number) "-part1")
        part2 (str "day" (ensure-leading-zero day-number) "-part2")
        day01 (slurp (fs/file "src" new-year (str part1 ".cljc")))
        replaced (str/replace day01 part1 part2)]
    (fs/create-dirs (fs/path "src" new-year))
    (let [new-day (fs/file "src" new-year (str part2 ".cljc"))]
      (if-not (fs/exists? new-day)
        (spit new-day replaced)
        (println (format "File %s/%s already exists." new-year new-day))))))

(defn help [_]
  (println "Usage: aoc-bb <command> [options]")
  (println)
  (println "Commands:")
  (println "  new-day  --day <day> [--year 26] [--part 1]  Generate stub & fetch input for a day")
  (println "  part2    --day <day> [--year 26]             Generate part 2 stub from part 1")
  (println "  help                                         Show this help"))

(def dispatch-table
  [{:cmds ["new-day"] :fn (comp new-day :opts) :coerce {:day :string :year :string :part :string}}
   {:cmds ["part2"]   :fn (comp part2 :opts)   :coerce {:day :string :year :string}}
   {:cmds []          :fn help}])

(defn -main [& args]
  (cli/dispatch dispatch-table args))
