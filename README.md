# Zappo

Fast, lightweight video and music player for Android. Swipe, tap, watch. No ads.

**[Website and download](https://ubabutalha.github.io/Zappo/)**

<p>
  <img src="docs/videos.png" width="190" alt="All videos with length and size">
  <img src="docs/songs.png" width="190" alt="Songs with the mini player">
  <img src="docs/playing.png" width="190" alt="Now playing screen">
  <img src="docs/floating.png" width="190" alt="Floating window over the list">
</p>
<p>
  <img src="docs/controls.png" width="385" alt="Video player with the tools panel open">
  <img src="docs/subtitle.png" width="385" alt="A video with a Bangla subtitle">
</p>
<p>
  <img src="docs/settings.png" width="190" alt="Settings in the light theme">
  <img src="docs/bin.png" width="190" alt="Recycle bin with a selected video">
  <img src="docs/network.png" width="190" alt="Files on a local server">
  <img src="docs/equalizer.png" width="190" alt="Ten-band equalizer with a saved preset">
</p>
<p>
  <img src="docs/volume.png" width="385" alt="Volume shown while swiping">
  <img src="docs/lock.png" width="190" alt="Choosing files for the locked folder">
  <img src="docs/folders.png" width="190" alt="Video folders">
  <img src="docs/menu.png" width="190" alt="Menu with icons">
</p>

## Features

**Watch**

- **Swipe:** right side for volume, left side for brightness, sideways to move through the video with a preview picture.
- **Tap:** double-tap the sides to skip, or the middle to pause. Hold for faster speed.
- **Louder:** a separate volume boost, up to 200%.
- **Zoom and size:** pinch to zoom, or choose fit, crop, stretch, 16:9, 4:3, 1:1 or 9:16.
- **Floating window:** keep watching over other apps. Move it and change its size.
- **Subtitles:** built-in tracks or your own SRT, ASS and VTT files, with size, color, background and timing.
- **Bookmarks:** mark places in a long video and jump back to them.
- **One tools button:** every tool opens from the top of the player, and you choose which ones it shows.
- **Controls your way:** hide automatically, always show, or show on tap.
- **More tools:** night mode, mute, shuffle, repeat, A-B repeat, speed, screen lock, screenshots, sleep timer, audio tracks, and hardware or software decoding.

**Listen**

- **Your music:** songs, albums, artists, favourites and playlists.
- **In the background:** music keeps playing with the screen off. Any video can play as audio too.
- **Equalizer:** ten bands you drag on a curve, 11 presets, and your own saved presets.
- **Sound:** bass, treble, surround, volume boost and skip silence.
- **Lyrics:** shown line by line from the song file or your own LRC file.
- **Control:** speed, play next, queue, A-B repeat and sleep timer.

**Keep in order**

- **Video playlists,** folders, search and sorting.
- **Recycle bin:** restore deleted files, or select some or all and delete them for good.
- **Locked folder:** keep videos and music behind a PIN.

**Local network**

- Play from your computer or NAS over SMB, FTP, FTPS and SFTP, with a scan that finds servers.
- Passwords are stored encrypted on your phone, and Zappo warns you if a secure server's identity changes.

**Make it yours**

- **30 languages,** following your phone or chosen by you.
- **Themes:** adaptive, light, dark, and a classic theme in any color.
- **Settings** for the list, player, decoder, audio, subtitles and more.
- **Updates:** Zappo checks for a new version and installs it after you confirm. You can also check from About.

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

- Files in the locked folder live inside Zappo. If you uninstall Zappo or clear its data, they are lost, and a forgotten PIN cannot be recovered. Restore them first.
- On Android 11 and newer, the phone empties the recycle bin after 30 days.
- FTP sends your password unprotected. Use it only on a network you trust, or choose SFTP or FTPS.
- Zappo has no ads and no account, and it does not collect your data. It uses the internet only for links you play, your own servers and update checks.
- Playing a video at very high volume can hurt your ears and your phone's speaker. Raise it slowly above 100%.
- Subtitle files next to a video are not found by themselves. Open them from the subtitle menu.
- If a video stutters or has no picture, tap **HW** in the player to try software decoding.

## Contact

Made by Muhammad Abu Talha. Write to ubabutalha@gmail.com, or report a problem in [Issues](https://github.com/ubabutalha/Zappo/issues).

## Build it yourself

Open the project in Android Studio, or run `./gradlew assembleRelease` with JDK 17 or newer.

To change or add a language, edit the files in `translations` and run `python3 translations/build.py`.

To sign your build, put your own key next to `gradlew` with a `keystore.properties` file containing `storeFile`, `storePassword`, `keyAlias` and `keyPassword`. Both are ignored by Git.

Every push to `main` builds a new version, adds it to Releases and updates the website. This needs one repository secret, `ZAPPO_KEY`, which holds the signing key. Without it, only the website is updated.

## License

Zappo is free software under the GNU General Public License v3.0. See [LICENSE](LICENSE).

Built with [AndroidX Media3](https://github.com/androidx/media), [nextlib](https://github.com/anilbeesetti/nextlib), FFmpeg, [smbj](https://github.com/hierynomus/smbj), dcerpc, Bouncy Castle, [JSch](https://github.com/mwiede/jsch), Commons Net and Material Icons. See [THIRD_PARTY.txt](THIRD_PARTY.txt).
