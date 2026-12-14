---
title: Play Store and FOSS builds
description: Timbre for Android comes in two builds. Here is how they differ.
section: Project
order: 1
icon: app
---

Both builds are the same player with the same library, playback and promises: no account, no ads, no analytics and no location. They differ only in what each app store allows and expects.

| | Google Play build | FOSS build |
| --- | --- | --- |
| Where to get it | Google Play (planned) | GitHub releases and F-Droid (planned) |
| Package name | `dev.lscythe.app.timbre` | `dev.lscythe.app.timbre.foss` |
| Crash reports | Sent to Sentry (planned) | Never |
| Google Cast | Planned | Not included |
| Community extensions | Not included | Planned |
| Google libraries | Allowed | None at all |

## Why two builds

Google Play does not allow apps to load code that was not reviewed with the app, so the Play build cannot run community extensions. F-Droid only accepts apps built entirely from free software, so the FOSS build leaves out Google libraries, Google Cast and crash reporting.

The difference is enforced by the build itself. Automated checks fail if a Google or crash-reporting library reaches the FOSS build, or if code-loading reaches the Play build.

## Which one to pick

If you want community extensions, or want an app that sends nothing at all, use the FOSS build. If you want updates through Google Play and, later, casting to a Chromecast, use the Play build. Because the package names differ, you can install both.
