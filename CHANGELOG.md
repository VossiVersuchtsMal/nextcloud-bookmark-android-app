# Changelog

## 1.0.3 (not released yet)

### Fixed

- A page shared from the browser: the editor closes again after saving or with ✕ when the app lock is on, and returns to the browser
- The editor closes as soon as a bookmark is saved, instead of waiting for the message to disappear
- Turning the phone while adding a shared page no longer opens the editor twice

## 1.0.2 (2026-12-25)

### New

- The app icon on the home screen follows the color profile

### Fixed

- The keyboard no longer covers the field you are typing in, neither when editing a bookmark nor when signing in. Suggestions for tags and folders stay visible above it.

## 1.0.1 (2026-12-25)

### New

- Bookmarks can be shared with other apps, from the menu in the list and from the page view
- List of versions with their changes, shown once after an update and available in Settings

### Changed

- Titles use the same font as the rest of the app
- The font switch in Settings is removed; it made almost no visible difference
- The Tasks.org switch is removed. The share button works with Tasks.org and other task apps.

## 1.0.0 (2026-12-25)

First version of Bkmrks. It is based on Merk 1.3.0 by Andrei Barburas; this list shows what is different.

### New

- When adding a bookmark, title and description are filled in from the web page. Your own text is never replaced without asking; can be turned off in Settings.
- Folders are grouped by first letter and open downwards, including subfolders. Choosing a folder also shows the bookmarks in its subfolders.
- Folder search in the editor, and new folders can be created inside another folder
- Search works within the selected folder or tag, finds several words in any order, ignores accents and lists title matches first
- Three color profiles (Ember, Lagoon, Violet), each in light and dark
- Background sync about every six hours, can be turned off in Settings
- Option to open bookmarks in the default browser
- Option to ask before a bookmark is deleted, off by default
- Notice in the app when a new version is available on GitHub, can be turned off in Settings
- German translation and language selection in Settings

### Changed

- New name and application ID, so Bkmrks installs alongside Merk
- New logo and app icon
- Links to the donation page, website and project page of the original app are removed

### Fixed

- Typing in the search bar no longer scrambles letters (the cursor jumped back to the start while results were loading)
- The settings icon in the top bar is no longer cut off or hidden on small screens, with large text or while syncing
- When adding a bookmark, all tags can be chosen. Previously only the first ten in alphabetical order were offered, and typing did not filter them.
- Folders and tags that arrive while the editor is open show up right away
- Moving a bookmark to another folder is now sent to the server
- A tag that was typed but not confirmed is no longer lost when saving
- Editing a bookmark keeps the date it was added; bookmarks not uploaded yet can be edited
- Folders deleted on the server disappear from the app

### Security

- Server certificates and host names are now verified. Previously any certificate was accepted without a word.
- A self-signed certificate can be used after you confirm it. Bkmrks shows its fingerprint, accepts only this certificate for this server, and asks again if it changes.
