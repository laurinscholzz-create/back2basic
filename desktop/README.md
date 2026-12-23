# Back to Basic – Desktop

Desktop-Version der News-App für den Mac (Intel, ab macOS 13). Slogan: „Gib der Zeit die Würde zurück.“

Gleiche Themen, Quellen und `content.json` wie die Android-App. Einstellungen und Notizen bleiben lokal auf dem Computer.

- Starten: `npm install`, dann `npm start`
- Mac-App bauen: `npm run mac` (landet in `dist/`)
- App-Icon: `icon/icon.icns`

Aufbau in `app/`: `main.js` (Fenster, Menü, Netzzugriff), `quellen.js` (Feeds lesen), `app.js` (Oberfläche), `themen.js` (Themen, aus `MainActivity.java` übernommen), `stil.css` (Dark Mode und Gold Mode).

Die gebaute App ist nicht bei Apple registriert. Nach dem Bauen auf Linux muss sie mit `rcodesign sign` lokal signiert werden. Beim ersten Start blockt macOS sie trotzdem: einmal unter Systemeinstellungen → Datenschutz & Sicherheit auf „Dennoch öffnen“ klicken. Jede neu gebaute Fassung braucht diese Freigabe wieder.
