(ns sum.infra.ui
  "Desktop interface with cljfx."
  (:require [cljfx.api :as fx]
            [sum.core.calculator :as calculator]))

(def *state
  (atom {:a "" :b "" :result ""}))

(defn format-result [{:keys [ok error]}]
  (or error (str "Result: " ok)))

(defn handle [{:keys [event/type fx/event field]}]
  (case type
    ::type (swap! *state assoc field event)
    ::add (let [{:keys [a b]} @*state]
            (swap! *state assoc :result (format-result (calculator/add a b))))))

(defn root [{:keys [a b result]}]
  {:fx/type :stage
   :showing true
   :title "Sum"
   :scene {:fx/type :scene
           :root {:fx/type :v-box
                  :padding 20
                  :spacing 10
                  :children [{:fx/type :text-field
                              :prompt-text "First number"
                              :text a
                              :on-text-changed {:event/type ::type :field :a}}
                             {:fx/type :text-field
                              :prompt-text "Second number"
                              :text b
                              :on-text-changed {:event/type ::type :field :b}}
                             {:fx/type :button
                              :text "Add"
                              :on-action {:event/type ::add}}
                             {:fx/type :label
                              :text result}]}}})

(def renderer
  (fx/create-renderer
   :middleware (fx/wrap-map-desc #'root)
   :opts {:fx.opt/map-event-handler #'handle}))

(defn start! []
  (fx/mount-renderer *state renderer))

(defn -main [& _]
  (start!))
