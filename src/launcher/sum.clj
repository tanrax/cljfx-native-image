(ns launcher.sum
  "Native entry point. Initialized at build time: it only starts JavaFX and
  loads the app at run time."
  ;; Clojure namespaces cljfx needs: loaded at build time.
  (:require [clojure.set]
            [clojure.string])
  (:import [javafx.application Application Platform]
           [javafx.scene Parent]
           [javafx.scene.control Button Label TextField]
           [javafx.stage Window])
  (:gen-class))

(gen-class :name launcher.App
           :extends javafx.application.Application
           :prefix "app-")

(defn- on-fx-thread
  "Run `f` on the JavaFX thread and return its result."
  [f]
  (let [result (promise)]
    (Platform/runLater #(deliver result (try (f) (catch Throwable t t))))
    @result))

(defn- root ^Parent []
  (.getRoot (.getScene ^Window (first (Window/getWindows)))))

(defn- smoke-test
  "Type two numbers, press the button and check the label. Exit with 0 when
  the result is right, 1 otherwise."
  []
  (future
    (Thread/sleep 3000)
    (on-fx-thread #(let [[a b] (vec (.lookupAll (root) ".text-field"))]
                     (.setText ^TextField a "2")
                     (.setText ^TextField b "3.5")
                     (.fire ^Button (.lookup (root) ".button"))))
    (Thread/sleep 1000)
    (let [text (on-fx-thread #(.getText ^Label (.lookup (root) ".label")))]
      (println "Smoke test:" text)
      (System/exit (if (= "Result: 5.5" text) 0 1)))))

(defn app-start [_ _stage]
  ((requiring-resolve 'sum.infra.ui/start!))
  (when (System/getenv "SUM_SMOKE_TEST")
    (smoke-test)))

(defn -main [& args]
  (System/setProperty "cljfx.skip-javafx-initialization" "true")
  (Application/launch (Class/forName "launcher.App") (into-array String args)))
