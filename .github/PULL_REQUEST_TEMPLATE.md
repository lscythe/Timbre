## Summary

<!-- Describe what this PR changes and why. Link any related issues (e.g., Closes #123). -->

## Type of Change

- [ ] Feature (`feat`)
- [ ] Bug fix (`fix`)
- [ ] Refactor (`refactor`)
- [ ] Build / CI / Tooling (`build`, `ci`, `chore`)
- [ ] Documentation (`docs`)

## Affected Scope

- [ ] `:app:android` (`playstore` / `foss`)
- [ ] `:app:desktop`
- [ ] `app/ios`
- [ ] `:app:shared`
- [ ] `:core:*`
- [ ] `:extension-api`
- [ ] `build-logic` / CI / Config

## Changes

<!-- Summarize the key changes in this PR. -->

-

## Verification

- [ ] `hk check --all` (ktfmt, Spotless GPLv3 headers, Detekt, file hygiene)
- [ ] `mise run lint:types` (type-resolved Detekt)
- [ ] `mise run test` (JVM, Android host, `playstore` & `foss` unit tests)
- [ ] Platform builds verified (`playstore`, `foss`, Desktop, iOS as applicable)
- [ ] Flavor isolation preserved (no Play Services/Sentry in `foss`; no external extension loader in `playstore`)

## Screenshots / Recordings

<!-- Optional: attach before/after screenshots or recordings for UI changes. -->
