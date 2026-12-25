# Moving YouTv Plus from Java to Kotlin

The owner asked (2026-11-18) to move the app's code from Java to Kotlin, in numbered batches (batch 1, batch 2, batch 3, ...).
Each batch is one pull request: converted files, a green build and the emulator tests, then merge.

## What gets converted
- **Our app code:** `smarttubetv/` (about 200 files, 25,000 lines) and `common/` (about 210 files, 40,000 lines).
- **`MediaServiceCore/youtubeapi`** is already about half Kotlin; its Java parts come after the app.

## What stays Java, and why
These folders are copies of other people's libraries, kept as source so they can be patched:
`exoplayer-amzn-2.10.6/` (video player), `leanback-1.0.0/` (TV screens), `fragment-1.1.0/`, `SharedModules/`
(commons-io, j2v8, ...), `chatkit/`, `filepicker-lib/`, `slidableactivity/`, `leanbackassistant/`.
Also `smarttubetv/.../tv/ui/mod/` (about 9,000 lines): patched copies of Google's own TV screen classes (search screen,
player controls, grids, link finder), kept close to Google's code for the same reason.
Converting them would change nothing for the user, would make updating them from their authors impossible, and
would risk the player. Kotlin and Java run on the same Android runtime and call each other freely, so mixing is normal.

## Honest notes for the owner
- Kotlin does not make the app run faster: both become the same Android bytecode. The gain is code that is shorter,
  safer against null crashes, and easier to change.
- Kotlin has no effect on Google Play Protect warnings. Those depend on the signing key and on where the app is
  installed from (see docs/CLAUDE.md rule 9).

## How each batch is done
1. Convert the batch's folders by hand, keeping every class name, method name and behaviour the same, so the Java
   code that still calls it does not change. Java callers keep working: `@JvmStatic`, `const val`, `@JvmOverloads`,
   `var x` (gives `getX()/setX()`).
2. Push; the workflow builds both APKs and runs the emulator tests. Fix until green. Then a pull request.

