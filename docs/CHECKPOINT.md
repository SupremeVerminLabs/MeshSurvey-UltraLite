# Checkpoint

## MeshSurvey Ultra Lite: first build, 2026-12-03

Started from MeshSurvey-MT at `846db46` (import commit `4038d2f`). The MeshSurvey-MT checkpoint history up to that commit is in
that repository's `docs/CHECKPOINT.md`.

**Done**
- Renamed so it installs beside MeshSurvey: Android `meshsurvey.ultralite`; Windows package `MeshSurveyUltraLite` with its own
  upgrade code and install folder; desktop data folder `~/.meshsurvey-ultralite`; CI artifacts `MeshSurvey-UltraLite-…`.
  CI run 47152304660 green (core-tests, screens, Android, Windows incl. installed self-test and the three real launches).
- Tabs: Setup, Map, Monitor, History, Dual. The Test and Lab tabs and the Setup "Send tests" buttons are removed. The map's
  Send ping / Hybrid modes are removed (they needed the Test and Lab tabs), so **nothing in this app transmits on its own**.
  The A/B engine is still compiled in core (shared code with MeshSurvey) but not reachable from the UI.
- Dual: per-protocol pairs and Stop as in MeshSurvey; the leader verdict is replaced by "counts only, no winner".
- Meshtastic only: `Station(meshCore = false)`. No MeshCore probe is sent; unidentified links are Meshtastic at once; a
  Bluetooth radio known to be MeshCore is listed as unavailable and refused if used. `MeshtasticOnlyTest` (2).
- Data folder (desktop): own folder by default; Settings → Data → "Use MeshSurvey's data folder" from the next start. Used
  only if MeshSurvey's database is exactly this app's format (read from the SQLite header, nothing opened); otherwise a message
  and the own folder. The lock is taken before the check, so MeshSurvey cannot open the folder meanwhile. `DataFoldersTest` (4).
- Same community server as MeshSurvey (unchanged).

**Verification:** core suite offline against real SQLite (Python bridge): 58 classes, 373 tests, 0 failed, before the data
folder change; `DataFoldersTest` 4/4. CI run 47153667259 (#2) on `07cae35`: core-tests, screens, Android and Windows green
(installed self-test and the three real launches included). Nothing run on hardware yet.

**Not verified:** a Windows run using MeshSurvey's shared folder (both directions: Ultra Lite refused while MeshSurvey is open,
and the reverse); Android install beside MeshSurvey.

## Next
1. **Transmit-safety pass** (Opus, high effort) before any automated sending: MeshSurvey-MT `docs/OPUS_TRIAGE.md` batch 1
   (helper STOP timing, DM re-arm, write-time expiry and receiver identity), ported here.
2. **Traceroute wardriving:** node picker from heard nodes (no typing IDs); send `TRACEROUTE_APP` (portnum 70) with want_response;
   decode `RouteDiscovery` (route, snr_towards, route_back, snr_back); tag each attempt full return / repeat only (own packet
   heard rebroadcast, `TxStatus.RELAY_OBSERVED`) / nothing heard; store with GPS; map layer; conservative pacing reusing
   `AdaptivePings` (spacing, airtime cap, busy-channel pause) and a check of firmware traceroute limits. While two radios are
   connected (Dual), traceroutes are paused or limited to one radio.
3. **Hardware test** with explicit permission to transmit.
4. Optional cleanup: remove the unused A/B engine from core once traceroutes have their own transmit path.
