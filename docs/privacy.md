# Privacy Policy — Helix Gallery

_Last updated: 27 November 2026_

Helix Gallery is a free, open-source gallery app (GPL-3.0). This page says what the app does with your data.

## What the app does
- **Your photos and videos stay on your device.** The app reads them through Android's media library to show them. It does not upload, copy or send them anywhere. They leave your device only when you choose Share and pick another app.
- **Copy text:** when you ask to copy the text of a photo, the app reads the text in that image on your device with Google's ML Kit text recognition, using a model that is bundled inside the app. It needs no internet and no Google Play services; the image and the text it reads are not sent anywhere and are not saved. The text is kept only on screen until you close the panel, or on the clipboard if you copy it.
- **Android's file picker:** Helix Gallery shows up as a source in the Files app and in the "Open from" pickers of other apps, with your albums as folders (read only). Only Android talks to it, and an app receives a photo or video only when you pick that file in the picker.
- **Your choices** (theme, layout, columns) are saved on your device only.
- **The vault** is a password-protected ZIP file (AES-256) saved in your Documents/HelixGallery folder on the device. The password is never sent anywhere and the app cannot recover it. If you turn on quick unlock, the password is stored encrypted with a key held by Android's hardware-backed keystore, usable only after you authenticate with your biometrics or screen lock.
- **Backup:** when you ask for a backup, the app writes a ZIP of your photos and videos to the location you choose in Android's file picker. The app itself sends nothing over the internet.
- **No account, no ads, no analytics, no trackers, no cookies.**

## Permissions
- **Photos and videos** (`READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`; on Android 12, storage read access): to list and show your media. The app asks for full access.
- **Media management** (`MANAGE_MEDIA`, optional): if you allow it (the app asks once on first launch; you can change it any time in Android settings), the app can move items to the trash or delete them without Android asking each time. Without it, Android asks and nothing else changes.
- **Biometrics** (`USE_BIOMETRIC`): lets the vault ask Android to check your fingerprint, face or screen lock. Android does the check; the app never receives your biometric data.
- **Internet:** used only to ask GitHub whether a newer version exists (the latest release of the project's repository). The request carries the app name and version, as any web request carries them, and nothing from your gallery.

## Third parties
Update checks go to GitHub (see GitHub's privacy statement). When you share a photo, the app you pick receives it under its own policy.

## Contact
saraivarilcle@gmail.com or the project's issues on GitHub: https://github.com/rilclesaraiva/Helix-Gallery/issues