## Batches
| Batch | What it covers | Folders | Status |
| --- | --- | --- | --- |
| 1 | Player buttons and app shortcuts | `tv/ui/playback/actions`, `tv/launchers` (36 files) | done (PR #18), all 4 emulators passed |
| 2 | Small helpers and simple widgets | `tv/util` (not the Glide module), small `tv/ui/widgets` (11 files) | done (PR #19), all 4 emulators passed |
| 3 | Medium widgets | spinner, touch grids, clock, ending time, marquee text, live chat, loading card (9 files) | done (PR #20), all 4 emulators passed |
| 4 | More widgets | loading picture, tag card, icon card, speed marquee, test grid, chat message (6 files) | done (PR #21), all 4 emulators passed |
| 5 | Largest widgets | marquee compat, complex card, navigate title, embed player, video card views, `tv/util/ViewUtil` (10 files) | done (PR #22), all 4 emulators passed |
| 6 | Cards (how videos look in rows) | `tv/presenter`, `tv/adapter` (22 files) | done (PR #22), all 4 emulators passed |
| 7 | Dialogs and settings panel | `tv/ui/dialogs`, `tv/ui/settings` (14 files) | done (PR #22), all 4 emulators passed |
| 8 | Search screen | `tv/ui/search` (6 files) | done (PR #22), all 4 emulators passed |
| 9 | Sign-in, channel, add device, web | `tv/ui/signin`, `tv/ui/channel*`, `tv/ui/adddevice`, `tv/ui/webbrowser` (10 files) | done (PR #22), all 4 emulators passed |
| 10 | Home / browse | `tv/ui/browse` (20 files) | done (PR #22), all 4 emulators passed |
| 11 | App start and shared screen parts | `tv/ui/main`, `tv/ui/common` (8 files) | done (PR #22), all 4 emulators passed |
| 12 | Player screen helpers | `tv/ui/playback` surfaces, seek previews, gestures, fragment bases (14 files) | done (PR #22), all 4 emulators passed |
| 13 | Player screen overlays and controls | `PlaybackActivity`, `PlayerOverlayView`, `ShortsOverlayView`, `VideoPlayerGlue` | done (PR #22), all 4 emulators passed |
| 14 | Player screen main part | `PlaybackFragment` (2,100 lines) | done (PR #22), all 4 emulators passed |
| 15 | Error screens (`common`) | `app/models/errors` (6 files) | done (PR #23), all 4 emulators passed |
| 16 | Search tags and player load errors (`common`) | `app/models/search` (6 files), `exoplayer/errors` (3 files) | done (PR #23), all 4 emulators passed |
| 17 | Settings storage base and frame-rate switching (`common`) | `prefs/common` (2 files), `autoframerate` top level (2 files) | done (PR #24), all 4 emulators passed |
| 18 | Right-click menu items for channel groups (`common`) | `app/presenters/dialogs/menu/providers` (6 files) | done (PR #25), all 4 emulators passed |
| 19 | Player event and presenter interfaces, player helpers (`common`) | `app/presenters/interfaces` (3 files), `app/models/playback/listener` (4 files), `exoplayer/versions` (2 files) | done (PR #25), all 4 emulators passed |
| 20 | Player control interfaces and player constants (`common`) | `app/models/playback/manager` (4 files) | done (PR #25), all 4 emulators passed |
| 21–22 | Settings menu items and groups, chat and comments receivers (`common`) | `app/models/playback/ui` (9 files) | done (PR #25), all 4 emulators passed |
| 23 | Base class of all screens' logic, watch-position store (`common`) | `app/presenters/base/BasePresenter`, `app/models/playback/service/VideoStateService` | done (PR #26), all 4 emulators passed |
| 24 | Sidebar sections store (`common`) | `app/presenters/service/SidebarService` | done (PR #26), all 4 emulators passed |
| 25 | Base class of the player's helpers (`common`) | `app/models/playback/BasePlayerController` | done (PR #27), all 4 emulators passed |
| 26 | Start-up update check, quick restore, video click action (`common`) | `app/presenters/dialogs` (3 of 6 files) | done (PR #27), all 4 emulators passed |
| 27 | Account chooser, update dialog, voice-search bridge (`common`) | `app/presenters/dialogs` (other 3 files) | done (PR #27), all 4 emulators passed |
| 28 | Player engine controller (`common`) | `exoplayer/controller` (2 files) | done (PR #28), all 4 emulators passed |
| 29 | Screen contracts (`common`) | `app/views` (12 of 13 files; ViewManager later) | done (PR #28), all 4 emulators passed |
| 30 | Web proxy settings (`common`) | `proxy` (4 of 5 files; `Proxy` is a copy of Oracle code under its own licence, so it stays Java like other vendored code) | done (PR #28), all 4 emulators passed |
| 31 | Player decoder tweaks (`common`) | `exoplayer/versions/renderer` (5 files) | done (PR #29), all 4 emulators passed |
| 32 | Player helpers: start-up buffer, volume boost, subtitles, zoom (`common`) | `exoplayer/other` (4 of 5 files; DebugInfoManager later) | done (PR #30), all 4 emulators passed |
| 33 | Video source builder and live-stream manifest (`common`) | `exoplayer` (ExoMediaSourceFactory, LiveDashManifestParser) | done (PR #30), all 4 emulators passed |
| 34 | Video, audio and subtitle track matching (`common`) | `exoplayer/selector/track` (4 files) | done (PR #30), all 4 emulators passed |
| 35 | Quality label (`common`) | `exoplayer/selector` (TrackInfoFormatter2; FormatItem waits until the Java files that use its constants in `switch` are Kotlin) | done (PR #30), all 4 emulators passed |
| 36 | Track selector helpers and format items (`common`) | `exoplayer/selector` (TrackSelectorUtil, ExoFormatItem) | done (PR #30), all 4 emulators passed |
| 37 | Small helpers (`common`) | `misc` (BuildKind, LoadingStatus, UpdateFileProvider, BrowseProcessor and its manager, RemoteControlWorker, RemoteControlReceiver) | done (PR #30), all 4 emulators passed |
| 38 | Services, ticks and buffering (`common`) | `misc` (VideoPrefetcher, BufferingDetector, TickleManager, RemoteControlService, BackgroundPlaybackService) | done (PR #30), all 4 emulators passed |
| 39 | Remote keys, crash restore, backup receiver (`common`) | `misc` (KeyTranslator, GlobalKeyTranslator, PlayerKeyTranslator, CrashRestorer, BackupReceiverActivity) | done (PR #30), all 4 emulators passed |
| 40 | Settings items, thumbnails, loading, quick actions (`common`) | `app/models/data` (SettingsItem, SettingsGroup), `utils` (ClickbaitRemover, LoadingManager, TvQuickActions, CopyOnWriteHashList), `autoframerate/internal/UhdHelperListener` | done (PR #30), all 4 emulators passed |
| 41 | Small settings stores and icon helpers (`common`) | `prefs` (NetworkData, HiddenPrefs, DeArrowData), `utils` (CenteredImageSpan, GlideIconFetcher) | done (PR #30), all 4 emulators passed |
| 42 | Sign-in, add device, details and web page presenters (`common`) | `app/presenters` (6 files) | done (PR #30), all 4 emulators passed |
| 43 | Title processors for browse rows (`common`) | `misc` (UnlocalizedTitleProcessor, DeArrowProcessor) | build running |
| 44 | Remote control and accounts settings (`common`) | `prefs` (RemoteControlData, AccountsData) | build running |
| 45 | Backup zip helpers (`common`) | `misc` (ZipHelper, ZipHelper2) | build running |
| 46+ | `common/`: track selector manager, debug info, view manager, presenters, settings presenters, prefs, misc, utils, playback controllers | one or more folders per batch | |
