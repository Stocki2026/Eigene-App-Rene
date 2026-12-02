# Fokusfreund

Ein ADHS-freundlicher Begleiter für Android: **eine Sache auf einmal**.

- **Jetzt** – nur eine Aufgabe und ihr nächster Mini-Schritt, dazu ein großer visueller Timer gegen Zeitblindheit (2–45 min, Ton + Vibration).
- **Hängst du fest?** – Energie wählen (wenig/mittel/viel), die App sucht eine passende Aufgabe aus.
- **Aufgaben** – große Aufgaben in Schritte unter 5 Minuten zerlegen, Energie-Stufen, Rückgängig.
- **Kopf leeren** – alles aufschreiben, jede Zeile wird eine Notiz, später in Aufgaben umwandeln.
- **Routinen** – Morgen- und Abend-Checklisten, setzen sich täglich zurück.
- **Funken & Tage in Folge** – kleine Belohnungen mit Vibration und Konfetti.

Alle Daten bleiben lokal auf dem Gerät.

## Installieren

**APK:** Unter *Releases* die neueste `Fokusfreund.apk` aufs Handy laden und öffnen
(einmalig „Installation aus unbekannten Quellen“ erlauben).

**Als Web-App:** Die GitHub-Pages-Seite in Chrome öffnen → ⋮ → „App installieren“.

## Aufbau

- `web/` – die App selbst (HTML/CSS/JS, PWA mit Offline-Modus)
- `android/` – schlanke WebView-Hülle, die `web/` in die APK packt
- `.github/workflows/build.yml` – baut bei jedem Push die APK, erstellt ein Release und veröffentlicht `web/` auf GitHub Pages
