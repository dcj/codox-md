(ns codox.md.build
  "Build-time helper for generating Markdown docs into JAR resources.

   Uses tools.build's create-basis to resolve the CONSUMING PROJECT's
   dependencies and source paths, then loads them into the current JVM via
   DynamicClassLoader. That is what the classloader is for: codox LOADS each
   namespace it documents, and a `clojure -T:build` JVM has the build alias's
   dependencies rather than the project's, so the project's own runtime deps
   have to be put in front of it.

   CODOX ITSELF IS A DECLARED DEPENDENCY SINCE 0.3.0 and no longer arrives
   that way. Before then this library's pom named Clojure alone while
   `generate-docs` resolved codox at runtime, so a consumer's `:build` alias
   never named it and `clojure -Stree` could not show it. In process that
   worked; in a child JVM `require` resolved against the loader already
   captured and failed with \"Could not locate codox/main__init.class\".

   Usage from build.clj:
     (doc/generate-docs {:lib lib :version version ...})"
  (:require [clojure.java.io :as io]
            [clojure.tools.build.api :as b])
  (:import [clojure.lang DynamicClassLoader]))

(def ^:private codox-deps
  "Codox and a compatible tools.namespace, added to the PROJECT's basis.

   Both are declared dependencies of this library since 0.3.0, so a consumer
   already has them; they are still named here because the basis built below is
   the consuming project's, and codox has to be reachable from the classloader
   that loads that project's namespaces as well as from the build's own.

   Codox 0.10.8 depends on tools.namespace 0.2.11 and a tools.build JVM has
   1.5.0 already loaded, so 1.5.0 is pinned to keep the older one from winning."
  {'codox/codox                       {:mvn/version "0.10.8"}
   'org.clojure/tools.namespace       {:mvn/version "1.5.0"}})

(defn- load-project-deps!
  "Resolve the project's deps + Codox via create-basis, then add all
   classpath roots to a DynamicClassLoader on the current thread."
  [source-paths]
  (let [basis (b/create-basis {:extra {:deps codox-deps}})
        roots (:classpath-roots basis)
        parent (.getContextClassLoader (Thread/currentThread))
        dcl    (DynamicClassLoader. parent)]
    (.setContextClassLoader (Thread/currentThread) dcl)
    ;; Add all resolved classpath entries
    (doseq [root roots]
      (.addURL dcl (.toURL (.toURI (io/file root)))))
    ;; Add source paths (for Codox to require namespaces)
    (doseq [p source-paths]
      (.addURL dcl (.toURL (.toURI (io/file p)))))))

(defn generate-docs
  "Generate Markdown API docs into target/doc-resources/.

   Resolves the project's dependencies and Codox via create-basis,
   loads them into the current JVM, then runs Codox with the
   Markdown writer.

   Opts:
     :lib          - qualified symbol, e.g. 'io.github.dcj/clj-oa3
     :version      - version string
     :description  - library description (optional)
     :source-paths - vector of source dirs (default [\"src\"])
     :source-uri   - source link template (optional)
                     Supports {filepath}, {line}, {version}, {git-commit}
     :doc-paths    - vector of guide dirs (default [\"doc\"])

   Writes to target/doc-resources/docs/<group-id>/<artifact-id>/"
  [{:keys [lib version description source-paths source-uri doc-paths]
    :or {source-paths ["src"] doc-paths ["doc"]}}]
  (load-project-deps! source-paths)
  ;; codox is a declared dependency since 0.3.0, so this resolves against the
  ;; build's own classpath and no longer depends on load-project-deps! having
  ;; installed a classloader. That is what makes doc generation work in a child
  ;; JVM as well as in process.
  (require 'codox.main)
  (let [codox-generate (resolve 'codox.main/generate-docs)
        group          (or (namespace lib) (name lib))
        artifact       (name lib)
        out-path       (str "target/doc-resources/docs/" group "/" artifact)]
    (codox-generate
     {:language     :clojure
      :name         (str lib)
      :version      version
      :description  (or description "")
      :source-paths source-paths
      :doc-paths    doc-paths
      :output-path  out-path
      :writer       'codox.writer.markdown/write-docs
      :source-uri   source-uri})))
