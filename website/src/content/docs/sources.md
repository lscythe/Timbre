---
title: Sources
description: Where Timbre can play music from today, and what is on the way.
section: Using Timbre
order: 1
inApp: Library
icon: server
---

A source is somewhere Timbre finds music. Every source feeds the same library, so search, playlists and the queue work the same wherever a song comes from.

## Supported sources

| Source | What it plays | You need | Status |
| --- | --- | --- | --- |
| This phone | Music files on the phone | Permission to read audio | Available |
| OpenSubsonic | Your whole library on Navidrome, Gonic and other OpenSubsonic servers | Server address and sign-in | In development |
| Jellyfin | Your whole music library | Server address and sign-in | Planned |
| Plex | Music libraries on your Plex Media Server | Server address and sign-in | Planned |
| Live radio | Internet radio stations | Nothing | Planned |

## Music on this phone

Timbre reads FLAC, WAV, MP3 and the other formats your phone can decode. It reads tags and embedded artwork during the scan, and plays files directly from storage without copying them.

If a song cannot play, Timbre says why: the file may have moved, its storage may be disconnected, or its format may not be supported on this device.

## Music servers

Support for OpenSubsonic servers such as Navidrome is being built now. When it lands, you will add a server with its address and your user name and password, and its music will appear in the library next to the songs on your phone.

Some home servers only have a plain `http://` address. Timbre allows those on your home network by default. For any other address, you need to change the setting in Settings, Sources. Either way, sign-in and music travel unencrypted on such a connection, so prefer `https://` whenever your server offers it. The [privacy policy](../../privacy/) has more detail.

## Lyrics

Timbre shows the lyrics saved with your music. If you turn on lyrics lookup, it can also get them from Unison and LRCLIB, and from Better Lyrics in the FOSS build. Found lyrics are saved on your phone. The [privacy policy](../../privacy/) says what the lookup sends.

## Adding more sources

OpenSubsonic, Jellyfin and Plex are built in, in both builds. The FOSS build will also be able to load community extensions for other services. See the [roadmap](../roadmap/) for what comes next.
