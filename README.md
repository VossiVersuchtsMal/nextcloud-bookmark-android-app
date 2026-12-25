<p align="center"><img src="docs/icon.svg" width="112" alt="Bkmrks app icon"></p>
<h1 align="center">Bkmrks</h1>
<p align="center">Your Nextcloud bookmarks on Android.<br><a href="README.de.md">Deutsch</a></p>

Bkmrks connects to your own Nextcloud server to save, find and open your bookmarks. There is no cloud service in between.

**[Download the latest version](https://github.com/VossiVersuchtsMal/nextcloud-bookmark-android-app/releases/latest)**

<p align="center">
  <img src="docs/list-dark.png" width="200" alt="Bookmark list with folders opened by first letter">
  <img src="docs/add.png" width="200" alt="Adding a bookmark, title and description filled in">
  <img src="docs/settings.png" width="200" alt="Settings with color profiles and language">
</p>

## Features

- **Folders by first letter:** tap a letter to open its folders, with subfolders underneath
- **Search** within the selected folder or tag, with several words in any order
- **Add bookmarks** or share them from any app; title and description are filled in from the web page
- **Three color profiles**, each in light and dark
- **Sync** with Nextcloud, also in the background, and an offline copy on the device
- **Open links** in the app or in your default browser
- **App lock** with fingerprint, face or device PIN
- **Share bookmarks** with any other app
- **Update notice** when a new version is available here on GitHub
- **English and German**

<p align="center">
  <img src="docs/list-ember-light.png" width="200" alt="Ember profile, light">
  <img src="docs/list-lagoon-dark.png" width="200" alt="Lagoon profile, dark">
  <img src="docs/list-violet-light.png" width="200" alt="Violet profile, light">
</p>

## Requirements

- Android 8.0 or newer
- A [Nextcloud](https://nextcloud.com) server with the [Bookmarks app](https://apps.nextcloud.com/apps/bookmarks)
- For a server with a self-signed certificate: Bkmrks shows its fingerprint when you connect and uses it only after you confirm it.

## Installation

1. On your phone, open the [latest version](https://github.com/VossiVersuchtsMal/nextcloud-bookmark-android-app/releases/latest) and download the `.apk` file.
2. Open the file. Android asks once whether your browser may install apps; allow it.
3. Enter the address of your Nextcloud and approve the connection in the browser.

Install updates the same way, over the existing app. Bkmrks tells you when one is available.

## Building from source

```bash
git clone https://github.com/VossiVersuchtsMal/nextcloud-bookmark-android-app.git
cd nextcloud-bookmark-android-app
./gradlew assembleDebug
```

You need JDK 17 or 21 and the Android SDK.

## Problems and ideas

Please [open an issue](https://github.com/VossiVersuchtsMal/nextcloud-bookmark-android-app/issues). The [roadmap](ROADMAP.md) shows what is planned, the [changelog](CHANGELOG.md) what has changed.

## License and origin

Bkmrks is free software under the [GNU General Public License v3.0](LICENSE).

It is a modified version of Merk 1.3.0 by Andrei Barburas, changed since December 2026. Bkmrks is developed independently and is not affiliated with Andrei Barburas or Nextcloud GmbH.
