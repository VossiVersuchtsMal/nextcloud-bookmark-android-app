<p align="center"><img src="docs/icon.svg" width="112" alt="App-Symbol von Bkmrks"></p>
<h1 align="center">Bkmrks</h1>
<p align="center">Deine Nextcloud-Lesezeichen auf Android.<br><a href="README.md">English</a></p>

Bkmrks verbindet sich mit deiner eigenen Nextcloud, um Lesezeichen zu speichern, zu finden und zu öffnen. Ein fremder Cloud-Dienst ist nicht dazwischen.

**[Neueste Version herunterladen](https://github.com/VossiVersuchtsMal/nextcloud-bookmark-android-app/releases/latest)**

<p align="center">
  <img src="docs/list-dark.png" width="200" alt="Lesezeichenliste mit Ordnern nach Anfangsbuchstaben">
  <img src="docs/add.png" width="200" alt="Lesezeichen hinzufügen, Titel und Beschreibung sind ausgefüllt">
  <img src="docs/settings-de.png" width="200" alt="Einstellungen mit Farbprofilen und Sprache">
</p>

## Funktionen

- **Ordner nach Anfangsbuchstaben:** Buchstabe antippen, dann klappen die Ordner auf, Unterordner darunter
- **Suche** im gewählten Ordner oder Tag, mit mehreren Wörtern in beliebiger Reihenfolge
- **Lesezeichen hinzufügen** oder aus jeder App teilen; Titel und Beschreibung kommen von der Webseite
- **Drei Farbprofile**, jedes in Hell und Dunkel
- **Abgleich** mit der Nextcloud, auch im Hintergrund, und eine Kopie auf dem Gerät für unterwegs
- **Links öffnen** in der App oder im Standardbrowser
- **App-Sperre** mit Fingerabdruck, Gesicht oder Geräte-PIN
- **Lesezeichen teilen** mit jeder anderen App
- **Update-Hinweis**, sobald hier auf GitHub eine neue Version bereitliegt
- **Deutsch und Englisch**

<p align="center">
  <img src="docs/list-ember-light.png" width="200" alt="Profil Glut, hell">
  <img src="docs/list-lagoon-dark.png" width="200" alt="Profil Lagune, dunkel">
  <img src="docs/list-violet-light.png" width="200" alt="Profil Violett, hell">
</p>

## Voraussetzungen

- Android 8.0 oder neuer
- Ein [Nextcloud](https://nextcloud.com)-Server mit der App [Bookmarks](https://apps.nextcloud.com/apps/bookmarks)
- Bei einem Server mit selbst signiertem Zertifikat: Bkmrks zeigt beim Verbinden den Fingerabdruck und nutzt das Zertifikat erst, wenn du es bestätigst.

## Installation

1. Öffne auf dem Handy die [neueste Version](https://github.com/VossiVersuchtsMal/nextcloud-bookmark-android-app/releases/latest) und lade die `.apk`-Datei herunter.
2. Öffne die Datei. Android fragt einmalig, ob dein Browser Apps installieren darf; erlaube es.
3. Gib die Adresse deiner Nextcloud ein und bestätige die Verbindung im Browser.

Updates installierst du genauso, einfach über die vorhandene App. Bkmrks sagt dir, wenn eines bereitliegt.

## Selbst bauen

```bash
git clone https://github.com/VossiVersuchtsMal/nextcloud-bookmark-android-app.git
cd nextcloud-bookmark-android-app
./gradlew assembleDebug
```

Du brauchst JDK 17 oder 21 und das Android SDK.

## Fehler und Ideen

Bitte als [Issue](https://github.com/VossiVersuchtsMal/nextcloud-bookmark-android-app/issues) melden. Was geplant ist, zeigt die [Roadmap](ROADMAP.md), alle Änderungen stehen im [Changelog](CHANGELOG.md) (beide englisch).

## Lizenz und Herkunft

Bkmrks ist freie Software unter der [GNU General Public License v3.0](LICENSE).

Es ist eine veränderte Fassung von Merk 1.3.0 von Andrei Barburas, verändert seit Dezember 2026. Bkmrks wird unabhängig entwickelt und steht in keiner Verbindung zu Andrei Barburas oder der Nextcloud GmbH.
