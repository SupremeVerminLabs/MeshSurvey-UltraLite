# MeshSurvey Ultra Lite — Meshtastic wardriving and coverage maps

A slimmed-down sibling of [MeshSurvey](https://github.com/SupremeVerminLabs/MeshSurvey-MT) for **wardriving and maps**:
log what your Meshtastic radio hears while you move, see it on a map with offline tiles and coverage squares, compare it with
imported propagation predictions, and share it with the community map. The A/B testing, Lab tools and MeshCore support of
MeshSurvey are left out.

For **stock Meshtastic radios**, on Windows and Android. Free and source-available: use, change and share it, but not sell it (see [License](#license)). An AI-assisted hobby prototype with early hardware
evidence; no calibrated accuracy is claimed.

> "Meshtastic" is a trademark of Meshtastic LLC; this project is not affiliated with it.

## How it relates to MeshSurvey
* **MeshSurvey is the primary app.** Ultra Lite was copied from MeshSurvey-MT at
  [`846db46`](https://github.com/SupremeVerminLabs/MeshSurvey-MT/commit/846db46) and keeps the **same database format**, so
  sessions move between the two apps (export/import).
* Both apps upload to and read from the **same community server**, so community coverage squares are shared.
* Both install side by side (different Android package `meshsurvey.ultralite`, different Windows installer and folder).
* On Windows, Ultra Lite uses its own data folder (`~/.meshsurvey-ultralite`) unless you choose **Settings → Data → Use
  MeshSurvey's data folder**. It then uses MeshSurvey's database only at exactly the same format and **never upgrades it**;
  only one of the two apps can have the folder open at a time. (Android apps cannot share their storage: use export/import.)
* Fixes to the shared radio, Bluetooth and database code are made in MeshSurvey first and ported here.

## What it does
| | |
|---|---|
| **Wardriving (passive)** | Logs every reception with time, GPS (phone, radio or NMEA), signal and hops. USB, Bluetooth and TCP radios; background logging on Android. |
| **Map** | Offline tile cache and MBTiles packs, ≈37 m coverage squares, filters, heard-node layer, offline mode. |
| **Prediction overlays** | Import GeoJSON from Meshtastic Site Planner and check measurements against it. |
| **Pings (optional, transmits)** | Private-channel pings and traceroutes, one at a time or every interval while you drive (Active), shown on the map as dots and corner marks; the Pings tab sets them up. |
| **Dual (passive)** | Two radios side by side: live counts of what each heard, per pair, with Stop. Counts only, no winner is named. |
| **Community** | Manual, previewed uploads of pseudonymous squares with privacy zones and withdrawal; the shared community coverage layer. |
| **History and export** | Day-by-day sessions, tracks and coverage; CSV/GeoJSON/KML export. |

**Planned next:** traceroute wardriving: pick target nodes from the list your radio has heard, send traceroutes as you move,
and tag each attempt **full return** (reply with the route both ways), **repeat only** (no reply, but your packet was heard
rebroadcast) or **nothing heard**, on its own map layer. It comes after a transmit-safety pass. See [CHECKPOINT](docs/CHECKPOINT.md).

## Get it
Download the latest **Windows MSI** or **Android APK** from the newest green run under [Actions](../../actions)
(Artifacts: `MeshSurvey-UltraLite-…`). Files from ordinary pushes are named `-dev-untested`.

Build yourself:
```bash
./gradlew :desktopApp:run            # desktop
./gradlew :androidApp:assembleDebug  # Android APK
./gradlew :core:desktopTest          # core tests
```
First use: **Radios** tab on a phone (**Setup** on Windows) → connect a radio → choose a position source. Logging starts as
soon as the radio connects and never transmits; **Open the map** takes you to it. On a phone the bottom bar is Map, Live (the Monitor screen),
History, Radios and Tools (Pings, Compare radios).

Most documents under `docs/` are inherited from MeshSurvey; their parts about A/B tests, the Lab tab and MeshCore do not apply here.

## Network etiquette (enforced in code)
Listening sends nothing. Ultra Lite transmits only what you start: **pings and traceroutes** (Map → Ping / Active, or the
Pings tab), ported from MeshSurvey. A channel ping goes out on a private "meshsurvey" channel that the app adds to a free slot
on your radio only after you confirm; a traceroute goes to a node you pick. Active sends one probe per interval (fastest every
30 s on Meshtastic), stops after 2 h, after 30 min without moving 150 m, on STOP or RX-only, and, as in MeshSurvey, has no
airtime budget or busy-channel pause. **RX-only** (Settings → Transmissions, or the top-bar chip) blocks every transmission.
The A/B test sessions and Lab tools of MeshSurvey are not reachable in this app. The rules below are inherited from
MeshSurvey's radio layer.
Never: public-channel messages, node-info requests, role or routing changes, MQTT. Besides pings and traceroutes, the radio
layer sends only what you turn on yourself (≤ 5-character answers to direct messages during a reference session, and
remote-admin status reads and reboots of your own nodes). The only configuration changes are the private ping channel (after
you confirm) and a user-approved temporary test preset, which is restored byte-for-byte.

## Documentation
| | |
|---|---|
| [User guide](docs/USER_GUIDE.md) · [Get the app](docs/GET_THE_APP.md) | Using the app; downloading builds |
| [Community sharing](docs/COMMUNITY.md) | What is shared, privacy, the community server, the legacy sheet script |
| [Compatibility](docs/COMPATIBILITY.md) · [Hardware validation](docs/HARDWARE_VALIDATION.md) · [Unverified](docs/UNVERIFIED.md) | What is tested and what is not |
| [Architecture](docs/ARCHITECTURE.md) · [Schema](docs/SCHEMA.md) · [Building](docs/BUILDING.md) · [Windows build](docs/WINDOWS_BUILD.md) | Internals |
| [API capabilities](docs/API_CAPABILITIES.md) · [Firmware verification](docs/FIRMWARE_VERIFICATION.md) · [Frequency](docs/FREQUENCY.md) · [Health rules](docs/HEALTH_RULES.md) | Background and method |
| [Limitations](docs/LIMITATIONS.md) | Known limits |

## Credits
Derived from MeshSurvey-MT (Supreme Vermin Labs and the MeshSurvey contributors). Map tiles © OpenStreetMap contributors. Offline place names: GeoNames (CC BY 4.0). Prediction import: Meshtastic Site Planner
GeoJSON. Inspired by MeshMapper for MeshCore.

## License
MeshSurvey Ultra Lite is under the **Supreme Vermin Labs Community License 1.0** ([LICENSE](LICENSE)). In short:

* Free to download and use, at home or at work, with no time limit.
* The source code is open to read, learn from, change and reuse.
* You may share it and your changed versions free of charge, keeping the licence and credit to Supreme Vermin Labs with a
  link back here. Changed versions need their own name and icon.
* Selling the app or a changed version (including paid downloads, subscriptions, paid features or ads) needs written
  permission from Supreme Vermin Labs. Charging for your own work with it, such as installing radios or surveying, is fine.
* The MeshSurvey Ultra Lite name, logo and artwork are reserved to Supreme Vermin Labs.
* Parts made by others keep their own licences; [NOTICE](NOTICE) lists them.

This is a source-available licence, not an OSI-approved open source licence. Versions released before this change,
including v0.1.0, were published under the MIT licence and stay MIT for anyone who got them. To ask about commercial use,
open an issue here. Contributions to this repository are accepted on the terms in section 6 of the licence.
