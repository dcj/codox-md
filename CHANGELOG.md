# Changelog

Notable changes to [`com.dcj/codox-md`](https://clojars.org/com.dcj/codox-md). The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/); the project is pre-1.0, so a minor bump is the strongest compatibility signal available and is used for a change a consumer must notice.

Published under two group ids. `io.github.dcj/codox-md` holds 0.1.0 alone; every version since, 0.1.0 included, is `com.dcj/codox-md`.

## [0.4.0] - 2026-12-20

### Added

- **This file.** 0.3.0 changed what every consumer of this library resolves and the only record of it was a commit message. The `browjure` session had by then taken the dependency across eight repositories, so the change was reaching consumers faster than any account of it.

  It is at the repository root and is not embedded in the jar, which matches the convention in the sibling libraries: `doc/*.md` ships as `guides/` and the changelog does not.

## [0.3.0] - 2026-12-19

### Changed

- **`codox/codox` and `org.clojure/tools.namespace` are declared dependencies.** They were real dependencies of every consumer's build before this, and no consumer's alias named them.

  `codox.md.build/generate-docs` resolved codox 0.10.8 itself, pushed it onto a fresh `DynamicClassLoader`, made that the thread's context classloader, and only then required `codox.main`. So `clojure -Stree` could not show codox at all, in an alias that otherwise states what the build needs.

  **It worked in process and failed in a child JVM.** The `browjure` session ran doc generation in a child, to stop a shadow-cljs server holding the build JVM open, and `require` resolved against the loader already captured:

  ```
  Could not locate codox/main__init.class, codox/main.clj or codox/main.cljc
  ```

  Declaring codox puts it in the published pom, so a consumer gets it on the real classpath. Confirmed by that session after this release: four repositories whose `docs` runs in a child JVM, static pins removed, builds green. **Declaring the dependency is sufficient for the child-JVM shape**; nothing further was hiding behind the classloader.

  **`tools.namespace` 1.5.0 had to move with codox.** codox 0.10.8 depends on 0.2.11 and a `tools.build` JVM has 1.5.0 loaded already, so declaring codox alone would have brought the older one in transitively. That pin lived inside `codox-deps` with a comment explaining it, which is the only reason it was carried across.

  **The `DynamicClassLoader` stays and is not what changed.** `load-project-deps!` exists because codox LOADS each namespace it documents, and a `clojure -T:build` JVM holds the build alias's dependencies rather than the project's, so the project's own runtime deps still have to be put in front of it. What is no longer true is that the classloader is what makes codox reachable.

- The `:test` and `:nrepl` aliases no longer name codox. The root declares it once.

## [0.2.0] - 2026-04-27

### Added

- `build-provenance` in the build pipeline, so the jar carries `META-INF/com.dcj/codox-md/build-provenance.{edn,json}` beside its embedded `docs/com.dcj/codox-md/*.md`. The library now follows both conventions it advocates.
- The `md-docs` shields.io badge convention, for libraries that embed Markdown docs this way.

## [0.1.0] - 2026-03-22

### Added

- First release: a Codox writer that emits Markdown, and `codox.md.build`, a build-time helper that generates it into jar resources during `clojure -T:build`.
- MIT license in the pom.

[0.4.0]: https://github.com/dcj/codox-md/releases/tag/v0.4.0
[0.3.0]: https://github.com/dcj/codox-md/releases/tag/v0.3.0
[0.2.0]: https://github.com/dcj/codox-md/releases/tag/v0.2.0
[0.1.0]: https://github.com/dcj/codox-md/releases/tag/v0.1.0
