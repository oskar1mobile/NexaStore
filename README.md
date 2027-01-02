# NexaStore für Android

Version 0.11 · Android 10 oder neuer · Deutsch · MIT

NexaStore zeigt Schnittfix, Nexa Analyzer und den Store selbst. Die App hat eine Suche und Ansichten für installierte Apps und Updates. Über „App-Info“ öffnest du die Android-Einstellungen der jeweiligen App. Die Oberfläche nutzt native Android-Widgets mit eigenem dunklen Design.

## Version 0.11

Schnittfix, Nexa Analyzer und NexaStore lassen sich einzeln oder über „Quellen“ gemeinsam in Obtainium hinzufügen. Bestätige den Import in Obtainium. Direkte Downloads und die Updateprüfung im Store bleiben verfügbar. Android 10 oder neuer. Gleicher Testschlüssel wie bei 0.10. Wer bereits 0.11 Test verwendet, kann diese APK manuell darüber installieren.

Beim Öffnen des Links erhält Obtainium die ausgewählten öffentlichen App-Namen, Paketnamen und GitHub-Quellen. Der Import enthält keine eigenen Quellen und keine WLAN-Altversion.

## Version 0.10

Nexa Analyzer ist jetzt im regulären Katalog verfügbar. Der alte WLAN-Analyzer 0.1.0 bleibt bei vorhandener Installation separat sichtbar.

Die APK verwendet dieselbe Testsignatur wie 0.9. Paket-ID, Version, Prüfsumme und Signatur werden vor der Installation von Store-Downloads geprüft. Android verlangt eine Bestätigung für die Installation.

## Neuerungen gegenüber der [Beta 0.4](https://github.com/oskar1mobile/NexaStore/releases/tag/v0.4-beta)

- **Paket öffnen** erkennt einzelne APKs und experimentell unverschlüsselte ZIP-basierte XAPK-, APKM- oder APKS-Dateien. Die Dateiauswahl zeigt alle Dateien, da einige Dateimanager keine eigenen Typen für diese Archive melden.
- **Quellen** speichert öffentliche GitHub-Projekte als Inhaber/Projekt. Über „Releases“ wählst du APKs aus den letzten zehn Releases mit GitHub-SHA-256. Die Prüfsumme bestätigt die Übereinstimmung mit dem Download. Prüfe selbst, ob du dem Herausgeber vertraust. Eigene Quellen werden manuell abgefragt und erhalten keine automatischen Updates.
- **Downloads** zeigt bis zu 30 lokale Download-Ergebnisse. Der Verlauf kann gelöscht werden. Er dokumentiert keine Installationen.
- **Einstellungen** steuert die Suche beim Start, Betas und optionale Android-Benachrichtigungen bei gefundenen Updates für die drei integrierten Apps. Es gibt keinen periodischen Hintergrunddienst.

## Integrierter Installer

Öffne über „Paket öffnen“ eine einzelne APK bis 512 MiB. Alternativ kannst du im Dateimanager „Öffnen mit“ und „NexaStore Installer“ wählen, sofern er das APK-Format und die Auswahl der App unterstützt. Dafür ist kein allgemeiner Speicherzugriff nötig. Store-Downloads öffnen dieselbe Vorschau.

Die Vorschau zeigt App-Symbol, Name, Version, Paketname, Größe, Mindest-API, angeforderte Berechtigungen und Fingerabdrücke für Datei und Zertifikat. Ein unbekannter Hash belegt keine Herkunft. Vertraue nur bekannten Quellen. Die Prüfung ersetzt keinen Malware-Scan. Bei lokalen Dateien wird der Hash mit passenden eingebauten Katalogversionen verglichen. Android kann die Sichtbarkeit installierter Apps einschränken und prüft das Paket abschließend selbst.

Nach „Installieren“ oder „Aktualisieren“ zeigt der Balken das Kopieren in die Android-Installationssitzung. Android fordert eine Bestätigung an. Danach erscheint das Ergebnis. Bei einem Selbstupdate kann Android NexaStore beenden. Lokale Dateien werden in den privaten Cache kopiert und bei normalem Schließen wieder entfernt.

Archive dürfen bis zu 64 APKs und 512 MiB entpackte APK-Daten enthalten. Nur ein zusammengehöriger, bereits für das Gerät ausgewählter Satz aus Basis-APK und optionalen Splits wird unterstützt, sofern Android den Satz als Paket lesen kann. Keine automatische Geräteauswahl aus mehreren Varianten, keine verschlüsselten Archive und keine OBB-Daten. Der Archivtest prüft das Entpacken. Eine Installation der Splits auf einem Android-Gerät steht noch aus. APKs mit mehreren gleichzeitigen Signaturen oder geändertem Zertifikat können abgelehnt werden.

## Änderungen seit der [Beta 0.2](https://github.com/oskar1mobile/NexaStore/releases/tag/v0.2-beta)

- Beim Laden erscheint der Fortschritt in Prozent. Ist die Dateigröße unbekannt, zeigt die App die geladene Datenmenge an.
- Installierte Apps erscheinen mit ihrem Android-Symbol.
- „Auch Beta-Versionen suchen“ bezieht die letzten 20 GitHub-Veröffentlichungen pro Projekt ein. Die Einstellung ist standardmäßig aus und bleibt auf dem Gerät gespeichert. Vorabversionen dürfen ein Tag wie v0.4-beta mit versionName 0.4 haben. Der Versionsvergleich ist numerisch. Eine reguläre Veröffentlichung mit derselben Versionsnummer wird daher nicht als Update erkannt.

