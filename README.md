# Bkmrks

**An Android client for Nextcloud Bookmarks.**

> Bkmrks is a modified version (fork) of [Merk](https://github.com/andreibarburas/merk-android) by Andrei Barburas, forked in December 2026. It is an independent project, not affiliated with Andrei Barburas or Nextcloud GmbH. Changes are listed in [CHANGELOG.md](CHANGELOG.md).

> **Status: in development.** There is no release yet.

Bkmrks connects to your own Nextcloud server to save, organize, and browse your bookmarks, without any third-party cloud.

## Features

- Bookmark list with search, tag and folder filters, list and card view
- Folders by first letter, with expandable subfolders
- In-app browser, or links open in your default browser
- Share a URL from any app to save it, with title and description filled in from the page
- Add, edit and delete bookmarks, with tags and folders
- Nextcloud sync (Login Flow v2) with an offline copy on the device and background sync
- Tasks.org integration
- Biometric lock
- Three color profiles, each in light and dark
- German and English

## Requirements

- Android 8.0 (API 26) or higher
- A [Nextcloud](https://nextcloud.com) instance with the [Bookmarks app](https://apps.nextcloud.com/apps/bookmarks)
- A valid server certificate. For a self-signed one, install your CA certificate in the Android security settings.

## Building

Open the project in Android Studio, or run `gradle assembleDebug` with Gradle 8.7 and JDK 17 or newer.

## License

[GNU General Public License v3.0](LICENSE), the same license as the original. Original work by [Andrei Barburas](https://barburas.com). If you like the app, consider [supporting the original developer](https://github.com/sponsors/andreibarburas).
