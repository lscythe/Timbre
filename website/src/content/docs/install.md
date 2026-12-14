---
title: Install Timbre
description: What you need, and how to get Timbre onto your phone today.
section: Getting started
order: 1
icon: download
---

Timbre is in active development and has no public release yet. Until the first one, the way to try it is to build it from source. It takes a few minutes and a computer.

## What you need

- An Android phone or emulator running **Android 7.0 or newer**.
- A computer with **JDK 21** and **Android Studio**, or the [mise](https://mise.jdx.dev) tool, which installs the right JDK for you.
- A USB cable, or wireless debugging turned on, to install onto a phone.

## Build and install

```sh
git clone https://github.com/lscythe/Timbre.git
cd Timbre
./gradlew :app:android:installFossDebug
```

This installs the FOSS build, which has no Google services and sends nothing anywhere. To install the Google Play build instead, run `./gradlew :app:android:installPlaystoreDebug`. The two builds have different package names, so both can sit on the same phone. [Play Store and FOSS builds](../builds/) explains how they differ.

## When releases arrive

Signed APKs will be published on the [GitHub releases page](https://github.com/lscythe/Timbre/releases). Google Play and F-Droid listings are planned after that. The [download page](../../download/) will always show where to get the current version.
