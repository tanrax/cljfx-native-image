(ns build
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [clojure.tools.build.api :as b])
  (:import [java.io File]
           [java.nio.file Files]))

(def class-dir "target/classes")

(def fx-namespaces
  "cljfx components used by the views (:fx/type)."
  '[cljfx.fx.stage cljfx.fx.scene cljfx.fx.v-box
    cljfx.fx.text-field cljfx.fx.button cljfx.fx.label])

(def windows? (str/starts-with? (System/getProperty "os.name") "Windows"))

(defn host-classifier
  "JavaFX classifier of the machine running the build."
  []
  (let [os (str/lower-case (System/getProperty "os.name"))
        arm? (= "aarch64" (System/getProperty "os.arch"))]
    (cond
      (str/includes? os "win") "win"
      (str/includes? os "mac") (if arm? "mac-aarch64" "mac")
      :else (if arm? "linux-aarch64" "linux"))))

(defn classpath
  "Classpath without the JavaFX jars of other platforms."
  []
  (let [roots (:classpath-roots (b/create-basis {:project "deps.edn" :aliases [:native]}))]
    (remove (fn [root]
              (when-let [[_ c] (re-find #"-(mac-aarch64|mac|win|linux-aarch64|linux)\.jar$" root)]
                (not= c (host-classifier))))
            roots)))

(defn sh! [& args]
  (let [{:keys [exit]} (b/process {:command-args args})]
    (when-not (zero? exit)
      (throw (ex-info "Command failed" {:args args})))))

(defn aot
  "Compile the launcher, the app and the cljfx components. JavaFX must be
  available here: cljfx touches controls while loading."
  [roots]
  (let [script (io/file "target/compile.clj")]
    (io/make-parents script)
    (spit script (pr-str `(do (binding [*compile-path* ~class-dir
                                        *compile-files* true
                                        *warn-on-reflection* true]
                                (require '~'launcher.sum '~'sum.infra.ui
                                         ~@(map (fn [n] `'~n) fx-namespaces)))
                              (System/exit 0))))
    (io/make-parents (io/file class-dir "x"))
    (sh! (str (System/getProperty "java.home") "/bin/java")
         "-Dclojure.compiler.direct-linking=true"
         "--enable-native-access=ALL-UNNAMED"
         "-cp" (str/join File/pathSeparator (cons "src" roots))
         "clojure.main" (str script))))

(defn class-name [path]
  (-> path (str/replace "\\" "/") (str/replace #"\.class$" "") (str/replace "/" ".")))

(defn referenced-classes
  "Class names written inside a compiled class: Clojure resolves them with
  Class/forName when the namespace loads."
  [file]
  (->> (String. (Files/readAllBytes (.toPath file)) "ISO-8859-1")
       (re-seq #"(?:java|javax|javafx|jdk|com\.sun|clojure|cljfx|sum|launcher)\.[A-Za-z0-9_.$]+")
       (remove #(str/ends-with? % "."))))

(defn write-metadata
  "Register for reflection every compiled class and every class they name."
  []
  (let [files (->> (file-seq (io/file class-dir))
                   (filter #(str/ends-with? (str %) ".class")))
        compiled (map #(class-name (subs (str %) (inc (count class-dir)))) files)
        types (sort (set (concat compiled (mapcat referenced-classes files))))
        entry #(if (= % "launcher.App")
                 "{\"type\": \"launcher.App\", \"methods\": [{\"name\": \"<init>\", \"parameterTypes\": []}]}"
                 (str "{\"type\": \"" % "\"}"))
        file (io/file class-dir "META-INF/native-image/sum/reachability-metadata.json")]
    (io/make-parents file)
    (spit file (str "{\"reflection\": [\n" (str/join ",\n" (map entry types)) "\n],\n"
                    "\"resources\": [{\"glob\": \"cljfx/**/*__init.class\"},\n"
                    "              {\"glob\": \"sum/**/*__init.class\"}]}\n"))))

(defn native [_]
  (b/delete {:path "target"})
  (let [roots (classpath)
        image-roots (remove #{"src"} roots)]
    (aot roots)
    (write-metadata)
    (apply sh! (cond-> [(str (System/getProperty "java.home") "/bin/native-image" (when windows? ".cmd"))
                        "-cp" (str/join File/pathSeparator (cons class-dir image-roots))
                        "--initialize-at-build-time=clojure,launcher"
                        "--enable-native-access=ALL-UNNAMED"
                        "--no-fallback"
                        "-o" "target/sum"]
                 ;; Windows: a GUI program, without a console window
                 windows? (conj "-H:NativeLinkerOption=/SUBSYSTEM:WINDOWS"
                                "-H:NativeLinkerOption=/ENTRY:mainCRTStartup")
                 true (conj "launcher.sum")))))
