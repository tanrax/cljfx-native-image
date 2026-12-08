# cljfx native-image

A minimal desktop app in Clojure with [cljfx](https://github.com/cljfx/cljfx) (JavaFX), compiled with GraalVM `native-image` into a single executable for macOS, Linux and Windows. Users don't need Java installed.

Two inputs, a button and a label with the sum:

![The app on macOS adding 2 and 3.5](screenshot.png)

## Requirements

- [Clojure CLI](https://clojure.org/guides/install_clojure).
- GraalVM 25 (it includes `native-image`). On macOS: `brew install --cask graalvm-jdk@25`.
- Linux: `build-essential zlib1g-dev libgtk-3-dev libxtst-dev libxxf86vm-dev libgl1-mesa-dev libpango1.0-dev xvfb`.
- Windows: Visual Studio 2022 Build Tools with the C++ workload.

## Usage

Run it on the JVM:

```sh
clojure -M:run
```

Build the native executable (`target/sum`, or `target/sum.exe` on Windows) with GraalVM as `JAVA_HOME`:

```sh
clojure -T:build native
```

On Linux, JavaFX starts while compiling, so it needs a display. Without one, use `xvfb-run -a clojure -T:build native`.

`native-image` only builds for the system it runs on: build on each operating system.

## Smoke test

Missing native-image metadata only shows up at run time. With `SUM_SMOKE_TEST`, the executable types two numbers, presses the button, checks the result and exits with 0, or 1 when something fails:

```sh
SUM_SMOKE_TEST=1 target/sum
```

## How it works

- `src/sum/core`: business logic, pure functions without JavaFX.
- `src/sum/infra/ui.clj`: the cljfx interface.
- `src/launcher/sum.clj`: entry point of the native executable. It is initialized at build time, starts JavaFX with `Application/launch` and loads the interface at run time.
- `build.clj`: AOT compiles the app and the cljfx components it uses, writes the reflection metadata Clojure needs and runs `native-image`. JavaFX is linked statically with [StaticFX](https://github.com/HebiRobotics/jfx-static-feature).

The GitHub Actions workflows (`.github/workflows/`) build the executable on macOS, Linux and Windows and run the smoke test on each one. On Linux, it also runs on clean Ubuntu 24.04 and Debian 12 containers without Java.

## Contributing

Contributions are welcome! Please see the [contribution guidelines](https://git.andros.dev/andros/contribute) for instructions on how to submit issues or pull requests.
