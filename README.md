<p align="center">
  <img src="docs/readme/header.svg" alt="YouTV Plus: YouTube videos on your TV, made for the remote" width="100%">
</p>

<p align="center">
  <a href="https://github.com/mbnetworku/YouNew/releases/latest/download/YouTvPlus.apk"><b>Download the app</b></a>
  &nbsp;&nbsp;|&nbsp;&nbsp;
  <a href="#install">Install</a>
  &nbsp;&nbsp;|&nbsp;&nbsp;
  <a href="#remote-control">Remote control</a>
  &nbsp;&nbsp;|&nbsp;&nbsp;
  <a href="#questions">Questions</a>
</p>

YouTV Plus plays YouTube videos on Android TV boxes, smart TVs, tablets and phones. It opens without an account, every
screen can be used with the arrow keys of a remote, and it keeps itself up to date.

![Settings with the most used options on the first page](docs/readme/settings.jpg)

## What you get

**A player for the sofa.** One row of buttons, and two rows of next videos below them while the video stays in sight. Let the next video start by
itself, repeat the same one, or stop at the end. Sponsor parts can be skipped; this is off until you turn it on.

**Every kind of video in the sidebar.** Home, Shorts, News, Live, Subscriptions, Music, Gaming, History and Playlists. The rows
keep loading as you go to the right.

**Search in your language.** The keyboard, the voice search and the suggestions change language together.

| Search with suggestions | Choose the search language |
| --- | --- |
| ![Search page with keyboard and suggestions](docs/readme/search.jpg) | ![List of search languages](docs/readme/search-languages.jpg) |

**No account needed.** History and subscriptions are kept on your device. If you want your own YouTube history, feed and
playlists, scan a QR code with your phone (nothing to type), or type your account on Google's own page on the TV.

**Settings on one screen.** The options you need most are together on the first page. Pages are on the left, options on the
right, and choices open in place.

| Subscriptions without an account | Appearance |
| --- | --- |
| ![Empty subscriptions page with a button to find videos](docs/readme/subscriptions.jpg) | ![Appearance page of the settings](docs/readme/settings-appearance.jpg) |

## What's new

**33.34**

- The glass menu opens, closes and moves more smoothly, and so do the rows next to it. It looks the same as before.

**33.33**

- Smoother: a section opens row by row, and the rows no longer stop for a moment when you move up and down.
- The red line of a video you have started follows the round corners of the picture.

**33.32**

- A new look for all menus: dark glass, with the page shining softly through it.
- Your picture and name are at the top of the side menu, above Search. Not signed in: it shows *Guest*. Press **OK** there to
  sign in or to change the account.
- The side menu is narrower and opens over the page, and it never covers the search box.
- Menus of videos are slimmer, so more of their entries fit on the screen.

The moving glass of the side menu needs Android 12 or newer. On older versions it is a plain dark panel.

**33.31**

- New name and new logo: YouTV Plus.
- Channel pages have a new top: picture, name, subscribers, and buttons to subscribe, search and sort.
- Clearer cards: bold titles, the length of a video in a small rounded box, and the row you are in stands out.
- A microphone next to the search box on Home.
- Previews: a video can play in its picture while you stay on it, without or with sound. Off until you turn it on.
- Choose the font of the app in **Settings > Appearance**.
- **Settings** can link your phone with a TV code and pause the search history.
- The menu of a video begins with the useful things; *Block* and *Not interested* are at the end.

**33.30**

- The search box on Home opens the new Search page.
- **Down** in the player shows two small rows, with the video in sight above them.
- Quick presses to the left and right are no longer lost.
- Settings open with the options you need most.
- Signing in is easier: scan a QR code, or use Google's page with the remote.
- Arabic pages are lined up properly.

**33.29**

- Videos start more evenly: the rare start that took 25 seconds is gone.
- Quick presses forward and back no longer stop the video for a long time.
- The Shorts page fills faster, and a changed setting is always kept.
- 4K is chosen only when the screen can show it, so 1080p screens load less.
- Connections on Android 5.0 to 7.0 were renewed.

