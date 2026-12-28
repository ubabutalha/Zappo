# Zappo

Fast, lightweight video and music player for Android. Swipe, tap, watch. No ads.

**[Website and download](https://ubabutalha.github.io/Zappo/)**

<p>
  <img src="docs/videos.png" width="190" alt="All videos with length and size">
  <img src="docs/songs.png" width="190" alt="Songs with the mini player">
  <img src="docs/playing.png" width="190" alt="Now playing screen">
  <img src="docs/equalizer.png" width="190" alt="Equalizer">
</p>
<p>
  <img src="docs/controls.png" width="385" alt="Video player controls">
  <img src="docs/subtitle.png" width="385" alt="A video with a Bangla subtitle">
</p>
<p>
  <img src="docs/submenu.png" width="385" alt="Choosing a subtitle, its size and color">
  <img src="docs/volume.png" width="385" alt="Volume shown while swiping">
</p>
<p>
  <img src="docs/folders.png" width="190" alt="Video folders">
  <img src="docs/artists.png" width="190" alt="Songs by artist">
</p>

## Features

**Watch**

- **Swipe:** right side for volume, left side for brightness, sideways to move through the video.
- **Tap:** double-tap the sides to skip 10 seconds, or the middle to pause. Hold for 2x speed.
- **Louder:** volume goes up to 200%.
- **Zoom and size:** pinch to zoom, or choose fit, crop, stretch, 16:9 or 4:3.
- **Subtitles:** built-in tracks or your own SRT, ASS and VTT files, with size, color and timing.
- **Audio tracks:** switch between the languages in a video.
- **Speed:** from 0.25x to 4x.
- **A-B repeat:** play one part again and again.
- **Continue watching:** every video starts where you stopped.
- **More tools:** screen lock, pop-up window, screenshots, sleep timer and hardware or software decoding.

**Listen**

- **Your music:** songs, albums, artists, favourites and playlists.
- **In the background:** music keeps playing with the screen off, with controls in the notification.
- **Sound of a video:** play only the audio of any video.
- **Equalizer:** five presets, your own levels and bass.
- **Queue:** shuffle, repeat, play next and sleep timer.

**Find**

- Videos by folder, all together, or only the ones you have not finished.
- Search, and sort by date, name, length or size.
- Open a file from another app, or play a video link.

## Formats

| Type | Tested | Not supported |
| :--- | :--- | :--- |
| Video | MP4, MKV | WMV |
| Audio | MP3, and AAC and AC3 inside videos | |
| Subtitles | SRT inside MKV | |

Other formats may play too, depending on your phone.

## Install

1. Open the [website](https://ubabutalha.github.io/Zappo/) and download the APK.
2. Open the file and allow installation if your phone asks. Play Protect may warn you, because Zappo is not from the Play Store.
3. Open Zappo and allow access to your videos and music.

Requires Android 8.0 or newer.

## Good to know

- The app is in Bangla.
- Zappo has no ads and no account, and it does not collect your data. It uses the internet only when you play a link.
- Playing a video at very high volume can hurt your ears and your phone's speaker. Raise it slowly above 100%.
- Subtitle files next to a video are not found by themselves. Open them from the subtitle menu.
- If a video stutters or has no picture, tap **HW** in the player to try software decoding.

## Contact

Made by Muhammad Abu Talha. Write to ubabutalha@gmail.com, or report a problem in [Issues](https://github.com/ubabutalha/Zappo/issues).

## Build it yourself

Open the project in Android Studio, or run `./gradlew assembleRelease` with JDK 17 or newer.

To sign your build, put your own key next to `gradlew` with a `keystore.properties` file containing `storeFile`, `storePassword`, `keyAlias` and `keyPassword`. Both are ignored by Git.

Every push to `main` builds a new version, adds it to Releases and updates the website. This needs one repository secret, `ZAPPO_KEY`, which holds the signing key. Without it, only the website is updated.

## License

Zappo is free software under the GNU General Public License v3.0. See [LICENSE](LICENSE).

Built with [AndroidX Media3](https://github.com/androidx/media), [nextlib](https://github.com/anilbeesetti/nextlib), FFmpeg and Material Icons.