Dieser Entwicklungsstand verwendet weiterhin den Testschlüssel. Weitere Tests auf Android sind willkommen. Der Programmcode wird in einem eigenen Branch entwickelt.

## Testen

1. Installiere die signierte Test-APK auf einem Testgerät. Die Installation der Beta ist noch nicht auf einem Gerät verifiziert.
2. Suche nach „WLAN“ und tippe auf „Laden“. Der Store prüft den Download. Die Vorschau öffnet sich vor der Installation. Erlaube NexaStore die Installation nur, wenn du der Quelle vertraust. Du kannst diese Berechtigung danach wieder entziehen.
3. Brich einmal ab und prüfe, ob die App weiterhin als verfügbar erscheint. Bestätige erst beim nächsten Test die Installation.
4. Kontrolliere „Installiert“, „Öffnen“ und „App-Info“. Probiere den Ablauf auch mit Schnittfix aus.
5. Öffne eine bekannte APK über die Schaltfläche und den Dateimanager. Vergleiche die Prüfsumme, brich den Vorgang ab und teste anschließend die Android-Bestätigung.
6. Prüfe im Flugmodus, ob der lokale Katalog erhalten bleibt und die App über Fehler informiert.

## Downloads und Updates

Bei aktivierter Startprüfung und auf Knopfdruck fragt die App über HTTPS die neuesten öffentlichen GitHub-Releases der drei Projekte unter oskar1mobile ab. Dabei sieht GitHub unter anderem die IP-Adresse. Die Liste installierter Apps wird nicht übertragen. Keine Analyse-SDKs, keine Werbung und keine Hintergrundinstallation.

Die Startversionen sind Schnittfix 0.2 und Nexa Analyzer 0.7.1. Der Store enthält nur Links, Prüfsummen und Zertifikatsfingerabdrücke. Heruntergeladene APKs verbleiben im privaten Cache, bis er geleert wird. Die MIT-Lizenz dieses Projekts gilt nicht für die verlinkten Apps.

Neue Releases benötigen ein numerisches Tag wie v0.3.0, eine passende versionName ohne v, einen höheren versionCode und eine universelle APK mit GitHub-SHA-256. Der Store wählt die erste passende APK. Änderungen an Dateien im Hauptbranch allein lösen keine Update-Erkennung aus. Ohne Release oder bei API-Limits kann die Übersicht unvollständig sein.

Vor der Übergabe an Android prüft NexaStore Dateihash, Paketname, Version und Signaturzertifikat. Für eigene Updates muss die Signatur mit der installierten Store-Version übereinstimmen. Testschlüssel eignen sich nicht für dauerhafte Distribution. Bei einem Schlüsselwechsel kann eine Neuinstallation mit Datenverlust nötig sein. Keine automatische Migration.

## Bauen

Linux mit JDK 17 oder 21, Android SDK Platform 35, Build Tools 35.0.0, Bash und zip. ANDROID_HOME muss auf das SDK zeigen. Alternativ BT auf den Build-Tools-Ordner und SDK auf android.jar setzen. Für den hier geprüften alternativen Compiler ECJ 3.39.0 die Variable ECJ auf die JAR-Datei setzen.

```bash
read -rs -p 'Keystore-Passwort: ' STOREPASS
export STOREPASS
bash build.sh
unset STOREPASS
```

Der erste Lauf erzeugt einen lokalen Testschlüssel in out/test.p12. Für spätere Builds denselben Schlüssel und dasselbe Passwort verwenden. Für einen eigenen vorhandenen Keystore KEY auf dessen Pfad setzen. Schlüssel und Passwort privat sichern und niemals einchecken. Die fertige Datei liegt unter out/NexaStore-0.11.apk.

```bash
javac -d out/check src/Versions.java src/UpdateStatus.java src/ApkChecks.java src/Archive.java tests/*.java
java -cp out/check de.oskar1mobile.nexastore.InstallerCheck
java -cp out/check de.oskar1mobile.nexastore.UpdateCheck
java -cp out/check de.oskar1mobile.nexastore.ReleaseCheck
java -cp out/check de.oskar1mobile.nexastore.Check
java -cp out/check de.oskar1mobile.nexastore.ArchiveCheck out/NexaStore-0.11.apk
```

Der Quellcode wurde mit generativer KI erstellt. Beiträge und Tests auf echten Geräten sind willkommen.

## Feedback und WLAN-Hilfe

Jede App bietet Hilfeanfragen, Fehlermeldungen, Vorschläge und bisherige Beiträge über GitHub Issues. Entwürfe enthalten App-Name und installierte Version. Erst nach manueller Bestätigung wird GitHub geöffnet. Die lokale WLAN-Hilfe gibt Tipps ohne eigene Messungen.
Die Suche vergleicht die ersten 20 Einträge der GitHub-Release-Liste je App. Leere Listen und ausgeschlossene Vorabversionen sind Hinweise. HTTP-Fehler bleiben sichtbar.
