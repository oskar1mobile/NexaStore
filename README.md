# NexaStore für Android

Entwicklungsstand 0.3 · Android 10 oder neuer · Deutsch · MIT

NexaStore zeigt Schnittfix, WLAN-Analyzer und den Store selbst. Die App hat eine Suche und Ansichten für installierte Apps und Updates. Über „App-Info“ öffnest du die Android-Einstellungen der jeweiligen App. Die Oberfläche nutzt native Android-Widgets mit eigenem dunklen Design.

## Änderungen seit der [Beta 0.2](https://github.com/oskar1mobile/NexaStore/releases/tag/v0.2-beta)

- Beim Laden erscheint der Fortschritt in Prozent. Ist die Dateigröße unbekannt, zeigt die App die geladene Datenmenge an.
- Installierte Apps erscheinen mit ihrem Android-Symbol.
- „Auch Beta-Versionen suchen“ bezieht die letzten 20 GitHub-Veröffentlichungen pro Projekt ein. Die Einstellung ist standardmäßig aus und bleibt auf dem Gerät gespeichert. Vorabversionen dürfen ein Tag wie v0.4-beta mit versionName 0.4 haben. Der Versionsvergleich ist numerisch. Eine reguläre Veröffentlichung mit derselben Versionsnummer wird daher nicht als Update erkannt.

Dieser Entwicklungsstand verwendet weiterhin den Testschlüssel. Für 0.3 ist ein manueller Test auf Android offen. Der Programmcode wird in einem eigenen Branch entwickelt.

## Testen

1. Installiere die signierte Test-APK auf einem Testgerät. Die Installation der Beta ist noch nicht auf einem Gerät verifiziert.
2. Suche nach „WLAN“ und tippe auf „Laden“. Der Store prüft den Download. Erst nach „Weiter“ startet der Weg zum Android-Installer. Erlaube NexaStore die Installation nur, wenn du der Quelle vertraust. Du kannst diese Berechtigung danach wieder entziehen.
3. Brich einmal ab und prüfe, ob die App weiterhin als verfügbar erscheint. Bestätige erst beim nächsten Test die Installation.
4. Kontrolliere „Installiert“, „Öffnen“ und „App-Info“. Probiere den Ablauf auch mit Schnittfix aus.
5. Prüfe im Flugmodus, ob der lokale Katalog erhalten bleibt und die App über Fehler informiert.

## Downloads und Updates

Beim Start und auf Knopfdruck fragt die App über HTTPS die neuesten öffentlichen GitHub-Releases der drei Projekte unter oskar1mobile ab. Dabei sieht GitHub unter anderem die IP-Adresse. Die Liste installierter Apps wird nicht übertragen. Keine Analyse-SDKs, keine Werbung und keine Hintergrundinstallation.

Die Startversionen sind Schnittfix 0.2 und WLAN-Analyzer 0.1.0. Der Store enthält nur Links, Prüfsummen und Zertifikatsfingerabdrücke. Heruntergeladene APKs verbleiben im privaten Cache, bis er geleert wird. Die MIT-Lizenz dieses Projekts gilt nicht für die verlinkten Apps.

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

Der erste Lauf erzeugt einen lokalen Testschlüssel in out/test.p12. Für spätere Builds denselben Schlüssel und dasselbe Passwort verwenden. Für einen eigenen vorhandenen Keystore KEY auf dessen Pfad setzen. Schlüssel und Passwort privat sichern und niemals einchecken. Die fertige Datei liegt unter out/NexaStore-0.3.apk.

```bash
javac -d out/check src/Versions.java tests/Check.java
java -cp out/check de.oskar1mobile.nexastore.Check
```

Der Quellcode wurde mit generativer KI erstellt. Beiträge und Tests auf echten Geräten sind willkommen.
