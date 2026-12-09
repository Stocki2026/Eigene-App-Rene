# Glyph Studio

Eigene Leuchtmuster für die Glyphs des **Nothing Phone (3a) / (3a) Pro**.

## Funktionen

- **Regeln: Auslöser → Leuchtmuster**, beliebig viele, sortierbar (oberste passende Regel gewinnt)
- **Auslöser:** Benachrichtigung (pro App, mit Stichwörtern und Ausschlusswörtern), Akku niedrig, Ladegerät an/ab, Akku voll, Timer abgelaufen, externer Befehl
- **13 Effekte:** Blinken, Doppelblitz, Atmen, Dauerlicht, Lauflicht, Komet, Ping-Pong, Auffüllen, Welle, Funkeln, Herzschlag, Alarm, SOS
- **Pro Regel einstellbar:** Zonen A/B/C, Wiederholungen, Tempo, Helligkeit
- **Bedingungen:** Nachtruhe-Ausnahme, nur bei Display aus, nur im Lautlos-Modus, Pause zwischen Auslösungen
- **Live-Vorschau** des Musters in der App plus Test auf den echten Glyphs
- **Ladebalken** auf dem C-Streifen, solange das Handy lädt
- **Glyph-Timer** mit herunterlaufendem Balken
- **Home Assistant / Tasker / MacroDroid** über Broadcast-Intent
- Verlauf, Export/Import der Regeln, Vorlagen

## Installation

1. Unter **Releases** die neueste `GlyphStudio-x.apk` auf dem Handy herunterladen und öffnen.
2. Installation aus unbekannten Quellen für den Browser erlauben.
3. In der App: Benachrichtigungszugriff freigeben, Benachrichtigungen erlauben, Akku-Optimierung ausnehmen.

Jeder Push auf den Branch `glyph-studio` baut automatisch eine neue APK (GitHub Actions). Alle Versionen sind mit demselben Schlüssel signiert, Updates lassen sich also einfach drüber installieren.

### Falls die Glyphs nicht reagieren

Auf Nothing OS 4 (Android 16) braucht die Glyph-Schnittstelle keinen API-Schlüssel mehr. Auf älteren Versionen muss der Debug-Modus einmal per PC aktiviert werden (gilt 48 Stunden):

```
adb shell settings put global nt_glyph_interface_debug_enable 1
```

## Home Assistant

```yaml
action: notify.mobile_app_DEIN_HANDY
data:
  message: command_broadcast_intent
  data:
    intent_package_name: de.stockrahm.glyphstudio
    intent_class_name: de.stockrahm.glyphstudio.TriggerReceiver
    intent_action: de.stockrahm.glyphstudio.TRIGGER
    intent_extras: "rule:Türklingel"
```

Extras: `rule:<Name>` startet eine Regel, `timer:<Minuten>` startet den Timer, `stop:true` stoppt das Leuchten, `force:true` ignoriert Bedingungen.

## LED-Belegung (3a)

| Zone | LEDs | Index |
|---|---|---|
| A | A1 (oben) – A11 (unten) | 20–30 |
| B | B1 (unten rechts) – B5 (oben links) | 31–35 |
| C | C1 (unten links) – C20 (oben rechts) | 0–19 |

Basiert auf dem offiziellen [Nothing Glyph Developer Kit](https://github.com/Nothing-Developer-Programme/Glyph-Developer-Kit).
