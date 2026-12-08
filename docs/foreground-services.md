# Android 14+ Foreground Service Declarations & Justification

Android 14 (API 34+) and Google Play Policy require every foreground service to declare a specific `android:foregroundServiceType`, request the matching `FOREGROUND_SERVICE_*` permission, and provide a Play Console justification under **App content -> Foreground service permissions**.

## Declared Foreground Services

| Service Component                                                                                         | `foregroundServiceType` | Manifest Permissions                                                                              | Trigger & Scope                                                                                                                                                                   |
|-----------------------------------------------------------------------------------------------------------|-------------------------|---------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `dev.lscythe.app.timbre.core.audio.TimbrePlaybackService` (`androidx.media3.session.MediaSessionService`) | `mediaPlayback`         | `android.permission.FOREGROUND_SERVICE`<br>`android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Starts only when the user explicitly plays audio; shows a persistent Media3 playback notification with transport controls and tap-to-return (`MainActivity` in `singleTop` mode). |

No other foreground service types (such as `dataSync` or `connectedDevice`) are declared in the manifest until features requiring them are implemented.

## Lifecycle & User Control Guarantees

- **User-initiated start:** `TimbrePlaybackService` enters the foreground only when the user initiates audio playback (tapping a track or pressing Play). It is never started on app launch or in the background without user action.
- **Persistent visibility:** Media3 `MediaSessionService` posts an ongoing media playback notification showing track metadata and Play/Pause/Skip controls. Tapping the notification resumes `MainActivity` via `MediaSession.Builder.setSessionActivity`.
- **Automatic teardown:** When playback is paused, stopped, or finishes and the user removes Timbre from Recents, `TimbrePlaybackService.onTaskRemoved` stops the service (`stopSelf()`). `onDestroy()` releases the `ExoPlayer` and `MediaSession` instances.
- **Audio focus & noisy output handling:** `ExoPlayer` is configured with `USAGE_MEDIA` / `AUDIO_CONTENT_TYPE_MUSIC`, automatic audio focus handling, and `setHandleAudioBecomingNoisy(true)` (auto-pauses when headphones disconnect).

## Google Play Console Declaration Text (`mediaPlayback`)

Use the following justification when completing the **Foreground service permissions** form in Play Console:

> **Core functionality:** Timbre is a music player app. Its primary user-facing feature is playing audio tracks (such as local FLAC, MP3, AAC, Opus, and WAV files) continuously while the user switches apps or locks the screen.
>
> **Why a foreground service is required:** `TimbrePlaybackService` (extending AndroidX Media3 `MediaSessionService` with `foregroundServiceType="mediaPlayback"`) keeps audio playback uninterrupted in the background, integrates with Android system media controls, lock screen controls, and Bluetooth headsets, and displays an ongoing media notification so the user can see what is playing, pause/skip tracks, or tap to return to the app.
>
> **User control & termination:** The foreground service starts only when the user explicitly starts playback. Playback can be paused or stopped at any time from the notification, hardware controls, or the in-app player. When playback is paused or idle and the app is swiped from Recents, the service stops itself automatically.

## Play Console Review Demo Video Checklist

When recording the short verification video required by Google Play Console for `FOREGROUND_SERVICE_MEDIA_PLAYBACK`:

1. Launch Timbre and open the **Library** tab.
2. Tap a track to begin audio playback and show the active Mini Player / Now Playing screen.
3. Navigate to the Android home screen or lock screen while audio continues playing.
4. Pull down the notification shade to show the persistent Timbre media playback notification.
5. Demonstrate pausing/resuming or skipping from the notification and tapping the notification to return to Timbre.
