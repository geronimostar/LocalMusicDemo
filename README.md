# Local Music (Android demo)

A small, offline Android music-player demo. It lets you choose one or more audio files using Android's system file picker, builds an in-app queue, and supports play/pause, previous/next, and seeking.

## Build an APK using only an Android phone

This project includes a GitHub Actions workflow so the Android SDK does not need to be installed on your phone.

1. Sign in to GitHub in your phone browser and create a new **public or private** repository named `LocalMusicDemo`.
2. Upload the contents of this project (keep the `.github/workflows/build-apk.yml` file and its folders). GitHub's website may require uploading files in batches; a computer is not required, but the GitHub mobile app/browser experience can be fiddly.
3. Open the repository's **Actions** tab. Select **Build Android APK**, then tap **Run workflow** (or push to `main` to trigger it automatically).
4. When the run finishes, open it and download the `local-music-debug-apk` artifact. Extract the ZIP and install `app-debug.apk` on your phone. Android may ask you to allow installs from your browser or file manager.

## Notes

- Minimum Android version: Android 6.0 (API 23).
- Uses Android's document picker, so the app does not request broad storage access.
- This demo plays audio while the app is open. It does **not** yet implement a media playback foreground service, lock-screen controls, or reliable background playback after leaving the app.
- The APK built by GitHub Actions is a debug APK for testing, not a Play Store release.
