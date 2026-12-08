# Sum

Two inputs, a button and a result: a minimal [cljfx](https://github.com/cljfx/cljfx) app compiled to a native executable with GraalVM for macOS, Linux and Windows.

```sh
clojure -M:run            # JVM
clojure -T:build native   # native executable in target/ (GraalVM 25; on Linux, under xvfb-run)
SUM_SMOKE_TEST=1 target/sum
```
