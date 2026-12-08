(ns sum.core.calculator
  "Business logic: pure functions, no JavaFX."
  (:require [clojure.string :as str]))

(defn parse-number
  "Parse user text into a number, or nil when it isn't one."
  [text]
  (let [clean (str/replace (str/trim (str text)) "," ".")]
    (when (re-matches #"-?\d+(\.\d+)?" clean)
      (parse-double clean))))

(defn add
  "Add two numbers typed by the user."
  [a b]
  (let [x (parse-number a)
        y (parse-number b)]
    (if (and x y)
      {:ok (+ x y)}
      {:error "Both fields must be numbers"})))
