# Fokusfreund

Ein ADHS-freundlicher Begleiter für Android: **eine Sache auf einmal**.
Optimiert für das **Nothing Phone (3a)**, läuft aber auf jedem Android ab 8.0.

## Was die App kann

**Jetzt**
- Nur eine Aufgabe und ihr nächster Mini-Schritt – auf Wunsch direkt aus **Todoist** (heute + überfällig, wichtigste zuerst)
- Ein großer Start-Knopf: **25 Minuten Fokus, danach automatisch 5 Minuten Pause** (Dauer änderbar)
- **Spross**, die kleine Begleiter-Figur im Timer: wächst während der Runde, blüht in der Pause, guckt traurig bei Abbruch
- Nach jeder Runde: „Erledigt?“ – bei Ja wird die Aufgabe abgehakt (auch in Todoist)
- Heutige Fokus-Runden als Punkte unter dem Timer
- Großer visueller Timer gegen Zeitblindheit, Vorwarnung bei 5 und 1 Minute
- „Brummen“: ruhiges Hintergrundrauschen zum Konzentrieren
- „Warum fällt’s gerade schwer?“ – passende Hilfe für zu groß / langweilig / unklar / unangenehm / müde
- „Hängst du fest?“ – Energie wählen, die App sucht eine passende Aufgabe (Top 3 zuerst)
- Täglicher Energie-Check-in mit einem Tipp
- „Alles zu viel?“ – Atemübung und 5-4-3-2-1-Erdung

**Aufgaben** – Schritte unter 5 Minuten, Vorlagen (Aufräumen, Behördenpost, Arzttermin …), Top 3 mit Stern, Energie-Stufen, täglich/wöchentlich wiederholen, Erinnerung mit Uhrzeit

**Kopf leeren** – Gedanken tippen oder einsprechen, aus anderen Apps teilen, später in Aufgaben verwandeln

**Routinen** – Morgens und abends (täglich neu, mit Erinnerung), Tür-Check vor dem Rausgehen

**Rückblick** – Woche auf einen Blick, Geschafft-Liste, Funken gegen eigene Belohnungen eintauschen, Überraschungsbonus, Serie mit erlaubtem Pausentag

**Todoist** – unter *Rückblick → Todoist* den persönlichen API-Token einfügen (Todoist → Einstellungen → Integrationen → Entwickler). Der Token bleibt nur auf dem Gerät und ist nicht in der Sicherung.

**Verbindung zum Assistenten (über Todoist):** Jede fertige Fokus-Runde wird als Kommentar an der Todoist-Aufgabe gespeichert und die Aufgabe bekommt das Label `fokusfreund`. So sehen Morgen-Briefing und Feierabend-Check, woran gearbeitet wurde. Umgekehrt: Eine Aufgabe mit dem Label `jetzt` kommt in „Jetzt dran“ nach vorn.

**Einstellungen** – Hell/Dunkel/Automatisch, Reizarm-Modus, Schriftgröße, Sicherung speichern/laden

## Nothing Phone (3a)

- **Glyph-Timer:** Der laufende Timer ist ein Android-16-„Live Update“. Nothing OS 4 zeigt ihn als
  *Glyph Progress* auf den Leuchten hinten – Handy umdrehen und trotzdem die Restzeit sehen.
  Außerdem als Countdown-Chip in der Statusleiste.
- **Monochromes App-Icon** für Nothing-Themen-Icons
- **Widget** im Nothing-Look (aktuelle Aufgabe + nächster Schritt)
- **Teilen-Ziel** „In Kopf leeren ablegen“ – auch aus Essential Space
- Randlos (Edge-to-Edge) mit Rücksicht auf Kameraloch und Gestenleiste, Dunkelmodus, neue Zurück-Geste

Beim ersten Timer-Start fragt die App nach der Erlaubnis für Benachrichtigungen – die braucht es
für Timer-Ende, Erinnerungen und die Glyph-Anzeige.

Alle Daten bleiben lokal auf dem Gerät. Nur wenn Todoist verbunden ist, spricht die App direkt mit api.todoist.com.

## Installieren

**APK:** Unter *Releases* die neueste `Fokusfreund.apk` aufs Handy laden und öffnen
(einmalig „Installation aus unbekannten Quellen“ erlauben).

**Als Web-App:** GitHub Pages aktivieren (Settings → Pages → Source „GitHub Actions“), dann die Seite in Chrome
öffnen → ⋮ → „App installieren“. (Glyph, Widget und Wecker gibt es nur in der APK.)

## Aufbau

- `web/` – die App selbst (HTML/CSS/JS, PWA mit Offline-Modus)
- `android/` – Android-Hülle: WebView plus native Teile (Timer-Dienst, Wecker, Widget, Teilen, Sprache)
- `.github/workflows/build.yml` – baut bei jedem Push die APK; auf `main` zusätzlich Release + GitHub Pages
- `IDEEN.md` – Ideensammlung mit Stand
