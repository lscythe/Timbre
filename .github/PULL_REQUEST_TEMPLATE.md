## Summary

<!-- What this PR changes and why. Link related issues (e.g., Closes #123). -->

## Type of Change

- [ ] Feature (`feat`)
- [ ] Bug fix (`fix`)
- [ ] Refactor (`refactor`)
- [ ] Performance (`perf`)
- [ ] Tests (`test`)
- [ ] Build / CI / Tooling (`build`, `ci`, `chore`)
- [ ] Documentation (`docs`)

## Affected Scope

- [ ] `:app:android` (`playstore` / `foss`)
- [ ] `:app:desktop`
- [ ] `app/ios`
- [ ] `:app:shared`
- [ ] `:feature:*`
- [ ] `:core:*`
- [ ] `:source:*`
- [ ] `:extension-api`
- [ ] `:benchmarks` / Baseline & Startup Profiles
- [ ] `:architecture-tests`
- [ ] `build-logic` / CI / Config

## Changes

<!-- The key changes, grouped by module or area. -->

-

## Verification

- [ ] `mise run lint` (ktfmt, Spotless GPLv3 headers, Detekt)
- [ ] `mise run lint:types` (type-resolved Detekt)
- [ ] `mise run test` (JVM, Android host, Konsist architecture, `playstore` & `foss` unit tests)
- [ ] `mise run deps:check` (Dependency Guard baselines; run `deps:baseline` and review the diff if the classpath changed on purpose)
- [ ] Platform builds verified (`playstore`, `foss`, Desktop, iOS as applicable)
- [ ] Checked on a device or emulator (for UI, playback or platform changes)
- [ ] Flavor isolation preserved (no Play Services, Firebase or Sentry in `foss`; no external extension loader in `playstore`)

### If applicable

- [ ] Database schema change ships a `.sqm` migration for existing installs
- [ ] Foreground service or manifest change documented in `docs/foreground-services.md`
- [ ] New or changed architecture rules covered in `:architecture-tests` and `AGENTS.md`

## Screenshots / Recordings

<!-- Optional: before/after screenshots or recordings for UI changes. -->
