# Waste Calendar

Upcoming waste collection dates for Kiosk Satellite native dashboards. No extra Home Assistant sensors, templates or credentials.

Kommende Abholtermine für native Kiosk-Satellite-Dashboards. Keine zusätzlichen Home-Assistant-Sensoren, Templates oder Zugangsdaten.

## Features / Funktionen

- English and German card content / Englische und deutsche Karteninhalte
- Automatic calendar detection, optional explicit selection / Automatische Kalendererkennung, optionale manuelle Auswahl
- Upcoming 90 days, sorted and deduplicated / Nächste 90 Tage, sortiert und ohne Duplikate
- Optional next collection per waste type / Optional nur der nächste Termin je Abfallart
- Active dashboard skin and optional urgency indicators / Aktiver Dashboard-Skin und optionale Dringlichkeitshervorhebung
- Configurable icons and colors for packaging, residual, organic and paper waste / Einstellbare Icons und Farben für Gelbe Tonne, Restmüll, Bio und Papier

## Previews / Vorschau

Illustrative previews with example dates, not device screenshots. / Schematische Vorschauen mit Beispieldaten, keine Geräte-Screenshots.

![German card, dark skin](docs/preview-de.svg)

![English card, light skin](docs/preview-en.svg)

## Installation

[![Install in Kiosk Satellite](https://kiosksatellite.com/img/badges/plugin-add.svg)](https://kiosksatellite.com/redirect/plugin/?repository=Stylewarz3/waste-calendar)

Requires Kiosk Satellite **2026.12.17** or newer and Android API 26+. A published stable GitHub release is required for repository installation. The project is awaiting Community Plugins listing.

1. Enable plugins in Settings > Plugin Manager.
2. Select Add plugin, enter `https://github.com/Stylewarz3/waste-calendar` and choose Preview.
3. Review the plugin, then Trust and install and enable it.
4. Enable your waste calendar in Settings > Calendar.
5. Add Waste Calendar / Abfallkalender from Information in the native dashboard editor.

Deutsch: Plugins aktivieren, Repository über Add plugin hinzufügen, prüfen, installieren und aktivieren. Abfallkalender unter Settings > Calendar einschalten und die Karte unter Information hinzufügen. Nach Aufnahme im Community-Verzeichnis ist die Installation auch über Browse plugins möglich.

## Calendar / Kalender

The plugin detects a unique enabled calendar with a waste-related name or entity ID. If none or several match, select the intended enabled calendar in plugin settings. Hidden calendar chips do not disable the source. It reads only one selected calendar, not all calendars.

Bei genau einem erkannten Abfallkalender ist keine manuelle Auswahl nötig. Bei mehreren oder keinem Treffer den gewünschten aktivierten Kalender in den Plugin-Einstellungen auswählen. Ausgeblendete Kalenderchips deaktivieren die Quelle nicht.

Per-card source selection requires getCardSettings and cards.settings, unavailable through KS 2026.12.17. Until a compatible release is verified, all instances share the same source. Card appearance and language remain independent.

## Card settings / Karteneinstellungen

| Setting / Einstellung | Default / Standard | Meaning / Bedeutung |
| --- | --- | --- |
| Language / Sprache | Deutsch | German or English card content / Deutsch oder Englisch |
| Number of dates / Anzahl Termine | 4 | 1–12 displayed entries / Angezeigte Termine |
| Next per type / Nächster je Abfallart | On / An | First upcoming entry of each recognized type / Nächster Termin je Art |
| Urgency text / Heute und morgen hervorheben | Off / Aus | Color date text for today and tomorrow / Datumstext einfärben |
| Urgency background / Zeilenhintergrund | Off / Aus | Optional tinted rows for today and tomorrow / Optionale farbige Zeilen |
| Show title / Überschrift anzeigen | Off / Aus | Display localized heading / Lokalisierte Überschrift |
| Show date / Datum anzeigen | On / An | Absolute date alongside relative date / Datum zusätzlich zur relativen Angabe |
| Packaging / Gelbe Tonne | #E5C747 | Color and icon independently configurable / Farbe und Icon separat einstellbar |
| Residual / Restmüll | #A0A5AE | Color and icon / Farbe und Icon |
| Organic / Biotonne | #AE8B68 | Color and icon / Farbe und Icon |
| Paper / Altpapier | #80CF9D | Color and icon / Farbe und Icon |

All four default icons are mdi:trash-can. Unrecognized event names are displayed as supplied by the source calendar; they are not machine-translated. The SDK manifest supports plain text labels, so editor labels are bilingual rather than automatically localized. The card language controls its heading, recognized waste types, dates, relative dates and status messages. The active skin controls material and primary/secondary text colors; native card size, visibility, actions and background overrides remain available.

Alle vier Standard-Icons sind mdi:trash-can. Nicht erkannte Terminnamen werden unverändert angezeigt. Die Einstellungsbezeichnungen sind zweisprachig, da das SDK keine Übersetzungstabellen für Manifest-Texte dokumentiert. Die Kartensprache steuert Überschrift, bekannte Abfallarten, Datumsangaben und Statusmeldungen.

## Privacy and interfaces / Datenschutz und Schnittstellen

- `host.read`: getCalendars and calendars.state for enabled sources; getCardState and dashboard.cards to avoid polling when no card is shown.
- `ha`: read-only calendar.get_events via host.haCall, for the selected calendar from local midnight to midnight 90 days later. Uses the existing Kiosk Satellite Home Assistant connection.
- `dashboard.card`: publishCardData exposes bounded normalized results to the native card template.
- Refresh on visibility or relevant calendar changes and every five minutes while visible. On request failure the last known upcoming dates remain in memory with a warning. Calendar selection changes clear old data. No persistent event storage, external network requests, telemetry, writes to Home Assistant or credentials handled by the plugin.

Deutsch: Das Plugin nutzt ausschließlich die vorhandene HA-Verbindung, liest nur den ausgewählten Kalender und übergibt die Termine an die native Karte. Keine externen Dienste, Telemetrie, dauerhafte Speicherung oder Änderungen in Home Assistant. Die letzte erfolgreiche Abfrage bleibt bei Fehlern im Arbeitsspeicher verfügbar.

## Development

The official SDK is pinned to commit e7c1c5fa7256e0b9e1792e8af3da90e8203633b6. GitHub Actions uses JDK 21, Android platform 35 and build-tools 35.0.0, runs Java regression tests and packages a DEX plugin. Source archives and the outer Actions artifact are not installable. For developer testing, extract the inner plugin ZIP from the Actions artifact and install via Developer Tools > Install from ZIP. A release tag must match the intended version; published releases receive the manifest, ZIP and SHA-256 checksum from GitHub Actions.

SDK: [Native cards](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/main/docs/dashboard-cards.md), [Calendar API](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/main/docs/ks-api.md#calendars), [Home Assistant API](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/main/docs/home-assistant.md).

Apache-2.0. Independent community project, not affiliated with Kiosk Satellite or Home Assistant.
