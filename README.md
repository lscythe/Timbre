# Timbre

A Kotlin Multiplatform & Compose Multiplatform application targeting Android, Desktop (JVM), and iOS.

## Project Structure

- [`app/android/`](./app/android) — Android app entry point (`playstore` and `foss` flavors)
- [`app/desktop/`](./app/desktop) — Desktop (JVM) app entry point
- [`app/ios/`](./app/ios) — iOS Xcode project entry point
- [`app/shared/`](./app/shared) — Shared root shell and Metro DI graph
- [`extension-api/`](./extension-api) — Standalone KMP music source contract
- [`core/`](./core) — Shared KMP core modules (`model`, `common`, `navigation`, `preferences`, `database`, `designsystem`, `resources`, `source`)
- [`architecture-tests/`](./architecture-tests) — Konsist architecture & module boundary guardrail tests
- [`build-logic/`](./build-logic) — Gradle convention plugins

## Development

### Setup

This repository uses [`mise`](https://mise.jdx.dev/) for toolchains and tasks, and [`hk`](https://hk.jdx.dev/) for git hooks.

```sh
mise trust
mise install
```

`mise install` installs JDK 21 (Temurin), `hk`, and `pkl`, and automatically configures git hooks (`pre-commit`, `commit-msg`, `pre-push`). You can also re-run setup anytime with `mise run setup`.

### Common Tasks

Run `mise tasks` to see all available tasks.

```sh
# Run / Build
mise run android:build        # Assemble Android Playstore debug APK
mise run android:build:foss   # Assemble Android FOSS debug APK
mise run desktop:run          # Run Desktop (JVM) app
mise run ios:open             # Open iOS project in Xcode

# Quality & Tests
mise run format               # Format code (ktfmt) and apply GPLv3 headers (Spotless)
mise run lint                 # Run Detekt, ktfmtCheck, and Spotless checks
mise run lint:types           # Run Detekt with type resolution across all targets
mise run test                 # Run shared JVM, Android host, and architecture tests
mise run test:arch            # Run Konsist architecture guardrail tests
mise run deps:check           # Verify Android (playstore/foss) & Desktop dependency baselines
mise run check                # Run all hk checks across the repo
mise run ci                   # Run full local CI suite
```

### Code Quality & Git Hooks

- **Formatting**: `ktfmt` (`kotlinLangStyle`) + [`.editorconfig`](./.editorconfig)
- **License headers**: Spotless (GNU GPLv3)
- **Static analysis**: Detekt 2.0 + Compose rules ([`config/detekt/detekt.yml`](./config/detekt/detekt.yml))
- **Architecture & dependency guardrails**: Konsist (`:architecture-tests`) and Dropbox Dependency Guard (`mise run deps:check`)
- **Coverage**: Kover (`mise run coverage`)
- **Commits**: Conventional Commits enforced by `commit-msg` hook

## License

Licensed under the [GNU General Public License v3.0](./LICENSE).