Measured on one Android 12 TV box with fast internet: a video starts in about 2 seconds when the app is already open, and
most jumps take 0.3 to 2 seconds. The very first video after an install takes longer, once.

This list describes the source code. The published download can be a little older; its number is on the
[Releases page](https://github.com/mbnetworku/YouNew/releases).

## Download

| File | Choose it for |
| --- | --- |
| [`YouTvPlus.apk`](https://github.com/mbnetworku/YouNew/releases/latest/download/YouTvPlus.apk) | Any TV box, TV, tablet or phone. Take this one if you are not sure. |
| [`YouTvPlus-armeabi-v7a.apk`](https://github.com/mbnetworku/YouNew/releases/latest/download/YouTvPlus-armeabi-v7a.apk) | Most TV boxes and TVs (32-bit). Smaller file. |
| [`YouTvPlus-arm64-v8a.apk`](https://github.com/mbnetworku/YouNew/releases/latest/download/YouTvPlus-arm64-v8a.apk) | Newer 64-bit boxes, tablets and phones. Smaller file. |
| [`YouTvPlus-x86.apk`](https://github.com/mbnetworku/YouNew/releases/latest/download/YouTvPlus-x86.apk) | Emulators and x86 devices. |

The app was called YouNew TV for a while. It is the same app, and your settings stay when you update.

## Install

1. Download the file on the TV box, or copy it with a USB stick.
2. Open it in a file manager. If Android asks, allow that file manager to install apps.
3. Choose **Install**, then **Open**.

Later versions are offered inside the app. You can also look yourself: **Settings > About > Check for updates now**.

<details>
<summary>Install from a computer with ADB</summary>

Turn on network debugging on the TV, with the TV and the computer in the same network:

```bash
adb connect <address of the TV>
```

```bash
adb install -r YouTvPlus.apk
```

</details>

## Remote control

| Key | While a video plays |
| --- | --- |
| **Left / Right** | Jump back or forward. Press several times, or hold, to go further. |
| **OK** | Show the buttons |
| **Down** | Go to the next videos |
| **Play/Pause, Rewind, Fast forward** | Work too, if your remote has them |
| **Back** | Leave the video |

In Shorts, **Down** opens the next one and **Up** the one before. A mouse works everywhere: click to open, use the wheel to scroll.

## Questions

**Do I need a Google account?**  
No. Sign in only if you want your own feed and playlists.

**Why does Google Play Protect show a message?**  
The app is not in the Play Store, so Play Protect may ask before it installs. Install it only if you trust this page.

**Android says the app was not installed. What now?**  
An older copy on your device may be signed differently. Uninstall that copy once and install again. Uninstalling removes the
history and settings kept in the app.

**Nothing loads on my older TV box. What can I do?**  
Check the date and time of the box first. With a wrong date it can't connect.

**Can I use it on a phone?**  
Yes. The screens are made for a TV, so hold the phone sideways.

**Something does not work. Where do I report it?**  
Open an [issue](https://github.com/mbnetworku/YouNew/issues) with your device, your Android version and the app version from
**Settings > About**. Leave your account name and other personal details out of the text and the pictures.

## For developers

You need JDK 17 and the Android SDK (platform 34).

```bash
git clone https://github.com/mbnetworku/YouNew.git
```

```bash
./gradlew assembleStfdroidRelease
```

The finished files are in `smarttubetv/build/outputs/apk/stfdroid/release/`. The parts of the app, the tests and known traps are
described in [docs/TECHNICAL.md](docs/TECHNICAL.md).

## Licence and credits

MIT, see [LICENSE](LICENSE). Included libraries and some single files have their own licences, named in their folders or at the
top of the file. YouTV Plus is based on [SmartTube](https://github.com/yuliskov/SmartTube) by Yurii Liskov and contributors.

YouTV Plus is an independent project. It is not made, checked or supported by Google or YouTube.
