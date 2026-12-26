# YouTv Plus: AI memory

A running record for the next assistant (or person). Facts, decisions, lessons, open items. Keep it short and true;
add to it at the end of each piece of work. Never write passwords, keys, tokens or personal data here.
Last updated: 2026-11-05, after version 32.86.

## Where things stand
- Repository: `mbnetworku/YouNew` (public). Work branch: `claude/practical-wozniak-ou260z`. Pull request #2 into `main`
  is open: the owner has not merged it, so `main` is behind the branch.
- Latest published release: **32.86** (all four emulators passed; Settings panel fits the visible space, page list scrolls,
  sidebar redesign). README was fully redesigned afterwards (user-first layout, Q&A, developer section).
- Download: `https://github.com/mbnetworku/YouNew/releases/latest/download/YouTvPlus.apk`.
- Users: the owner tests on a phone (portrait and landscape) and an Android 5.1.1 TV box (KII PRO, USB mouse).

## Version timeline (what each added)
| Version | Added |
| --- | --- |
| before 32.69 | Fork of SmartTube; YouTube TV look; Home without account; Shorts; topic buttons; History not yet in the sidebar |
| 32.69 | History section in the sidebar (also without an account, with an explanatory empty screen) |
| 32.70 | Google sign-in QR code drawn on the device (ZXing), clear steps |
| 32.71 to 32.74 | "Sign in on this TV" (Google's page inside the app) and a pop-up window variant; not published because the Android 8.0 emulator has no WebView |
| 32.75 | WebView check with a message and fallback; sign-in screen with both buttons plus QR |
| 32.76 | One "Clean up my feeds" page (4 switches instead of about 20); no proxy/Conscrypt options, no Drive backup, no DeArrow |
| 32.77 | Fixed player buttons (11), 3 playback modes, hidden Audio delay/Presets/Seek interval, Language top button removed |
| 32.78 | New Settings screen: pages left, options right (one screen, mouse/touch/remote) |
| 32.79 to 32.80 | Settings fits phones (one pane upright, two sideways), animations, back arrow for mouse-only use |
| 32.81 | Choices unfold inside the page (no pop-up), icons on pages and settings |
| 32.82 | More animation (screen in/out, staggered pages, pop on switch, smooth unfold) |
| 32.83 | Settings inside the Home screen next to the sidebar; 26 round coloured icons; rounded card |
| 32.84 | Automatic update (build failed: duplicate FileProvider, fixed by `UpdateFileProvider`; not published) |
| 32.85 | Auto update, readable sidebar icons (90 % opacity, 32 dp), sidebar brand "YouTv Plus" with new mark, panel safety net against invisibility |
| 32.86 | Panel measures itself to the visible space (sidebar open / phone sideways), scrolling page list, sidebar redesign (rounded pills, taller rows), cut-off checks in CI |
| 32.87 | First release signed with the owner's own key (secrets set by `tools/make-signing-key.ps1`) |
| 32.88 | Sign-in screen redesigned: one rounded screen, big QR + code, Google page inside the same screen (`SignInFragment`) |
| 32.89 | Sidebar in touch/mouse mode: no focus-driven open/close (`BrowseSupportFragment.onRequestChildFocus`), tap on current icon toggles the bar, touch on content closes it |
| 32.90 | New account with empty personal Home falls back to the public Home (`BrowsePresenter.signedHomeWithFallback`); loading-arrow watchdog (25 s); player: swipe down hides bar/info, mouse hover no longer restarts the hide timer |
| 32.91 | Player look like modern YouTube: glass round buttons (focus ring, mouse hover), see-through track, red progress with always-visible red knob (`SeekBar`, `lb_control_button_*.xml`, dimens) |
| 32.92 | Player redesigned like YouTube: `PlayerOverlayView` (back arrow + title on top, big round Previous / Play-Pause / Next in the middle, feedback pill) and `PlayerGestures` (swipe left half = brightness, right half = volume, press and hold = 2x speed, tap on video hides controls, swipe down hides); double-tap 10 s is the older `DoubleTapPlayerAdapter` |
| 32.93 | Player compact after the owner's screenshot: big description card hidden (title + channel line now in the top bar of `PlayerOverlayView`), smaller round buttons, Play/Prev/Next no longer repeated in the bottom row, Share button on by default, swipe up shows the Recommended/playlist row |
| 32.94 | Suggestions as a pop-up (`SuggestionsPanelView`): the owner did not like it, going back to the rows under the controls |
| 32.95 | Suggestions are the Leanback rows under the controls again (as in 32.93); the big middle buttons hide while a suggestion card is in front (`PlayerOverlayView.setMiddleVisible`). The pop-up commit was reverted |
| 32.96 | The big middle buttons hide as soon as the Suggestions row is in front (checked every 150 ms through `isOverlaySuggestionsRow`, also when scrolled by touch), return with the controls |
| 32.97 | Liquid glass look (published, the owner disliked it: plain YouTube TV look is wanted) |
| 32.98 | Liquid glass removed again (plain YouTube TV look, as the owner's reference pictures). Endless Home: `BrowsePresenter.onRowsEnd` + `ContentService.getHomeMoreRowsObserve` add 4 topic rows each time the last rows are reached. Search screen compact: `OnScreenKeyboard` keys 28-36 dp (were 44), keyboard on the right (narrow phone: centred, results below), search bar capped to the screen width |
| 32.99 | Search is the first entry of the sidebar and opens inside the Home screen (`SearchPanelFragment` / `SearchPanelView`: query field, mic, suggestion pills, compact keyboard; SEARCH opens the normal results screen, `SidebarService.addSearchOnce` adds it once for old installs, `BrowseSection.TYPE_SEARCH_PANEL`, icon `icon_search.xml`); the search button at the top of Home is gone; CI checks the panel | (first run failed: the CI test did not reach the sidebar after the Settings test, the old 'Search for videos' pill was still at the top; fixed in 33.00: pill hidden in `lb_title_view.xml`, test restarts the app first)
| 33.00 | Same as 32.99 plus the old search pill at the top really gone, CI test restarts the app and checks for it |
| 33.01-beta | Settings list with section headers (Language & Location, About) like YouTube TV; Search panel CI check is a warning (the tap on the sidebar entry is not reliable in CI); beta label |
| 33.03-beta | Two channels: production = normal releases (the download link and the updater's default); beta = tags with 'beta', marked as GitHub pre-releases by the workflow (`gh release edit --prerelease`). About > 'Include beta versions' lets the updater use the newest release of either kind (`AppUpdater.fetchRelease`, `releases?per_page=10`). Also the Search design pass (33.02) |
| 33.04 | First production release of the two-channel setup (production = normal tag, no beta label) |
| 33.05 | **Published 2026-11-12** (run 160, all 4 emulators green). Includes the bug-check fixes (PR #4). Top bar: the topic buttons (Music, Gaming, News, Sports) show on the Home section only (`NavigateTitleView.setTopicButtonsVisible`, called from `BrowseFragment.updateTopButtons`); Settings, Search, History, channels etc. show only the logo. Player starts faster: `ExoPlayerInitializer` waits for 1 s of video before playing (was 2.5 s) and 2.5 s after a stall (was 5 s). Player overlay in Arabic: back arrow mirrored, Prev/Play/Next keep their order. Default video quality on Android 5-6 is 720p AVC 30 (was 1080p60 VP9; `PlayerData.getDefaultVideoFormat`), only for installs that never chose a quality. **Landscape only** (owner's wish: TV design, no portrait): `MotherActivity.lockLandscape` sets sensor-landscape for every screen (skipped on API 26 for see-through windows, which Android refuses); CI checks `landscape lock` with the device upright. Account chooser (`AccountChooserActivity`): logo, accounts and guest button in one scrolling column (they overlapped on a phone held sideways), accounts row scrolls sideways (4+ accounts were cut off), mouse hover lights an account. Player buttons (`PLAYER_BUTTON_YOUNEW`): Seek interval hidden, Open channel and Dislike added (no way to reach the channel from the player before). Like/Dislike pressed before the video data loaded no longer stay lit. CI now opens a video by link (`jNQXAC9IVRw`) and reports player screen, buttons (content descriptions), playing time and recommended rows (warnings, only a crash fails). New player icons: one filled rounded style (owner wanted rounded; Material Symbols Rounded 500 `-fill`, rendered white with Playwright from the npm package `@material-symbols/svg-500`), same file names and sizes (`lb_ic_hq/thumb_up/thumb_down/cc` in leanback xhdpi, `action_*` in common nodpi). Share button hidden on TVs (`VideoPlayerGlue.isTvDevice`: TV mode, leanback/TV feature, or no touch screen). Top bar account and return-to-video icons redrawn in the same style. Video menu (long press) is a fixed set `MainUIData.MENU_ITEM_YOUNEW` (checklist hidden): Watch later added (with a message; without an account it said nothing), Share only on phones, Pin to sidebar / Move / Rename section removed (sidebar is fixed). Not signed in: Like, Dislike, Watch later, Add to playlist and Subscribe ask to sign in (`common/.../misc/SignInPrompt`: Sign in now / Save on this device only (Subscribe only, the old local subscription) / Not now), player, Shorts and video menu. CI with the landscape lock: player test passed on the emulators (buttons, 14 recommended titles, no crash). Fixed: Home Search panel keyboard reached past the right screen edge in landscape (the Home screen shifts the panel without narrowing it): `SearchPanelView.fitKeyboard` pads by the hidden strip and sizes the keyboard to the visible width; test reaches Settings with keys (the short landscape sidebar scrolls); pixel check turns upright screenshots (API 30) |
| 33.06 | **Published 2026-11-12** (release run 43178960030; Android 11 emulator flaked twice - adb offline, then a white screenshot - and passed on re-run, same code). Not merged into main yet. Owner's phone screenshots: Search screen keys covered by the settings/search buttons at the end of the search bar (keyboard placed at a fixed 72 dp) -> `SearchTagsFragmentBase` puts the keyboard under the bar's real bottom; CI `keyboard below the search bar`. Search missing in the sidebar after switching account (the add-once mark was app-wide, sections are per account) -> `SidebarService.restoreState` always enables Search and History. Sidebar icons redrawn (owner asked): Material Symbols Rounded 500, same names/sizes, Shorts kept; `icon_search.xml` replaced by `icon_search.png`. Open: a thin vertical bar at the top right on Home and Search on the owner's phone, source not found |
| 33.07 | **Published 2026-11-12** (release run 43188232198, all green first time). Not merged into main yet. Sidebar rows size themselves to the screen (owner: icons must adjust to phone and TV, no scrolling): `HeadersSupportFragment.fitRowsToHeight` / `applyRowSize` compute the row height, icon size, text size and the top gap from the sidebar's height and the number of entries (TV about 540 dp: as before; phone sideways about 360 dp: smaller rows, all 8 entries fit); re-fitted when the height changes (phone turned) and at every bind. Row size limits: 30-60 dp per row incl. 4 dp margins. CI check `sidebar icons all on the screen` (needs at least 8 `header_icon` nodes inside the screen) |
| 33.08 | Endless Home really endless (owner: the list ended when scrolling down): the 32.98 'add more rows' ran only when the focus was on a card in the last 2 rows, so a finger or a mouse wheel (no focus change) never triggered it. `MultipleRowsFragment.onViewCreated` now watches the vertical scrolling (`checkNearBottom`: last row on screen or cannot scroll down) and calls `BrowsePresenter.onRowsEnd`; a batch with no row is retried up to 3 times (`retryMoreRowsIfEmpty`). CI `endless Home` scrolls Home 16 times and counts different titles (warning only, needs YouTube). Owner also asked for a redesign of every Settings function and the whole app: too broad, asked which parts first. Top header: no buttons any more (owner: no icons, no shortcuts, accounts only in Settings): account button hidden in `NavigateTitleView.updateButtonsVisibility` (`mIsAccountViewEnabled = false`), topic shortcuts hidden (`BrowseFragment.updateTopButtons` passes false); only the logo and, while a video plays in the background, the return button stay. Settings > Accounts (`AccountSettingsPresenter`) has choose / sign out / add account |
| 33.19 | FOUND BY THE README SCREENSHOT RUN (first time the app was SEEN, API 30 emulator, 640x320): (1) Settings (in Home and as its own screen) used only the LEFT HALF of the screen: `SettingsPanelView.onMeasure` limited the panel with `Resources.getDisplayMetrics()`, which on a phone/emulator that is turned sideways by the landscape lock reports the UPRIGHT size (320 wide); fixed with the window's real size (`tv/util/WindowSize`, also used in `SearchPanelView.visibleWidth` and the keyboard overflow check, and a re-measure after attach). Likely also behind the old Home search keyboard overflow flake (A at x=531, G missing on API 21). Other places that still read `getDisplayMetrics().widthPixels`: `SearchTagsFragmentBase`, `OnScreenKeyboard`, `HeadersSupportFragment` sizing, `SettingsPanelView.buildScreen` (narrow check): check them if layouts look wrong sideways. CI FAILURE of the Settings redesign on API 26/30 ('settings panel in the Home screen: MISSING', the Android Messaging app on the screen): CAUSE = touch mode. The emulator tests tap first, so Android is in touch mode and only views focusable in touch mode can hold the focus; the first remote key then focused the first focusable view, the BACK ARROW, and OK on it closed Settings (the test then sent more keys to the launcher, whose OK opened Messaging). Real users with a USB mouse (the owner's TV box) hit the same: after a click the first remote key landed on the back arrow. Fix: the Settings pages are `setFocusableInTouchMode(true)` with `ViewUtil.enableSingleClick`, and the chosen page gets the focus when the panel is attached. Lesson: every list that should take the focus first must be focusable in touch mode. SETTINGS REDESIGNED AGAIN, YouTube TV look (owner: "do the whole setting design, make it similar like YouTube TV app"; the owner also said "design complete setting" about the sidebar): `SettingsPanelView.buildVerticalScreen` (screens >= 520 dp wide): black screen, back arrow + "Settings" top left, the pages as a list down the left (icon + name, the chosen page is a white pill, black icon/text), a thin line, the options on the right WITHOUT a box and without icons in front of each option; narrower windows keep the tabs on top (`mVertical`). Sidebar (the Home icon column) not changed. CI `audit_settings_pages` scrolls the left list too. Not seen on a device. EMPTY SCREENS redesigned (owner: "different message, redesign that screen", the screens with the sidebar and the sad cloud; which screen exactly was not clear, History/Subscriptions/Sign-in were assumed): `ErrorDialogFragment` now shows an icon in a round badge (History clock, Subscriptions, account; the sad cloud stays only for a load error), a bold title line over a softer text (first line of the message = title), and a rounded button (white when focused); messages rewritten (`younew_no_history`, `younew_no_subscriptions`, `younew_signin_screen_message`, buttons `younew_history_signin_button`, `younew_find_channels`, `younew_signin_button`). The sidebar stays (it is the Home navigation); ask the owner what they want changed about it. (2) The empty History text was cut off at the right edge: lines shortened (`younew_no_history`). The new loading screen, Search keyboard, History sign-in button and the shortened player settings (3 entries without a loaded video) looked right in the pictures. Gallery pictures for the README come from a temporary marker file `.github/scripts/dump-shots` (prints JPEGs as base64 in the log); REMOVE the marker after the README pictures are made. |
| 33.17 | Owner: History shows only 3 videos, wants the WHOLE YouTube history of the Google account ("important"). Cause (code): signed IN, History loads the account history (`YouTubeContentService.getHistory` -> `BrowseService2.getHistory`, TV `FEhistory`, with continuation on scroll); signed OUT it falls back to the videos watched in this app (`VideoStateService`, `BrowsePresenter.authCheck`), so the owner most likely is not signed in. NOT verified on the owner's account (not signed in there is my reading). Change: signed-out History now says so once per run (`SignInPrompt.showLocalHistoryNotice`, strings `younew_history_local_only`, `younew_history_signin_button`) and offers Sign in; the empty-History screen (`NoHistoryError`) now has a Sign-in button instead of Search and mentions the account history. If the owner is signed in and still sees few videos: ask for the account, check YouTube pause-watch-history, and read the History response. 33.18: owner asked (important) for a redesigned loading screen, fixes for the player loading screen, and a check of the player Settings ("opening setting is weird, too many options"). LOADING: `YouNewLoadingView` redrawn (clean ring with a red turning arc and a small play mark, no orange TV badge) with a line of text under it: "Loading...", after 7 s "Still loading... the connection may be slow", after 20 s "This is taking long. Press Back to leave, or wait."; the player can put its own line through `common/.../misc/LoadingStatus` ("Trying again... (n of 8)" during the automatic reloads of `ErrorFixerController`, cleared on play, on give-up and when the player closes); strings `younew_loading*`. Before, a slow or failing video showed only a spinner for a long time. OTHER SPINNERS (owner: "this weird spinner"): the two system spinners were replaced by the same ring (`YouNewSpinner`, no text): the loading card at the end of a list (`view_loading_card.xml`, `LoadingCardView`) and the picture of a video card while its preview loads (`widget_preview_card.xml`, `PreviewCardView`, the red arc around the play mark on the Mix card in the owner's screenshot). If another weird spinner is still seen, ask for a screenshot. PLAYER SETTINGS (the gear button "Advanced playback settings", `HQDialogController`): short list `SHORT_LIST = true`: Video quality, Audio language, Video zoom, Sleep timer. Hidden (not deleted, set false to bring back; most are also in Settings > Player): Audio formats, Presets, Network engine, Video buffer, Audio delay, Pitch effect, and the categories other controllers add (auto frame rate). Not changed: how the dialog opens (a panel on the right whose rows open another page each); the owner's words "opening this site is very bad" were not fully clear, ask what they mean if it is still bad. Not seen on a device. Player screen: the owner does not want the left and right sliders ("no need for Android TV"): the swipe up/down on the left half (brightness) and right half (volume) of the video is hidden (`PlayerGestures.LEVEL_GESTURES_ENABLED = false`; tap to hide, double tap to skip and press-and-hold 2x speed stay), and the swipe-from-the-left-edge "back" (Slidr, `MotherActivity.initEdgeSlide`) is off on the player screen only (`isEdgeSlideEnabled` overridden in `PlaybackActivity`); other screens keep the edge swipe. The thin grey vertical bar seen next to the mic and the back arrow in the owner's screenshots is still unexplained. Subscriptions screen redesign (owner: the screen with the channels they subscribed to, in all three builds): `channel_card.xml` / `ChannelCardPresenter`: round picture 52 dp, red ring + red dot + "New videos" line for channels with new videos (`younew_channel_new_videos`), 16 dp rounded highlight for focus and a lighter one for the mouse hover, list 224 dp wide (was 200). Layout only; no change to what is loaded. Not seen on a device yet. |
| FAST test build | Owner asked for ONE separate test version, to compare speed on the phone, without touching the current releases (and to change project id, app id and name). Gradle property `-PyounewFast` (`smarttubetv/build.gradle`): app id `com.younew.tv.fast`, name "YouTv Plus Fast" (`smarttubetv/src/stfdroidFast/res`), so it installs NEXT TO the normal app (separate data: sign in again). Differences from the normal build: R8 code + resource shrinking (`proguard-fast.pro`, conservative: no renaming, keeps app/player/reflection libraries), video start wait 1 s / 2.5 s (`ExoPlayerInitializer`), no self-update (`AppUpdater`, `BuildKind.isFast`). Released ONLY by a release tag that contains "fast" (for example `v33.16-fast`): the workflow builds it (`Build the Fast test build`), the emulators test its RELEASE apk (`TEST_FAST=1`, package `com.younew.tv.fast`), and the release is a PRE-RELEASE with only `YouTvPlus-fast*.apk`, so `releases/latest` and the normal download links never point to it. Not a change of language: Kotlin/Java speed is the same; the time goes into YouTube requests. Release it FROM MAIN (workflow file rule). |
| 33.16 | Fixes from the queue/overload audit (`docs/QUEUE-BACKPRESSURE.md`, section 18): playback reload backoff + 8-attempt limit (`ErrorFixerController`), video-info loop stops when abandoned (`VideoInfoService`), 60 s call timeout for API calls (`RetrofitOkHttpHelper.kt`), overflow policy that never runs network tasks on the main thread (`RxHelper`, both copies), lounge loop pause + shared client (`LoungeService`). Not tested on a device (emulators cannot decode video). Left unchanged: metrics, rate limiter, endless Home memory cap. |
| 33.15 | Owner (screenshot of the full Search screen, `SearchTagsActivity`: mic, search bar, settings and search buttons, compact keyboard on the right, suggestion pills below): "if I click the search bar it should go to the keyboard". `SearchTagsFragmentBase`: touch or OK (DPAD_CENTER) on the search bar now puts the focus on the first key of the on-screen keyboard (`OnScreenKeyboard.focusFirstKey`) and shows it again if it was hidden; the system keyboard no longer opens from the bar (physical keyboard typing still works). Also noted again in that screenshot: a thin grey vertical bar left of the mic (the unexplained bar from 33.06); source still not found. The empty area on the left of the keyboard is where the suggestion list shows after typing. |
| 33.14 | Owner: video shows "403" and loads very slowly, same on the modern and legacy builds (Android 14), so not caused by the two builds. Cause (from the code, NOT proven on a device): `VideoInfoService.CLIENT_LIST[0]` (TV client) is asked first for every video and after every app exit (`ViewManager.clearCaches` -> `resetClient` goes back to TV); TV stream links give 403 (a TODO in the file says the TV clients are broken by the -tcl player variant), then `ErrorFixerController` first resets the PoToken cache (slow) and only then switches client. Fix: `VideoInfoService.getClient()` now starts with the client that worked after a switch (`recallWorkingClient`, own prefs file `younew_client`, valid 24 h, refreshed while it keeps working; after 24 h the first client is tried again). Side effect: while a non-TV client is used there is no signed-in (auth) playback data from that client. Cannot be tested in CI (emulators cannot decode video). |
| 33.13 | (in progress) Owner asked for TWO separate builds, one for Android 5 and one for the latest Android. `smarttubetv/build.gradle`: gradle property `-PyounewModern` builds the "modern" variant (minSdk 26 = Android 8+, resValue bool `younew_modern`=true, files named `YouTvPlus-<ver>-modern-<cpu>.apk`); without it the normal "legacy" build (minSdk 21) with the old names. Release files: legacy `YouTvPlus.apk`, `YouTvPlus-<cpu>.apk` (unchanged, so old installs keep updating); modern `YouTvPlus-modern.apk`, `YouTvPlus-modern-<cpu>.apk`. `AppUpdater.pickAsset` picks the modern files in the modern build (falls back to the normal ones). Workflow `build-apk.yml` builds both (copies each build's files to `dist/` first), checks minSdk (modern must be 26), release notes explain the two. smoke-test.sh: Android 8+ emulators install the modern debug APK, older ones the legacy one. RULE: this workflow change must be released FROM MAIN (merge first, then dispatch with ref main) because releasing from a branch whose workflow differs from main gave 403. |
| 33.12 | TEST build: owner reports "error 403 while playing a video" on Android 14 in the new version (33.11; unknown whether 33.09 had it; no screenshot yet). The only video-path change since 33.04 was the faster start (`ExoPlayerInitializer` 1 s / 2.5 s); put back to 2.5 s / 5 s. The 720p default applies to Android <= 6 only, so not the cause on Android 14. If 403 stays: it is YouTube-side (poToken/client, `ErrorFixerController` switches client on 403) and needs a MediaServiceCore update; then restore the fast start. |
| 33.11 | Release v33.11 dispatched from the branch (publishes only if all 4 emulators pass). Owner asked: Settings redesigned like tabs, no motion (slow), a progress bar for the update, better Settings icon. `SettingsPanelView`: pages are now a row of tabs on top (scrolls sideways on narrow screens; Left/Right choose a tab, Down goes to the options), options in one rounded card below, always both visible (no one-pane mode, no group headers); ALL animations removed (slide-in, grow, pop, fade, unfold, rotation): only focus/press colours remain. Settings > About: "Check for updates now" no longer opens a second screen (it had no way back with a mouse): "Update available: X" with Update now / Later buttons shows IN the page (`STATE_AVAILABLE`, `startUpdate`, `dismissUpdate`); the start-up check still asks with the old dialog. Tabs are text only. `AppUpdater` now publishes its state (`getState/getPercent`, `ProgressListener`: checking, downloading %, installing, failed, up to date) and the panel draws a text line + bar under "Check for updates now" (`addUpdateProgress`); the 25% pop-up messages are gone. Sidebar Settings icon and all Settings icons (`younew_ic_*`, were coloured round pictures) redrawn as plain white outline icons like YouTube (Material Symbols Outlined; tab icons are tinted black on the chosen tab). CI `audit_settings_pages` scrolls the tab row sideways. NOT TESTED ON A REAL DEVICE; first build is CI-only. |
| 33.10 | Version bump only: re-release of the 33.09 content after the merge of PR #6 into main (owner asked for a new release). |
| 33.09 | (33.08 was never published: its release run failed on a CI false alarm; 33.09 includes everything of 33.08.) FIRST COMPLETE BUTTON AUDIT (push run 43269096902, commit 1c5ca18): API 21 and 22 pressed 25/25 buttons: all WORK (8 sidebar icons, 7 Settings pages, 10 player buttons incl. Like/Dislike/Subscribe -> sign-in question, Open channel -> ChannelActivity); API 26: Open channel NO VISIBLE REACTION once (slow lookup) and the Settings pages not on the screen (one-pane state). Open channel now shows 'Could not open the channel...' when the lookup fails or has no channel id (`ChannelPresenter.extractChannelId`, string `younew_channel_not_opened` EN/AR). Owner asked to refine every button/open/close flow, one by one. Audit so far: (1) FIXED: the Back key in Settings inside Home closed the whole app (`BrowseActivity.onBackPressed` finished at once; only the panel's own arrow went back): now `BrowseFragment.onBackStep` -> `SettingsPanelFragment.onBack`: options -> list of pages -> sidebar, then the next Back leaves the app (one Back on Home still leaves, an earlier decision); CI `Back inside Settings keeps the app open`. (2) Player/Shorts already step back before closing. (3) FIXED: dialogs (video menu, playlists, share: `AppDialogActivity`) closed with Back/Left/Right/Menu but not by tapping outside the panel (mouse/finger): `AppDialogActivity.dispatchTouchEvent` closes on a clean tap (down and up both outside `R.id.settings_preference_fragment_container`, moved < 24 dp); never closes when the panel cannot be measured; overlay dialogs excluded. NOT covered by CI (needs a dialog on screen). (4) Settings option names are the original app's strings; not renamed (CI looks for page names such as General/Accounts). Not done: first-run welcome. CI now has a BUTTON AUDIT (`audit_sidebar_buttons`, `audit_settings_pages`, `audit_player_buttons` in smoke-test.sh): presses each sidebar icon, each Settings page and each player button on the emulator and writes `button-report.txt` + a `BUTTON REPORT` block in the log: WORKS (screen changed / opens another screen), NO VISIBLE REACTION, NOT ON THE SCREEN (not tested). Only a crash fails; the rest is information. Read the BUTTON REPORT of every CI run. THIRD SHORTS RESULT (push run 43286243509, commit 4840a63): API 26 diagnostics: after the swipe/keys the front window stays PlaybackActivity, the screen texts are unchanged, and the app log shows only OkHttp lines repeating every 1-2 s (video-info answers with long country lists): the emulator cannot decode video (earlier 'video plays: WARNING') so the app keeps retrying the current video and never moves on: an environment limit, not proven to be an app bug (API 21, which plays video, passes all 34). The ErrorFixer retry loop with no way to skip an unplayable Short is worth a look later. Search panel keyboard flake on API 21 'emulator' mode: keys A-E on the screen at x=531..640, the rest outside: `SearchPanelView.fitKeyboard` now measures the keyboard's real right edge after layout and pulls the content in by the overflow. SECOND SHORTS RESULT (push run 43280652712, commit 97f97cf): API 21: ALL Shorts steps WORK incl. swipe up/down and Down/Up keys (34/34 buttons); API 22: Channel no reaction once (slow lookup) so the rest was not reached; API 26 and 30: open/Like/Dislike/Subscribe/Channel WORK but swipe AND keys give no change in 36 s (so probably not touch handling; maybe the next Short does not load there, or a real bug in next-Short on Android 8+: unproven; the test now prints the app log lines and screen texts when nothing changes). Search keyboard phone check passed on all 4 this time. FIRST SHORTS RESULT (push run 43275667699, commit d25fd0e): open a Short from the Shorts section WORKS (API 21/22/26; API 30 reported 'no reaction' only because the front window was empty for a moment: `front_window` falls back to the resumed activity now); Like/Dislike/Subscribe WORK (sign-in question), Channel WORKS; swipe up/down gave NO VISIBLE REACTION after 10 s on all emulators: unclear whether the Shorts are just slow to load: the test now waits up to 36 s per step and also tests the Down/Up keys to tell touch from key logic. Search panel keyboard flake on API 21 'phone' mode happened again (3rd time): check_keyboard now prints the position of every key on failure. (also `audit_shorts_player`: opens the Shorts section, opens the first Short, presses Like/Dislike/Subscribe/Channel and swipes up/down; screenshots shorts*.png). First report (run 43262246040, API 21/22/26): all 8 sidebar icons WORK; player Subtitles, Speed, Quality, Add to playlist, Share, Search WORK (open a dialog / the search screen); Settings pages Accounts/General/Player/Language WORK (the others were below the short screen, now the test scrolls the list); NO VISIBLE REACTION for Like, Dislike, Subscribe (the 'video data loaded?' check came before the sign-in question, so without an account only a brief note showed: FIXED, sign-in is asked first now) and Open channel on API 21/22 (looks the channel up first, slow emulator; works on API 26: the test waits longer now). The 'Back inside Settings' check failed on API 30 only because `mCurrentFocus` was empty for a moment (the app was still there): the test uses the resumed activity now |

## Bug check after 32.92 (2026-11-11, not released, no version change)
Found by reading the custom code and building locally; fixed on branch `claude/bug-check-fixes`:
- Settings > Accounts builds its options later (avatars are fetched). The panel's one-time capture could be used by
  another page, or the accounts list opened as an old pop-up after the panel had moved on or closed. Now the page takes
  the capture when asked (`AppDialogPresenter.takeCapture`) and hands it back with `showDialog(title, onFinish, capture)`.
- Player: press-and-hold 2x stayed on if the screen was left (or the "finger up" was lost) during the hold.
  `PlayerGestures.release()` is now also called in `PlaybackFragment.onPause`, and a new touch restores the speed.
- Updater on Android 8+: the "allow installing apps" question came after the download, and the file was thrown away.
  It is asked before the download now (`AppUpdater.askForInstallPermission`).
- Shorts on a phone: a swipe up or down now goes to the next or previous Short (`PlaybackFragment.onShortsMouse`);
  before, only the remote's Up/Down or the mouse wheel could. Held upright, the video takes the whole width, so the
  title and buttons were placed off the screen: `ShortsOverlayView.updateHole` now puts them over the lower part of
  the video (with text shadows) when there is no room beside it. Wide screens are laid out as before.
- Settings icons in Arabic: `SettingsPanelView.iconFor` matched English words only, so in Arabic every setting got
  its page's icon. `englishName` now looks the name up in the app's English texts (read once, by reflection on
  `common.R.string`; the release is not minified).
- Local lint (`lintStfdroidRelease`, not part of CI) had 77 errors, all `MissingTranslation` in
  `smarttubetv/.../values/strings.xml`: the unused Leanback sample texts and internal keys are now marked
  `translatable="false"` (not deleted), the 9 texts that can appear got Arabic. Lint: 0 errors. The `younew_*`
  strings match in English and Arabic. The remaining warnings are in the original SmartTube code and were left alone.
- CI does not open Shorts and has no upright-phone run, so the Shorts changes are built but unseen: ask the owner
  for a screenshot of a Short on the phone, upright and sideways.
- Not checked by a person or an emulator in the sandbox (no KVM): only the CI emulators can show the screens.

## Decisions and why
- **Settings panel is one custom view** drawn from the existing presenters' option lists (`setCapture`), so every kept
  setting still works and keeps its saved value. The old option dialog was a second transparent screen that
  swallowed touches.
- **Hide, do not delete.** Removed options are commented out with `YouNew: hidden`, saved values stay.
- **Releases only through CI**, gated by emulator tests, because the sandbox cannot build and the owner cannot verify.
- **Updater needs a public repo** and the same signing key for every build.
- **Name:** the app is "YouTv Plus" (not "YouTube TV Plus": "YouTube TV" is Google's trademark; the owner chose the safe name).
- **Icons:** the sidebar icons stay as they are (owner's wish); the settings icons are new round coloured ones.

## Lessons learned (mistakes made, fixed or still relevant)
1. Early advice "install over the current version, no uninstall needed" was wrong: CI builds without the owner's key
   get a new debug key each time, so Android refuses the update. The owner stayed on an old build for a while.
2. A green emulator test only meant "did not crash". A blank Settings panel passed. Tests now read the screen,
   look at pixels, tap, run with animations on, and fail on error dialogs and cut-off text.
3. The first emulator-passing version had an `Application Error` dialog on the About page that no log check caught;
   it did not reproduce in the next run. Watch for it (`check_crash` prints `APP ERROR DIALOG at:`).
4. The Home screen moves a main fragment right when the sidebar opens without narrowing it: custom views must clamp
   to the visible area.
5. Texts set from code override layout texts (sidebar brand).
6. `getContentLengthLong` and other API 24+ calls fail lint on minSdk 21.
7. A transient `HTTP 504` while downloading Gradle is GitHub; re-run.

## Open items
**Needs the owner**
- RESOLVED 2026-11-13: v33.09 PUBLISHED (release run 43362885215, commit 3c986ec) after the workflow file was put back to main's version: the 403 cause is CONFIRMED. RULE: never change `.github/workflows/*` on a branch you release from; make workflow edits on main (merge first), or release before editing. Cause of the 403 (was a hypothesis): the release job's token may not create a tag on a commit whose `.github/workflows/` files differ from `main` (33.05-33.07 were tagged before the workflow file was changed on the branch). The workflow file was put back to main's version; keep workflow edits for after a merge to main, or merge first.
- 2026-11-12 ~18:15: the release run of v33.09 (run 43273628167, commit 50d035c) passed ALL 4 emulators but its last job `attach-to-release` fails at `gh release create` with `HTTP 403: Resource not accessible by integration` (twice; v33.05/06/07 worked with the same workflow, job has `permissions: contents: write`). The assistant cannot see or change repository settings. Ask the owner to check: Settings > Actions > General > Workflow permissions (Read and write), Settings > Rules (rulesets / tag protection for `v*`), Settings > General > Releases (immutable releases), and what was changed today. The finished APKs are in the run's artifact `YouNew-apk` (Actions page). Until fixed no new release can be published; v33.07 is the latest one.
- Try 33.05 on the TV box and phone: is a video start faster, are the new player icons and buttons right, does the sign-in question appear when not signed in? Merge pull request #5. Send screenshots of the player.
- Add the four GitHub secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` = `youtvplus`, `KEY_PASSWORD`) using
  `tools\make-signing-key.bat`; then one more uninstall + install; after that in-app updates install over each other.
  The assistant cannot set secrets and must not store the password.
- Merge pull request #2 so `main` has the work.
- Tell what Google Play Protect said (if it warned): the assistant cannot bypass it; a real key, "Install anyway" or
  Play Store/F-Droid are the options.
- Send screenshots after each release (the assistant cannot open the CI screenshots).

**Backlog ideas**
- "Recommended" section ("Because you watched ..." rows from local history). Started earlier, paused; nothing committed.
- Redraw the other sidebar/top-bar icons as round (owner asked only to keep the sidebar icons unchanged for now).
- Animate other screens (Home cards, player controls) if the owner wants.
- Investigate whether the About-page error dialog (see lesson 3) is real.

## Environment facts
- Sandbox network: on 2026-11-11 `dl.google.com` and `jitpack.io` were reachable, so a local build worked: Android
  command-line tools + `platforms;android-34` + `build-tools;34.0.0`, JDK 17 (Gradle 7.5 fails on JDK 21),
  `bash ./gradlew assembleStfdroidDebug`. Maven Central sometimes answers HTTP 429: wait and retry. No KVM, so no
  emulator. Earlier sandboxes had these hosts blocked. GitHub API reachable.
  GitHub blob storage (artifact download) is blocked, so CI screenshots cannot be opened from the sandbox.
- Only the working branch can be pushed; tags cannot be pushed from the sandbox: releases go through the workflow's
  `release_tag` input.
- GitHub tools available: list runs/jobs, read logs, trigger/cancel runs, latest release. No secrets API.
- CI emulators: API 21, 22, 26 (x86), 30 (x86_64). API 26 image has no WebView. `uiautomator dump` works on them.

## Owner preferences
- Wants things to work on the TV box with a mouse, and on the phone in portrait and landscape.
- Wants a modern look: rounded everything, readable icons, no animations (owner found motion slow, 2026-11-13), fewer settings, one place for each
  function, no pop-ups and no extra screens.
- Prefers plain language; wants the download link and install steps with each release.
- For Windows helpers: a `.bat` that elevates itself and runs PowerShell.

### Settings screen came out black in some emulator pictures (diagnosed 2026-11-18)
- The gallery run showed black pictures of random Settings pages (not the same ones each run) while the app was alive,
  the screen on, `SettingsScreenActivity` resumed and focused, but no texts in `uiautomator dump`. So a real blank window,
  not a capture glitch. Likely cause: the enter transition (`settings_enter`, alpha 0 to 1) stuck when two Settings
  screens were started one after the other. Fix: `SettingsScreenActivity` uses no transition (also the owner's wish: no
  animations). Not verified on a real device. If black pictures remain, look at the `SHOTRETRY` lines in the log.

### Code check 2026-11-18: scrolling, playback, Settings > Player (branch `claude/project-thread-ueoap2`, not released)
Owner asked to check the whole app, focus on scrolling, playing videos and the player settings. Found by reading the
code; built and tested only by the CI emulators (cannot show touch scrolling or real playback):
- SCROLLING: lists loaded their next page only when the remote's focus reached one of the last cards. A finger, a
  mouse drag or the wheel scrolls without moving the focus, so History, Subscriptions, a channel's videos, the Shorts
  grid and every Home row stopped after the first page on the phone and with the TV box mouse (the same cause as the
  33.08 endless-Home fix, which covered only the Home rows going down). New `ListEndWatcher` (browse/video) watches the
  scrolling of each row (`MultipleRowsFragment`) and grid (`VideoGridFragment`, `MultiVideoGridFragment` grid 2).
  `BrowsePresenter.continueGroup` now loads one page per list at a time (`mContinuing`); before, two requests for the
  same page could add the same videos twice.
- PLAYER GESTURES: `PlayerGestures` took the screen size from `getDisplayMetrics()` (upright size on a phone held
  sideways, see 33.19): the bottom area kept for the controls was off the screen. Now the window's size.
- PLAYBACK (403 / slow start): `VideoInfoService` remembered the working client only when the client changed, so the
  memory ran out a day after the switch even while it kept working; after the next app start the slow 403 round
  came back. It is refreshed now (at most once an hour) while the client keeps working.
- SETTINGS > PLAYER: "Video speed" was a button that opened an old-style pop-up over Settings (only page that did).
  Speed and "Remember speed" now unfold inside the page like every other option, in Home and on the Settings screen.
- Layout: `SearchTagsFragmentBase` (narrow check, search bar width) and `SettingsPanelView.buildScreen` no longer read
  the upright width from `getDisplayMetrics()`.
- SPEED (owner chose "fix the slow parts one by one" over a rewrite of the whole app, 2026-11-18): endless Home now
  stops at 70 rows (`BrowsePresenter.MAX_HOME_ROWS`); before it grew without limit and slowed the TV box after a
  long scroll. Leaving Home and coming back starts it fresh. Next candidates: measure video start on a device.
- Batch 2: the player's suggestion rows and the Search result rows load more by touch/mouse too (`ListEndWatcher`
  is public now; `SearchTagsFragmentBase.onRowScrollEnd`); `SuggestionsController.continueGroup` loads one page per
  row at a time (requests with a callback still always run).
- PR #16 (batches 1-2) MERGED 2026-11-18. Batch 2's run failed on API 21 only: the old Home search keyboard flake
  ('phone' mode, keys A-E at x=531..640, G missing), the other 3 emulators green. Fix attempt (batch 3):
  `SearchPanelView` re-checks the keyboard's place after every layout of it (`pullKeyboardIn` from an
  OnLayoutChangeListener), not once right after `fitKeyboard`; `isNarrow` before layout uses the longer screen side.
- Batch 3 push run green on all 4 emulators. PR #17's API 30 job failed twice with `adb: device offline` about
  30 s after launch (no crash in logcat): the fresh emulator drops adb, `adb root` then failed and the test skipped
  to "App process is not running". Fix in `smoke-test.sh`: `wait_device` (waits for adb to answer again) after the
  first 30 s and before the final process check, and `get_root` (3 tries, checks `uid=0(` in `id`; Android 5
  has no `id -u`, a first version checked that and silently skipped all checks on API 21/22 while showing green).
  A missing adb root is now `CHECK adb root: FAILED`, so a run can never go green without the screen checks.
- API 21 keyboard flake seen again on 6f3c271 ('emulator' mode: only key row 1 and the suggestion texts 128 px to
  the right, rows 2-5 in place; a moment later the same dump showed everything in place and typing A/B worked).
  Looks like the dump catching the panel mid-slide or a stale Android 5 screen-reader cache. The test's settle
  loop broke at once because it ignored keys missing from the dump; it now needs G, DELETE and SEARCH all present.
- Not done (needs the owner): the player's gear menu (quality, audio language, zoom, sleep timer) is still the old
  right-side panel, not the Settings look; asked the owner what "player settings different on every screen" means.

### 33.35: small glass search box, glass buttons, time bar in small steps (2026-12-25, published 2026-12-26)
Owner: glass for the top like the side menu; a first version as a long bar was refused ("I need only the search area, the mic area, not that
big"). Then: the Search page must look the same, the box a little wider, the time bar must not jump 10 seconds, the buttons must stay in sight.
- SEARCH BOX: `GlassPanelView` under the microphone and the search words only (`NavigateTitleView.setGlass`, `placeGlass`); the logo has no glass.
  Sizes are in `dimens.xml` (`younew_top_*`); the width is about that of YouTube's own box. The top line stays while the page scrolls
  (`BrowseSupportFragment.IS_TOP_BAR_FLOATING`), a soft fade under it keeps texts apart (`addShade`).
- SAME ON THE SEARCH PAGE: `GlassSearchBox` (new) for the keyboard page and the results, at the same place and size as on Home, so nothing jumps.
  Behind it on the results: the rows (`header.z = 1f`, because the glass must be painted after them). On the keyboard page nothing lies behind it.
- WIDE GLASS: there is mostly nothing right behind it, so it takes its colour from the videos 40-90 dp below, upside down and faint. It follows
  the page 110 ms after a change (`WIDE_MS`), so never in the first picture of a movement, which is the most work for the rows. The finished
  glass is one hardware layer.
- BUTTONS: one look for all, `younew_glass_button_states` (at rest `younew_glass_button`, chosen `younew_glass_button_lit`; colours
  `yn_glass_button_*`). Used by SPACE / CLEAR / SEARCH, Filters, the channel page, empty pages, the sign-in page (its main button stays red),
  and the player (`PlayerButtonView`; `ControlBar` draws one glass behind buttons that belong together). It is a plain drawing without a
  blurred page behind it, so it costs nothing while moving. Still white when chosen: letters of the keyboard, suggestions, player buttons.
- TIME BAR (`PlaybackTransportRowPresenter.ViewHolder`): one press = 5 s, quick presses grow up to 1/60 of the video, a held key runs 2-20 % of
  the video per second. The mark glides (`moveMarkTo`). The video jumps ONCE, 0.5 s after the last key; OK = at once, Back = stay, Up/Down =
  jump and go to the buttons. Leaving the screen ends a move (`endSeek`). Before: 10 s each and the video loaded after every press.
- The step is `PlayerData.getSeekIncrementMs`. The old standard (10 s) is replaced by 5 s once (field 63); a choice made by the user stays.
- The buttons stay while moving; the Pause picture doesn't change meanwhile. The preview picture stands above the mark (`placePreview`), and the
  turning dots (`R.id.younew_loading`) are hidden until the video jumps: they covered it.
- MEASURED (Android 12 box, prepared, signed-out copy, same minutes, with / without the glass): late pictures right
  4 / 3 %, down 10 / 6 %, up 5 / 3 %, first cards 8 / 5 %. That was before the glass waited 110 ms. Afterwards the box was slower as a whole,
  for the old and the new build alike (down 12 and 11 %), so it is NOT proven that the waiting helps; it only means less work.
  After a jump the film ran again within 1 to 2 s (single, quick and held presses; public test film).
- TESTED there: Home, Shorts, open menu, Search, results, Filters, Arabic (all of these), time bar with single, quick and held keys. Also: paused stays
  paused, Home in the middle of a move, all kinds of buttons, Left from Play goes to Previous. No crash.
- README (2026-12-26): short and in plain words for people who are not technical (the owner's wish): what it is, six pictures, 3 install steps, the
  remote, questions, one line of news. The version history moved to `docs/HISTORY.md` (add new versions there); files for one kind of device, ADB and
  building are in a closed "advanced users" part. The "no ad" wording says only what our tests showed (no ad came up) and that we can't promise it.
  Pictures in `docs/readme/` come from the signed-out copy, so no account or e-mail is on them. Four pictures without a use were removed.
  The owner then took out the questions and the last line (independent project) on GitHub: do not put them back unasked.
- RELEASE (2026-12-26): v33.35 built and signed on the PC with the published key, four files, no Action. Checked: key, version, alignment, same
  permissions as 33.34, no private data, all four files downloaded without a login and equal. The public files themselves were not installed on a device.
- DOWNLOADER CODE (2026-12-26, made by the owner): 4516194 leads to `releases/latest/download/YouTvPlus.apk`, so it always gives the newest release.
  Keep that file name on every release, or the code stops working. It is in the README (`docs/readme/code.svg`, next to `download.svg` and `downloader.svg`, which opens Downloader in the Play Store).
- LOGO (2026-12-26): red tile, a big white play button with the name YouTV in it, a plus badge. The TV frame of the first red version was left out: with
  it the name was too small to read. The letters are drawn as lines, no font. Files: `drawable/younew_icon_front.xml` and `younew_icon_back.xml`
  (adaptive icon, everything inside the centre 66 of 108 units), `mipmap-nodpi/app_icon.png`, `app_icon_alt.png`, `app_banner.png`, `app_logo*.png`,
  `common/.../drawable-hdpi to -xxxhdpi/younew_mark.png` (PNG logo on Home and in the account chooser, in place of the drawing `younew_mark.xml`; the
  same picture for the hidden white look), `docs/readme/header.svg` and `logo.svg`. On Home it is 36 dp high (was 24). `younew_badge.xml`
  still has the old mark; it belongs to a hidden line of the side menu.
  Checked once on the Android 12 box: launcher row and its big picture (that launcher shows the square icon and the name, not the banner), Home, side menu,
  player, start of the real app, no crash. NOT seen: the banner on a launcher that uses it, the account chooser, the alternative icon, older Android.
- NOT tested: the Shorts buttons with their new edge, phones, Android 5 to 11, the row of preview pictures (another choice in Settings), a screen reader, live videos.
- LESSONS: pictures of the player need the other video view (`isTextureViewEnabled`), and in that build the film hangs after a jump: judge jumps only
  in the normal build, by `dumpsys SurfaceFlinger --latency` of the layer named "...(BLAST)#0". `input` can't hold a key: a `monkey -f` script
  with `DispatchKey(...)` and a repeat count can. The YouTube app on the test box is signed in now: don't test in it any more.

### 33.34: the glass keeps a finished picture (step 2 of the test round; 2026-12-25, published)
- **Published 2026-12-25 from the owner's PC, without an Action:** 4 files (all, armeabi-v7a, arm64-v8a, x86) of commit 8979980, signed with the
  published key `f1a8be92`. The downloads were compared with the files on the PC. The public armeabi-v7a file has the same parts as the one tested
  on the TV, apart from the build time. An update from 33.31 to this file was not tried on a device; the other three files were not run at all.
- HOW: `:smarttubetv:assembleStfdroidRelease` without options, sign the files again (the script on the owner's PC takes `-Version`), check key, version
  and private data, `gh release create`, download without a login and compare.
Owner said "Start step 2". Same look was the condition: old and new glass compared point by point, difference under 0.3 of 255.
- CAUSE: the glass recorded `behind.draw()`, which only LINKS to the views of the page. Every step any view moved made the blur
  dirty again, also without an `invalidate()`. And a node with a `RenderEffect` drawn with four different clips is blurred four times.
- `BehindGlass` (new): `hasChanged` puts all that is seen behind the glass into one number (views, places, strength, drawables);
  `paint` paints that part view by view, so nothing outside a card is linked. `GlassPanelView` draws anew only for a change there, in
  every second picture at most, and once more 0.12 s after the page has come to rest (for the faint glow on the edge).
- `Backdrop` has three nodes: the page part, the blur, and the finished picture (a layer of its own) that the four steps of the bent
  edge use. While the menu opens the page part is painted once, in the final width.
- MENU ANIMATION: the transition noted the bounds of every view of the page twice. The page (it stands still, `IS_MENU_FLOATING`)
  and the icons are excluded now in `createHeadersTransition`.
- LESS PAINTING: `CardPicture` hides its grey background under an opaque picture; `lb_row_header.xml` is a
  `NonOverlappingLinearLayout`, so a grey title needs no extra layer (there were 7 of them in each picture).
- MEASURED (Android 12 box, prepared, signed-out copy): inside the opening and closing movement 45-56 of about 108 pictures over their
  deadline -> 3. Moving right 4.6 -> 2.4 %, down 6.9 -> 4.9 %, walking down the menu 8.6 -> 3.9 %.
- OPEN: the first picture after a key press is late nearly every time (TV at rest, low clock), so `gfxinfo` still says 10 % for opening and
  closing. Subscriptions hung once for 0.5 s in six rounds; cause unknown.
- LESSONS: `dumpsys gfxinfo <app> framestats` compares each picture with its own deadline: better than "Janky frames", which mostly
  counts the first picture of each key press. `debug.hwui.overdraw show` shows what is painted several times. `atrace gfx view` names extra
  layers ("alpha caused saveLayer"). A test copy with a lower version code doesn't install over a newer one, without a message.

### 33.33: sections and rows without a hang (step 1 of the test round; 2026-12-25, published with 33.34)
Owner said yes to step 1 of the plan below. One step at a time: the owner tries each version before the next step starts.
- BUILD IN STEPS: `BuildPace` gives each picture 6 ms for new lines; `Grid`/`GridLayoutManager` stop when the time is used up and go
  on in the next picture. Only for grids with `setBuildsInSteps(true)` (Home rows and the video grids, not the player rows).
- READY CARDS: `CardStock` (one per activity) keeps finished `VideoCard`s; a closed page gives its cards back. `LinesAhead` makes
  spare cards, row shells and the next lines while nothing moves. A card belongs to no page: its colours come from `look`.
- LIGHTER CARDS: the watched line and the moving title are made only when needed; `CardPicture` asks for no layout when only its
  picture changes.
- LISTS READ IN THE BACKGROUND: `RxHelper.setOnLoaded` shows each answer to `VideoGroup.readAhead` on the loading thread. The entries
  work out their texts on first use and keep them, so the main thread no longer does it. `Helpers.isInteger` without a pattern.
- `FileHelpers.getFileContents` left every settings file open; closed now. `HeadersSupportFragment` fits its rows before drawing.
- MEASURED (Android 12 box, prepared state, 2 runs): longest picture when a section opens 0.09-0.13 s -> 0.04-0.06 s (once
  0.10 s); late pictures while moving 4-7 %, goal was 3 %. The recordings now show mostly waiting for the drawing thread; the
  glass has a good part in that (step 2).
- OPEN: guest Home. A topic search can take about 7 s and come back empty, then it is asked again; Home shows the skeleton
  meanwhile (33.32 too). Idea: show the last rows again (`HomeRowsCache.loadOnce` does it only for the first Home).
- LESSONS: to find unclosed files put `StrictMode.setVmPolicy(detectLeakedClosableObjects, penaltyLog)` into a test copy for one run.
  `am profile start --sampling` shows where each thread waits (needs `profileable` in the test copy). A 4K picture of the screen
  takes seconds, the player's buttons are gone by then: press first, take the picture afterwards. After an install close
  the "installed" window, or the next install script talks to the wrong window.

### Test round on 33.32 (2026-12-25, nothing changed in the app)
Owner: test everything, one report, then fix step by step; smoothness first. The report `TEST_REPORT_33.32.md` lies in the
main folder of the owner's PC and is NOT for GitHub.
- HOW: a signed-out copy next to the real app (`-PyounewFast` with minify switched off by an init script) for everything that
  plays videos; the owner's app was only looked at. Copy and files are removed again.
- PLAN: 1 (done in 33.33) prepare cards early and build a section row by row (like `PlayerRowsPager.prepareRows`), 2 (done in 33.34) draw the
  glass again only when needed, 3 keep the TV token (`TvPoTokenProvider`, only in memory now) between starts, 4 let Android compile sooner after
  an update, 5 same look on all pages, 6 player menus and settings, 7 test again.
- LESSONS: compare speed only with the same compile state (`dumpsys package dexopt`: `verify` right after an install,
  `speed-profile` later). The "gpu percentile" of `gfxinfo` goes UP when there is less to do (the chip lowers its clock): count
  late pictures instead, three runs each. R8 made the file 14 % smaller but not clearly faster.

### 33.32: glass menus everywhere, account on top of the side menu (2026-12-25, published with 33.34)
Owner sent a picture of the bottom bar of YouTube's phone app and asked for the same glass on the side menu, then on "every
menu, pop-up menu, everything", and for a narrower side menu. (32.97 had another glass look, which was refused; this one was liked.)
- SIDE MENU: `GlassPanelView` (leanback) under the list. Android 12 and newer: the page behind it is recorded in a sixth of its
  size and blurred by the graphics chip (`RenderEffect`), drawn again only when the page is dirty. Older or low-RAM devices:
  the same panel without the blur. The entries are pills of lighter glass; the open section keeps its pill in the closed rail.
- THE MENU FLOATS: `BrowseSupportFragment.IS_MENU_FLOATING`. The page no longer moves when it opens, and the rows slide under the
  rail (`YouNewHomeRowStyle`, `VideoRowsFragment.letRowsReachUnderMenu`). Widths: `OPEN_PILL_DP`, `RAIL_PILL_DP` in
  `HeadersSupportFragment`.
- POP-UPS are windows of their own and cannot look through themselves, and many TV boxes have no blur between windows. So
  `GlassPicture` copies the page once when the menu opens (`PixelCopy`, on Android 7 and older a plain drawing), in an eighth of
  its size, and blurs the copy; `GlassDrawable.applyTo(view or dialog)` paints it. `MotherActivity.getPage()` = the last screen
  that is not a menu. Over a running video the glass shows the moment the menu was opened, it does not move along.
- Used by: `AppDialogFragment` (all option menus, lists, comments, chat), `KeyboardLanguageDialog`, `SimpleEditDialog`,
  `WebProxyDialog`. The see-through buttons on a video ("skip", chapters) are dark glass chips: `transparent_dialog_item_bg`.
  Settings lists use the same pills. New menus: call `GlassDrawable.applyTo`, take the `yn_glass_*` colours.
- THE ACCOUNT stands on top of the side menu, above Search (owner's wish): `MenuProfileView`, put there by
  `HeadersSupportFragment.onCreateTopView`. Picture and name, or a person and "Guest". OK = list of accounts (or the sign-in page),
  holding OK = account settings. Up from the first entry goes there, Down comes back. The account button of the top bar is hidden
  (`NavigateTitleView.setAccountInMenu`), so there is one account picture on the screen.
- THE MENU NEVER COVERS THE SEARCH BOX: `BrowseSupportFragment.onMenuShown` tells the top bar and the Search page to glide aside by
  `younew_menu_room` (`makeRoomForMenu` in `NavigateTitleView` and `SearchPanelFragment`), mirrored in Arabic.
- FIXED: Settings > Accounts said "Select account: None" for somebody who is signed in.
- TESTED on the Android 12 box (signed in, English and Arabic, key by key): side menu open and closed, account entry, account chooser,
  Search page, menu of a video, typing window, list of keyboard languages, Settings. No crash. Start from closed 0.89 s (4 times).
  Late pictures: sideways 2 to 7 %, down 10 %, menu open and close 11 % (slowest picture 46 ms).
- NOT SEEN: the "Guest" entry (nobody was signed out for it), the menus over a running video (comments, chat, quality), mouse and touch
  on the new entry, and every device older than Android 12 (plain panel) or a phone.
- LESSON: a view that is not on the screen yet does not know its direction (`layoutDirection` says left to right): the Search page moved to
  the wrong side in Arabic. Ask a parent that is attached.
- LESSON: a window style with `android:background` paints that colour over EVERY part inside, so the glass of the typing window was
  hidden. Small windows use `YouNewGlassDialog`. A window counts as done only when a picture of it was looked at.
- LESSON: the list of the side menu has a background of its own from its style; it hid the glass completely in the first try.
- LESSON: icons of 301 px shown in 38 px have rough edges (mipmaps did not help): `IconHeaderItemPresenter.smoothIcon` halves them.
- LESSON: test keys and the owner's remote got mixed on the shared TV. Before sending keys watch `getevent` (injected keys do not
  show up there) and stop at the first real press.

### 33.31: new name YouTV Plus, new logo, compared with YouTube's TV app (2026-12-25; the Releases page shows if it is published)
- **Published 2026-12-25 from the owner's PC, without an Action:** 4 files (all, armeabi-v7a, arm64-v8a, x86) signed with the published key
  `f1a8be92`, so 33.19 can update in place. No `modern` files any more; the old modern app takes the normal ones. The downloads were compared
  with the files on the PC. An update from 33.19 was not tried on a device; only armeabi-v7a was tested (Android 12 box, local key).
- **The owner wants no GitHub Actions.** The workflow is switched off; the emulator tests do not run any more, so test on the TV before a release.
Owner: "the old logo is very bad", wants a completely fresh one; name everywhere "YouTV Plus"; README up to date.
- **Logo, chosen by the owner** from pictures: a TV frame with a star at its open corner and a play sign. Black tile, white frame, red play
  sign and star (#FF3B47), "Plus" in #FF4B55. Turned down: the letter y/Y, orange, and everything like the old logo. Don't change it unasked.
- **Files:** `mipmap-nodpi/app_icon.png` (Android 5 to 7), `mipmap-anydpi-v26/app_icon.xml` with `younew_icon_front/back.xml` (Android 8+, the
  launcher gives the shape), `app_banner.png` (640x360, for TV home screens), `app_logo*.png`, `younew_mark.xml` (Home, account chooser),
  `younew_badge.xml` (sidebar), `docs/readme/header.svg` and `logo.svg`. The name in the pictures is drawn with lines, no font is used.
- **Name:** `app_name`, `browse_title`, the texts in all languages, documents, title of releases. NOT changed, or updates would break: the app
  id `com.younew.tv`, the file names `YouTvPlus*.apk`, the repository's address.
- **Publishing:** the published app has the key `f1a8be92`, the test builds for the owner's TV another one (`f18c48fb`). A test build must not
  be published as it is: Android refuses it as an update. Sign the built files again with the published key first, then upload them.
- **The app stays dark.** Owner: "I don't want white color". The white look is finished but hidden (`MainUIData.IS_WHITE_OFFERED = false`,
  colours in `values-mcc999`, `AppLook.wrap`). RULE: a new colour gets its white value too, or lint stops the release build.
- **Fonts:** Settings > Appearance > Font. `AppLook.FONTS`, styles `YnFont.*`; texts made in code use `AppLook.typeface(context, isBold)`.
  Only fonts that Android has, no files. Arabic letters come from the device's Arabic font.
- **Compared with YouTube's TV app, screen by screen** (as a guest; its player, menu and account pages could not be seen):
  - Cards: bold titles, grey until chosen; the channel's name is cut and not the age; the length stands in a small rounded box
    (`VideoCardPresenter`, `ComplexImageView`). No shadow any more: it was a dark box around the chosen card.
  - Row titles: white for the row with the focus, grey for the others (`CustomListRowPresenter`).
  - Microphone left of the search box on Home (`voice_button`, `SearchPresenter.startVoiceInPanel`): opens Search and listens there.
  - Channel page: new top (`ChannelTitlePresenter`: picture, name, subscribers, Subscribe, Search, Sort) in place of the old search bar.
    The facts come from the details of the channel's first video (`ChannelPresenter.loadInfo`).
  - Menu of a video (OK held): "Not interested" and "Block" stand at the end (`MainUIData.getMenuItemsForShow`).
  - Settings: Previews (`GeneralSettingsPresenter.appendPreviews`, also in "Often used"), Pause search history, Link with phone. The icons
    of the pages go by their order: a new page needs its place in `SettingsPanelView.PAGE_ICONS`.
  - Left out on purpose: the larger first row of YouTube's Home, Restricted mode, parent code.
- **Wrong videos on a page (old fault, found by quick presses in the side menu):** the games stood under "History". The next page exists 0.1 s
  before its own loading starts, and a list of the page before that arrived in between was shown there. `BrowsePresenter.onSectionLeft` now
  stops the old loading first, and the local history replaces what is on the page instead of adding to it.
- **Tested on the Android 12 box** (guest, no account): Home, all pages of the side menu, 9 pages of Settings, channel page with its three
  buttons, menu of a video, fonts (Handwriting on Settings, Search and History; the list shows all six), Arabic on Home, Settings and a channel,
  previews without sound (play, stop on moving, video opens from a preview, not in History), rows under the player (lowest text at 1058 of
  1080), jumping, search, start of the app (0.96 to 1.0 s). No crash.
- **Not tested:** previews with sound, linking a real phone, speaking into the microphone (the permission question is the owner's to answer),
  an account, Android 5, a phone or tablet. While a video plays, this box gives no pictures of the screen.

### 33.30: search box, quick presses on Home, easier sign-in, "Often used", rows under the player (2026-12-25, local build, NOT published)
Owner: the search box at the top of Home can't be reached, left and right sometimes do nothing, make Settings perfect with the
often used options at hand, make signing in easy and fast (browser, pop-up), and show the account's own history.
- **Search box:** Up now lands on it. `NavigateTitleView` gave the focus to the round search button, which is hidden, so it went to
  the account button. The last button of the top bar no longer drops into the videos on Right. If the first videos come late and the
  top bar got the focus meanwhile, the first video gets it (`BrowseFragment.startOnFirstVideo`), unless a key was pressed.
- **Lost presses:** `LateFocusMove` (leanback). A list that is sliding, and every list while the sidebar slides, refused to let the
  focus go and the press was gone. The three places that refuse now tell it (`GridLayoutManager.onInterceptFocusSearch`,
  `BrowseSupportFragment.onFocusSearch`, and the row inside a list that is switched off), and the press is done when all stands still
  (at most 0.8 s later). Only single presses: a held key still stops at the edge. RULE: a new place that returns `focused` only
  because something moves must call `LateFocusMove.onLost`.
- **Settings:** new first page "Often used" (`QuickSettingsPresenter`): account, video quality, playback mode, skip sponsor parts, audio
  language, subtitle size, language, clear history, check for updates. The list of 30 presets ("1080p 60fps vp9", "Disabled") is hidden;
  `AppDialogUtil.createVideoQualityCategory` has Automatic, 2160p ... 360p and picks the format the device plays. Plain names for
  many options, English and Arabic. The page icons are in the order of the pages (`PAGE_ICONS`).
- **Sign-in:** OK on the remote did nothing on "Continue" of Google's page, so nobody could sign in there without a mouse.
  `WebPointerLayout`: the arrows move a pointer, OK clicks, the page scrolls at its edges. It never reads the page. RULE: put no script
  into Google's page and never pretend to be another browser. If Google refuses the page inside the app, a message points to the QR code.
- `SignInBrowserActivity`: if the device has a browser that can show a page over other apps (Chrome and others), "Sign in with Chrome"
  comes first; the browser's window is taken away when the sign-in is done. Most TVs have none: then the button isn't there.
- The code is waited for as long as it is valid (30 minutes, was 10); a used-up code is replaced by a new one, and without internet it
  tries again. Before, a long technical text stood in the place of the code.
- No account yet: the account button opens the sign-in at once. One account: it is used without asking. The account screen has the
  app's present name.
- **History:** with an account History is the list of the account itself (`getHistory`), and watched videos are sent to it
  (`TrackingService`), unless Settings > General > History is off. Without an account: only what was watched here.
- **Search box opens the new Search:** it opened the separate old screen (`SearchTagsActivity`). `SearchPresenter.startSearch` from Home
  now shows the Search page of the sidebar (`openPanel`, `BrowsePresenter.openSearch`); Back goes to the keyboard, then to the page the
  search came from (`closeSearch`). The old screen is only left for spoken commands and for search over a video.
- **Rows under the player:** two rows covered the whole screen, and after a video from History the first one was all of History.
  Now `PlayerCardPresenter` makes small cards of a fixed size and `PlayerRowsPager` puts the two rows at the lower edge
  (`player_rows_height`), with the video in sight above (`player_background_suggestions`). History is no longer added as a row
  (`Video.isSectionPlaylistEnabled`), so suggestions come first and play next, like on YouTube. If the size of the cards or of the
  text changes, `player_rows_height` has to change too.
- **Arabic:** the values in Settings were cut off at the left edge (`SettingsPanelView.visibleWidth` only knew a panel pushed out on the
  right), the first video didn't stand under its heading (`ListRowPresenter` kept left and right paddings, not start and end), and the
  sidebar's words touched their icons (the gap belongs to the icon: the label has its own text direction). RULE: `setPaddingRelative`.
- **How smooth the rows are (measured):** the movement starts about 10 ms after the press and shows 19 of 20 possible pictures. Tried in a
  test build and NOT better: all rows as ready pictures (worse), no fading, a ready-made or no dark background, no shadows, no window
  background. The rest is the limit of the test box's graphics chip. When measuring, count only inside the movement: single pictures
  drawn between two presses look like a stop and are none.
- **Tested on the Android 12 box with the remote's keys:** search box, typing, results and Back step by step; quick left/right (12 of 12, also
  Down with Left at once); top bar with its last button; two rows after a video from History; jumps (six quick ones: plays again after
  1.7 to 3.6 s); all 8 Settings pages; Home, sidebar, Search and Settings in Arabic; the sign-in screen, Google's page with pointer and
  keyboard, and the browser window with a small stand-in browser. No crash.
- **NOT tested:** a real sign-in (only the owner can do that), and so the account's own history on the TV; real Chrome; the 32-bit box with
  Android 5. The texts "allow updates" and the account chooser with the new name mark were built but not seen.

### 33.29: connections on old Android renewed, new README (2026-12-25, local build, NOT published)
Owner: put the certificates in order for Android 7.0 and older, and make a completely new README without critical information.
- Android 5.0 to 7.0 lack root certificates that servers use today. `OldAndroidTrust` asks the device's own list first, then the 22
  roots inside the app
  (`sharedutils/src/main/resources/younew/root-certificates.pem`, from Mozilla's list). Neither knows the server: refused.
  Android 7.1 and newer are unchanged. If the list can't be read, the device's own check stays. RULE: never weaken this check.
- The update check and download (`AppUpdater.open`) use both lists too: GitHub's download server has a root (ISRG Root X1) that
  Android 7.0 and older do not know.
- `NetworkHelpers.getDohURLConnection` (not used today) compares the certificate with the server asked for.
- The roots end between 2029 and 2046. If a service moves to another root, add it to the file, in both copies of SharedModules.
- An old box with a wrong date can't connect until its date is right. That is normal for every checked connection.
- Tested with Java 17 as a device whose own list knows no server: 11 real servers (YouTube, pictures, sign-in, GitHub with its download
  servers, sponsor parts) answered; unknown issuer, self-signed, expired and wrong name were refused.
- Tested on the Android 12 box with a test build that was forced onto the old-Android path: videos played and jumped (OkHttp), the same
  servers answered, the same four fakes were refused, through OkHttp and through the updater's plain connection.
- NOT tested: a real Android 5.0 to 7.0 device. The emulator tests of the release run on 5.0 and 5.1: look at them first.
- EMULATOR TEST: since 33.27 the debug app is called `com.younew.tv.preview`, but `smoke-test.sh` still looked for `com.younew.tv`: all four
  jobs failed without ever opening the app. The name is corrected, the test has NOT been run since.
- ACTIONS START ONLY BY HAND. RULE from the owner: a push, merge or pull request must not start a run. Never put `push` or `pull_request`
  back into `build-apk.yml`. Releases are still made with **Run workflow** and a `release_tag`; have this file in `main` first.
- README: new page, new pictures (`docs/readme/`), licence named as in LICENSE (MIT, it said GPL). Maintainer steps, names of secrets
  and key folders were taken out; they stay in TECHNICAL.md. Keep it that way: the README is for users.

### 33.28: videos start and jump without long stops (2026-12-25, local build, NOT published)
Owner: videos lag although the internet is fast; problems when jumping forward and back and at the beginning. Only the core was
changed, no screen, no icon. RULE from the owner: never write in code or comments which other project something comes from.
- RARE SLOW START (25 s, about 1 opening in 18): YouTube hands out two versions of the TV player script side by side (about 1 visit in
  30 gets the other one) and new ones every few days. Preparing one takes 12 to 17 s on a TV box, and only one was kept. Now
  `TclPlayerStore` keeps the last 3, and for an unknown one a ready player stands in at once while the new one is prepared 20 s
  later in the background (`AppServiceCoreCached.getStandIn`). The solver (`tcl.solver.js`) walks the script once instead of twice:
  12 s instead of 17, with exactly the same resulting text (compared on the TV with the real script).
  LESSON: a new version can only be seen in the log by the download of `s/player/<id>/`. I first blamed the hidden page (below).
- 20 S STOP AFTER QUICK JUMPS: an unanswered new connection was waited for with the 20 s connect timeout, and a jump could not end that
  wait. Now 2 s (5 s with Cronet), the request is cut off at once (`OkHttpDataSource.executeInterruptibly`), and of a row of quick
  jumps only the last is sent (`DefaultSabrChunkSource`). The next video's details wait 4 s after a jump (`VideoLoaderController`).
- HIDDEN PAGE for the proof code: waits per step (3, 6, 12 s in three tries) instead of 20 s once and then no code at all; the page is
  closed when given up (it was kept, about 50 MB). Seen for real once in 24 openings: the second page took over, 8 s in total.
- NETWORK ENGINE: a switch after an error lasts until the next start of the app, it was saved for ever. "Fixing incorrect DNS
  resolution" (restarts the app and changes engine and DNS for good) now only comes when the video failed to start twice.
- 4K only if the screen has more than 1080 lines. A video source is remembered only after 90 s of real playing.
- SHORTS LIST: the details of ten Shorts were asked for one after another. Now six at a time: 5 to 7 s instead of 6 to 10.
- Landing after a jump takes up to 2 s with 1080p60: the decoder works from the last full picture to the exact second. Not a fault.
- FIXED: SETTINGS WERE LOST when the box was switched off, or the app ended, within 10 s after the change (the saving waited that long).
  Now 1 s (`Utils.SETTINGS_SAVE_DELAY_MS`), and everything is saved when the last screen of the app goes away (`MotherActivity.onStop`).
  A settings file is written beside the old one and then takes its place (`FileHelpers.stringToFile`): a power cut can't empty it.
  LESSON: a test script that changes a setting must read it back after a restart.
- Tested on the Android 12 box: 48 openings by link after ending the app: 6.6 to 9.6 s, none slow, no crash (40 of them with the build
  before the settings fix); openings in the running app 1.5 to 2.2 s; 13 kinds of jumps on several videos: mostly 0.3 to 2 s, two of
  2.7 and 3.1 s, no stop; 85 s and, with a stand-in player, more than 100 s without a stop; 1080p60 and live without dropped frames;
  next video, repeat, Shorts, Music, search with Arabic keys, all sidebar sections and Settings pages, simulated mouse.
- KNOWN: the first video right after an install needs about 12 s more, once: the player script is prepared then.
- NOT tested: phones, older Android, other TV boxes, a signed-in account, the app in Arabic, a real mouse, slow internet.

### 33.27: quick presses down in the player (2026-12-25, local build, NOT published)
Owner asked to remove the pause that was left when Down is pressed quickly.
- `PlayerRowsPager.prepareRows`: a stock of 6 empty cards is made one at a time (shared pool of all rows), then ONE row per step
  (about 50 ms, before up to 290 ms for two rows in one go), three rows ahead. The reserve is 0 only during the move itself and is
  set back in `onScrolled`, without a new layout (`setExtraLayoutSpaceQuietly`), or waiting rows are thrown away.
- FIXED: at the last row the upper row stood 102 px too high and was cut off (`findRest`: the rows are drawn that much lower).
- FIXED: after Home and back the rows stood too low, because Leanback sets its own places again in `onStart` (`keepPlaces`).
- Tested on the Android 12 box: quick Down and Up in three videos, last row, Home and back. The first video right after an
  install is still slower. NOT tested: phones, Android 5, Arabic.

### 33.26: smooth player rows, skipping is a choice, endless rows, mouse (2026-12-25, local build, NOT published)
Owner: going down to the suggestions was slow; the automatic skipping must be optional; everything like the YouTube app, rows
without end, skeleton instead of a spinner, usable with a mouse.
- PLAYER ROWS: `PlayerRowsPager` lets the rows glide (260 ms, real time even if the TV shortens animations) and builds the next
  rows ahead, while nothing moves (`prepareRows`, `extraLayoutSpace`). The reserve MUST be dropped at the press
  (`dropExtraLayoutSpace`, our Leanback copy), or the press itself builds two more rows. The first Down blocked the app for up to
  0.7 s before; worst frame of a press now mostly 46 to 65 ms. Building ahead still takes 0.2 to 0.3 s after a slide.
- SKIPPING (SponsorBlock) was on by default. Now OFF; button in the player and a switch in Settings > Player. The button only
  switches (it used to jump when pressed inside a part). Long press: the list of categories.
  NOTE: a build with the texture view forced on ignores parts under 10 s; test skipping with a longer part.
- ENDLESS ROWS: `EndlessRows`. Own next page first, then related videos; Music, Gaming, News and Sports use a search with the topic
  word (related videos drifted away from music), Live a live search. Not for playlists, history, channels, kids.
- LOADING: no spinner over videos; skeleton for empty sections, channel page and uploads (`hasVideoRows`: the search bar is a row).
- SECTIONS: Music and Gaming are on, added once to old layouts (`SidebarService.SECTIONS_VERSION`). History shows names and
  pictures for videos that were opened by link, and no longer opens a sign-in window when passing by.
- MOUSE: `MouseHelper`, hooked in `MotherActivity`: light under the pointer, arrows on rows (by whole cards), wheel line by line
  (in the player the wheel is the volume), right button = card menu or Back. Leanback lists return to the chosen card when moved
  by pixels, so always move them by position.
- Tested on the Android 12 box: the above, search with results, Shorts, skipping on and off, a simulated mouse. NOT tested: a real
  mouse, phones, Android 5, Arabic, a signed-in account, the long press on the skip button.

### 33.25: faster start of videos, repeat / next button (2026-12-24, local build, NOT published)
Owner asked for faster playing and opening, and a player button to repeat the same video or go on to the next.
- WHERE THE TIME WENT (press to first picture, opened by link: 2.8 to 5 s; now 1.5 to 2.4 s):
  - Link decoding took 1.2 s per video, because an engine was started and the solver loaded each time.
    `TclChallengeProvider.solveWarm` keeps one engine with the ready function (0.08 s). Any failure falls back to the old way.
    The player script is also no longer downloaded when its prepared form is cached.
  - The first SABR request (formats) downloaded the whole first segment, threw it away and asked for it again: 0.5 s in HD,
    2 s in 4K. `InitializationChunk.setStopWhenReady` stops once the formats are known. Then the adapters' `seek` MUST
    dispose the input, or leftovers are read as the new answer and the video never starts (seen in a test build).
  - The list of subtitle translation languages (0.8 s, first video after a start) is kept for a week in the "younew_client"
    preferences by `VideoInfoService`, per app language.
- AHEAD OF TIME: details of a card are fetched after 0.4 s of rest (also suggestions), those of the next video 5 s after a
  start; `FormatInfoWrapper` keeps the last 5 videos (max 1 h). Token and player are prepared 1 s / 2.5 s after opening.
  Playing starts with 1 s of buffer, 2.5 s after a stall.
- OPENING: a baseline profile (`smarttubetv/src/main/baseline-prof.txt`). Android compiles with it later by itself; forced on
  the box it gave 0.75 s once and 0.83 s another time (0.84 s without), so NO proven gain. Opening is still to be improved.
- BUTTON: `PLAYER_BUTTON_REPEAT_MODE` beside Speed. OK goes next video -> repeat this video (coloured) -> stop; a long press
  opens the list. The choice is kept.
- FIXED: Home could show an error page (UnsupportedOperationException) when fresh rows repeated saved videos:
  `BrowsePresenter.joinSavedRow` removed from the read-only `getVideos()`. In 33.23 and 33.24 too.
- Tested on the Android 12 box: HD and 4K, jumping forward, a live video, the three choices with a 19 s video. NOT tested: phones, Android 5,
  Arabic, a signed-in account, the long press.

### 33.24: two fixed rows in the player, music player (2026-12-24, local build, NOT published)
Owner: "the player should not pull me up, only two rows, and the two rows change"; and the music player of YouTube.
- TWO ROWS: `PlayerRowsPager` (made in `PlaybackFragment`). The list still scrolls inside, but jumps
  (`BaseGridView.setInstantScroll`, our Leanback copy) and hides every row except two with `clipBounds`, with a short
  fade. Do not hide rows with alpha: the controls' own fade writes the alpha of the row views.
- MUSIC PLAYER: Display button (eye) > "Music player" or "Video". `MusicArtworkView` shows cover, name and artist;
  `TrackSelectorManager.setVideoOff` switches the video track off, so nothing is downloaded or decoded for it, and the
  chosen quality is kept. The choice stays while the player is open; videos opened from the Music section start with
  the last choice (preferences file `younew_music`). Shorts ignore it.
- YouTube's TV player could not be photographed (its video screen comes out black), so its row movement was not
  compared. YouTube also offers Lyrics there: not built.
- Tested on the Android 12 box: rows down and up to the controls, music player on, next song, back to video, sound
  without a video decoder, no crashes. Not tested: phones, Android 5, Arabic layout, the remembered choice from the
  Music section, live videos in the music player.
### 33.23: player like YouTube TV, skeleton loading, faster start (2026-12-24, local build, NOT published)
Owner asked for a skeleton loading screen, the player "exactly the same" as YouTube's TV player, and more speed.
- PLAYER: title and "channel • views • age" top left; time + chapter, thin white bar, then ONE button row under the bar:
  channel picture, Description, Subscribe | Previous, Play, Next | pill (Like, Dislike, Comments, Save) + pill (Subtitles,
  Speed, gear). `PlayerButtonsLayout` places the three groups, `PlayerButtonView` gives each button its shape, `ControlBar`
  draws the pills. The middle group is a third adapter: `PlaybackTransportRowPresenter.setCenterActionsAdapter`.
  Measured from published pictures of YouTube's player (its screenshots are blank while a video plays). The Speed button is
  ours, YouTube keeps it in the gear. The colour of YouTube's bar while it is chosen is not known: white was used.
- KEYS with hidden controls: Left/Right jump at once, Up/Down only show the controls (focus on Play), OK as set in Settings.
- HIDDEN, not deleted: the big middle buttons (`PlayerOverlayView.MIDDLE_SHOWN`), Search in the player row, back arrow on TVs.
- SKELETON: `SkeletonView` (rows, grid, Shorts), chosen in `BrowseFragment.chooseLoadingPicture`; only for an empty section.
  Everywhere else the loading picture is now YouTube's ring of dots (`YouNewLoadingView`).
- SPEED: `HomeRowsCache` keeps the first 4 Home rows (per account, 24 hours, cache folder). Home opens with them; fresh
  videos join the row with the same name or come as new rows below. Do NOT replace the rows: the page then jumped under
  the remote after 1.5 s. On the test box videos show about 2 s after opening (before: 5 to 6 s).
- FIXED: the first press on Play could be lost, because the glue learns the playing state up to 2 s late
  (`VideoPlayerGlue.onActionClicked` now asks the player itself). In the second a video starts the app hides the controls,
  so OK pressed right then only shows them.
- LESSON: for screenshots of the player, a TEST build can force `isTextureViewEnabled` to true. In that mode jumping
  stalled for many seconds on the test box; without it jumping is immediate. Never ship it.
- Tested on the Android 12 box: start, all skeletons but the grid one, every player button's focus, Description, gear, pause,
  jumping. NOT tested: phones, Android 5, app set to Arabic, a signed-in account, long titles in other languages.

### 33.22: Search like YouTube TV (2026-12-24, local build, NOT published)
Owner asked to fix Search and to copy how YouTube TV's Search and its keyboard languages work.
- ONE PAGE: a search from the Search section shows its results in the same place (`SearchPanelFragment` holds
  `SearchPanelView` = keyboard and `SearchResultsView` + `SearchResultsFragment` = results). Back, or OK on the field, goes
  back to the keyboard with the text kept. `SearchPresenter.searchInPanel` / `closePanelSearch` drive it; the filters are the
  old search dialog. The separate `SearchTagsActivity` still serves the player's search button and other apps.
- PAGE: mic beside the field, suggestions with an icon, "Watch again" (videos watched on this device) while nothing is typed.
- LANGUAGES: the globe opens `KeyboardLanguageDialog` (Recent, All). `KeyboardLanguage` holds the letters. The choice is kept in
  `SearchData` (fields 12, 13) and also used for suggestions (`SearchLanguage`, only when something is typed) and voice.
  Arabic and the symbols follow YouTube's layout (so the hamza forms on alef, waw and ya have no key). The other layouts are
  the plain alphabet plus accents, NOT compared with YouTube. Chinese, Japanese, Korean, Thai, Vietnamese are missing: they
  need composed letters.
- VOICE: `VoiceListener` listens inside the page; other recognizers chosen in Settings still open the old search screen.
  A refused microphone now says so, instead of "not supported".
- Tested on the Android 12 box: suggestions, results, playing and Back, filters, all special keys in English and Arabic,
  language list by remote, French layout. The mic page showed "Listening", but NO spoken search was tested.
  Not tested: phones, Android 5, an app set to Arabic, "Nothing found", the other layouts.
### 33.21: YouTube TV look and a function check on a real TV box (2026-12-24, local build, NOT published)
Owner asked for the look and behaviour of the YouTube TV app: compact top bar, sidebar and Settings with animation (this
replaces the older "no animations" wish), same icons, every function pressed through, clear options and updates.
Seen on an Android 12 box (32-bit, 1080p) with remote keys:
- LIVE: live videos never started (only an unsupported stream type was offered). `VideoInfoService.addLiveStreamUrlIfNeeded`
  asks other clients for an HLS address. Plays now.
- SELECTED VIDEO: the white ring never showed. It is drawn in the overlay of `main_image_wrapper`
  (`VideoCardPresenter.showFocusRing`). `layout_preview_card` belongs to another card class.
- SETTINGS KEYS: Right always landed on "Accounts", so options could not be reached by remote:
  `SettingsPanelView.focusSearch`. Pressing an option or a section switch jumped to "Accounts": the page holds the focus
  while it is drawn again (`renderPage`), and `openAt` ignores focus-only page changes for 1.5 s. Back folds an open
  list, then goes to the pages, then to the sidebar.
- CLEAR: "Clear history" and "Clear search history" are in Settings > General; press twice within 6 s. Only the first
  press was tested, nothing was really cleared. The device's search history is cleared before the account request.
- UPDATES: the GitHub API allows 60 requests an hour per connection; `AppUpdater.fetchReleaseFromPage` reads the
  "latest" page when it refuses. The file names in `ASSET_NAMES` must match the release files. A real update (download
  and install) was not tested, there was no newer release.
- SEARCH RESULTS: side margin; the rows use the search bar's place while you look at videos.
- Not tested: anything with a signed-in account, voice search, Arabic layout, phones, the Android 5 box.

### 33.36: More apps in Settings (2026-12-26, published)
Owner: every app should offer the owner's other apps for download, and an optional uninstall. Same list in the launcher, AirPlay TV, File
Manager Plus and Music Player (each project has its own `MoreApps.kt`).
- PAGE: Settings > More apps, before About. `MoreApps` (common/misc) = list, states, download, check, install, uninstall. A row downloads the
  app; an installed app unfolds Update (only when there is one), Open and Uninstall under its row (`SettingsPanelView.addAppRow`, `appChoices`).
- A file is installed only when its package name and certificate match the list. Android's own question always comes first. Release file
  names and certificates of the other apps are written in the list: change them there when they change.
- An update is offered only when the installed copy has the public certificate (test copies with another key could not be updated).
- FOUND BY THE TEST: coming back from Android's window, Settings jumped to "Often used": the Home screen asks the panel for the focus on every
  start, and the panel already had it. `SettingsPanelView.onRequestFocusInDescendants` now keeps it.
- FOUND BY THE TEST: a crash while the app closes from Settings (the sidebar's list is null then): `BrowseSupportFragment`. Not new in 33.36.
- Tested on the Android 12 box with remote keys: the page, unfold and fold, Open, Uninstall up to Android's question (then cancelled), Update up to
  Android's permission page (the owner has not allowed this app to install apps there), closing from Settings. Same list code idea in File Manager
  Plus: real download, install and uninstall passed there.
- Not tested: a download from inside YouTV Plus, Arabic layout, phones, Android 5.

### 33.37: no internet, up next, autoplay switch, cursor in the search words, larger suggestions (2026-12-26, published)
Owner: a normal message without internet and a way to the Wi-Fi settings; a suggestion in the last 5 seconds like YouTube; autoplay can be turned
off; letters in the middle of the search words can be chosen and deleted, also by dragging; the suggestions in the player as large as YouTube's.
- NO INTERNET: see `InternetStatus`, `NoInternetError`, `NoInternetDialog` in TECHNICAL. Technical error texts go to the log only. The app no longer changes its
  own network settings or restarts because of a missing connection.
- UP NEXT: not for live videos, Shorts, very short videos, or when nothing starts by itself. Back or Cancel: the video ends, the suggestions come up.
- AUTOPLAY: off = the video stays open on its last picture and shows the suggestions (before: the player closed). A queue still goes on.
- SEARCH WORDS: `SearchField`. A plain EditText was not used: it opens the system keyboard and has no remote-control marking.
- LARGER SUGGESTIONS: this replaces the two complete small rows of 33.24/33.30. One complete row and the top of the next one; every row, the last one too,
  stands in the same place. `lb_playback_controls_padding_bottom` is larger, so more of the first row shows under the buttons.
- FOUND BY THE TEST: (1) after Try again the selection went to the search box, because a section is emptied first and the page was made anew; the page
  stays now. (2) Back online, the page stayed for up to 30 s, the card in the player until a key was pressed: Android still called the network good, so
  nothing was watching. `InternetStatus.Watch` now asks YouTube itself. (3) When the videos came back, the selection went to the search box or the side
  menu: `BrowseFragment.replaceMainFragment` asked "has the page the focus?" after it had put the new page in its field, so the answer was always no.
  It asks before that now (this helps every error page), and `startOnFirstVideo` looks for one second, until the videos are drawn.
- LESSONS: the internet can be taken away without cutting ADB (a private DNS name that does not exist), but the TV remembers addresses for about five
  minutes, so wait that long, or the app is still online. `uiautomator dump` gives nothing while a video plays, also one in the background; views can be
  watched with `dumpsys activity`. YouTube's own app gives blank pictures too; a published picture was measured.
- TESTED on the Android 12 box with the remote: the page without internet from the start of the app (selection on the first button, Try again keeps it,
  the Wi-Fi page opens, about 10 s after the internet is back the first video is chosen); a video opened without internet (card, goes on by itself);
  up next (countdown, Play now, Cancel); autoplay off and on; the cursor (delete, insert, mark, drag); all rows under the player, also the last one.
- RELEASE (2026-12-26): v33.37 built and signed on the PC with the published key, four files, no Action. The public files themselves were not installed
  on a device; the box has the same build with the local key.
- NOT TESTED: Wi-Fi switched off completely, the card in Search and on channel pages, the app in Arabic, a real mouse, phones, Android 5 and 8.
