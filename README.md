# Timbre

![Status: WIP](https://img.shields.io/badge/status-WIP-orange)
![License: GPLv3](https://img.shields.io/badge/license-GPLv3-blue)
![Kotlin Multiplatform](https://img.shields.io/badge/Kotlin-Multiplatform-7F52FF)
![Compose Multiplatform](https://img.shields.io/badge/Compose-Multiplatform-4285F4)

> **Work in Progress:** Timbre is under active development. Features, module APIs, and storage schemas are still evolving.

A cross-platform music player built with **Kotlin Multiplatform (KMP)** and **Compose Multiplatform**, targeting **Android** (`playstore` and `foss` flavors), **Desktop (JVM)**, and **iOS**.

## Android Flavors

- **`foss`**: 100% FOSS dependencies (`dependenciesInfo` disabled for F-Droid), zero Play Services / Firebase / Sentry / telemetry, external extension support.
- **`playstore`**: Google Cast, crash reporting, and Android runtime diagnostics (`ApplicationStartInfo`, `ApplicationExitInfo`, `ProfilingManager`, `JankStats`); zero dynamic class loading.

Flavor boundaries and release classpaths are enforced automatically by Konsist (`:architecture-tests`) and Dropbox Dependency Guard.

## Project Structure

- [`app/android/`](./app/android): Android entrypoint (`playstore` & `foss` flavors, Baseline/Startup profiles, `debug.keystore`, Dependency Guard)
- [`app/desktop/`](./app/desktop): Desktop (JVM) entrypoint (Dependency Guard)
- [`app/ios/`](./app/ios): iOS Xcode host linking `:app:shared`
- [`app/shared/`](./app/shared): Shared Compose root (`TimbreApp`) and Metro DI graph
- [`benchmarks/`](./benchmarks): Android Macrobenchmarks & Baseline/Startup Profile generator
- [`feature/`](./feature): Feature modules (`library`, `player`)
- [`source/`](./source): Music source implementations (`local`)
- [`core/`](./core): Shared KMP core modules (`audio`, `common`, `data`, `database`, `designsystem`, `model`, `navigation`, `preferences`, `resources`, `source`, `ui`)
- [`extension-api/`](./extension-api): Standalone zero-dependency KMP music source contract
- [`architecture-tests/`](./architecture-tests): Konsist architecture, flavor isolation, and convention guardrails
- [`build-logic/`](./build-logic): Gradle convention plugins
- [`docs/`](./docs): Platform compliance documentation (e.g. [Android foreground services](./docs/foreground-services.md))

## Development

### Setup

This repository uses [`mise`](https://mise.jdx.dev/) for toolchains and tasks, and [`hk`](https://hk.jdx.dev/) for git hooks.

```sh
mise trust
mise install
```

`mise install` installs JDK 21 (Temurin), `hk`, and `pkl`, and automatically configures git hooks (`pre-commit`, `commit-msg`, `pre-push`). You can re-run setup anytime with `mise run setup`.

### Common Tasks

Run `mise tasks` to see all available tasks.

```sh
# Run & Build
mise run android:build             # Assemble Android Playstore debug APK
mise run android:build:foss        # Assemble Android FOSS debug APK
mise run android:install           # Install Android Playstore debug APK
mise run android:install:foss      # Install Android FOSS debug APK
mise run desktop:run               # Run Desktop (JVM) app
mise run ios:open                  # Open iOS project in Xcode

# Profiles & Benchmarks (connected Android device)
mise run android:profile:foss      # Generate FOSS Baseline & Startup Profiles
mise run android:profile:playstore # Generate Playstore Baseline & Startup Profiles
mise run android:benchmark:foss    # Run FOSS Macrobenchmarks
mise run android:benchmark:playstore # Run Playstore Macrobenchmarks

# Quality & Tests
mise run format                    # Format code (ktfmt) and apply GPLv3 headers (Spotless)
mise run lint                      # Run Detekt, ktfmtCheck, and Spotless checks
mise run lint:types                # Run type-resolved Detekt across all targets
mise run lint:android              # Run Android Lint (Playstore debug)
mise run test                      # Run JVM, Android host, and architecture tests
mise run test:arch                 # Run Konsist architecture guardrail tests
mise run deps:check                # Verify Android (playstore/foss) & Desktop dependency baselines
mise run check                     # Run all hk checks across the repo
mise run ci                        # Run full local CI suite
```

### Code Quality & Git Hooks

- **Formatting:** `ktfmt` (`kotlinLangStyle`, 100 chars) + [`.editorconfig`](./.editorconfig)
- **License headers:** Spotless (GNU GPLv3)
- **Static analysis:** Detekt 2.0 (`warningsAsErrors: true`) + Compose rules ([`config/detekt/detekt.yml`](./config/detekt/detekt.yml))
- **Architecture & dependency guardrails:** Konsist (`:architecture-tests`) and Dropbox Dependency Guard (`mise run deps:check`)
- **Coverage:** Kover (`mise run coverage`)
- **Commits:** Conventional Commits enforced by `commit-msg` hook

## License

Licensed under the [GNU General Public License v3.0](./LICENSE).
