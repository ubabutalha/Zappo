# Zappo

A fast, lightweight video and music player for Android, with gesture controls, subtitles and background playback. No ads.

## Features

- **Video:** swipe for volume (up to 200%), brightness and seeking; double-tap to skip 10 seconds; hold for 2x; pinch to zoom; subtitles, audio tracks, playback speed, screen lock, pop-up window, hardware/software decoding, A-B repeat and screenshots
- **Music:** albums, artists, favourites, playlists, shuffle, equalizer, sleep timer and background playback
- Interface in Bangla
- Requires Android 8.0 or later

## Build

You need JDK 17 and the Android SDK (platform 36, build-tools 35.0.0).

```
./gradlew assembleRelease
```

The APK is written to `app/build/outputs/apk/release/`. Without a signing key, the build uses the Android debug key. To sign with your own key, create `keystore.properties` in the project root (git ignores it):

```
storeFile=your-key.jks
storePassword=...
keyAlias=...
keyPassword=...
```

## Open source components

- [AndroidX Media3](https://github.com/androidx/media) (Apache 2.0)
- [nextlib](https://github.com/anilbeesetti/nextlib) and FFmpeg (GPL 3.0)
- Material Icons (Apache 2.0)

## Automatic releases

Every push to `main` builds a new version (1.1, 1.2, ...), creates a GitHub release and updates the website, which is published from the `gh-pages` branch. This needs one repository secret, `ZAPPO_KEY`, which holds the signing key. Without it, only the website is updated.

## License

[GPL-3.0](LICENSE)
