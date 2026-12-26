<p align="center">
  <img src="docs/readme/header.svg" alt="YouTV Plus: YouTube on your TV, made simple" width="100%">
</p>

<p align="center">
  <a href="https://github.com/mbnetworku/YouNew/releases/latest/download/YouTvPlus.apk"><img src="docs/readme/download.svg" alt="Download YouTV Plus" width="270"></a>
  <a href="https://play.google.com/store/apps/details?id=com.esaba.downloader"><img src="docs/readme/downloader.svg" alt="Get the Downloader app from the Play Store" width="270"></a>
  <a href="#install-on-your-tv"><img src="docs/readme/code.svg" alt="Downloader code: 4516194" width="270"></a>
</p>

<p align="center">For Android TV boxes, Android TVs, tablets and phones.<br>
On the TV, open the <b>Downloader</b> app and type <b>4516194</b>.</p>

YouTV Plus lets you watch YouTube on your TV. It looks good, it is easy to use with the remote, and you don't need an account.

## Why you will like it

- **No ad breaks.** In our tests, no ad came up in the videos.
- **Easy.** Everything works with the arrow keys and OK. A mouse works too.
- **Beautiful.** Dark screens with menus and buttons that look like glass.
- **Your language.** Type or speak to search, in English, Arabic and more.
- **More than YouTube.** Skip the sponsor parts of a video, set a sleep timer, play only the sound, or repeat a video.

<table>
  <tr>
    <td width="50%"><img src="docs/readme/home.jpg" alt="Home page with videos and the search box"><br><b>Home</b></td>
    <td width="50%"><img src="docs/readme/menu.jpg" alt="Side menu that looks like glass"><br><b>Menu</b></td>
  </tr>
  <tr>
    <td><img src="docs/readme/results.jpg" alt="Videos found for the word nature"><br><b>Search</b></td>
    <td><img src="docs/readme/player.jpg" alt="A video with the player buttons below it"><br><b>Player</b></td>
  </tr>
  <tr>
    <td><img src="docs/readme/channel.jpg" alt="Page of a channel with its videos"><br><b>Channel</b></td>
    <td><img src="docs/readme/settings.jpg" alt="Settings with the most used options first"><br><b>Settings</b></td>
  </tr>
</table>

## Install on your TV

**The easy way: with the code**

1. On your TV, get the free app [Downloader by AFTVnews](https://play.google.com/store/apps/details?id=com.esaba.downloader) from the Play Store and open it.
2. Type **4516194** and press **Go**. The TV now downloads YouTV Plus.
3. Press **Install**, then **Open**. If Android asks, allow Downloader to install apps.

The code always gives you the newest version from this page.

**Other ways**

- **Phone or tablet:** press [Download](https://github.com/mbnetworku/YouNew/releases/latest/download/YouTvPlus.apk) on this page, open the file and press **Install**.
- **USB stick:** [download](https://github.com/mbnetworku/YouNew/releases/latest/download/YouTvPlus.apk) the file on a computer, copy it to the stick and open it on the TV.

**Updates:** the app tells you when a new version is ready. You can also look yourself: **Settings > About > Check for updates now**.

## Use the remote

| Press | What happens in a video |
| --- | --- |
| **OK** | Shows the buttons |
| **Left / Right** | Goes 5 seconds back or forward. Hold the key to go further. |
| **Down** | Goes to the buttons, then to the next videos |
| **Back** | Goes back, or closes the video |

## Need help?

[Write to us here](https://github.com/mbnetworku/YouNew/issues). Tell us your device and the app version (**Settings > About**).
Please leave out your name, e-mail and other private things.

## What's new

**Version 33.37**

- **No internet?** The app tells you in plain words and opens the Wi-Fi settings for you. When you are online again, it goes on by itself.
- **Up next:** in the last 5 seconds of a video you see the next one. Press **Play now** or **Cancel**.
- **Autoplay on or off:** in **Settings > Often used**.
- **Fix your search words:** go up from the keyboard to the words, move the red cursor, and delete or add letters anywhere.
- **Bigger suggestions** under the video, easier to see from the sofa.

New in 33.36: get our other free apps in **Settings > More apps**.

See [all changes](docs/HISTORY.md) and [all downloads](https://github.com/mbnetworku/YouNew/releases).

<details>
<summary><b>For advanced users and developers</b></summary>

<br>

**Smaller files for one kind of device**

| File | For |
| --- | --- |
| [`YouTvPlus-armeabi-v7a.apk`](https://github.com/mbnetworku/YouNew/releases/latest/download/YouTvPlus-armeabi-v7a.apk) | Most TV boxes and TVs (32-bit) |
| [`YouTvPlus-arm64-v8a.apk`](https://github.com/mbnetworku/YouNew/releases/latest/download/YouTvPlus-arm64-v8a.apk) | Newer 64-bit boxes, tablets and phones |
| [`YouTvPlus-x86.apk`](https://github.com/mbnetworku/YouNew/releases/latest/download/YouTvPlus-x86.apk) | Emulators and x86 devices |

**Install from a computer.** Turn on network debugging on the TV, then:

```bash
adb connect <address of the TV>
adb install -r YouTvPlus.apk
```

**Build it yourself.** You need JDK 17 and the Android SDK (platform 34):

```bash
git clone https://github.com/mbnetworku/YouNew.git
cd YouNew
./gradlew assembleStfdroidRelease
```

How the app is built is described in [docs/TECHNICAL.md](docs/TECHNICAL.md). Skipping sponsor parts uses the community
[SponsorBlock](https://sponsor.ajay.app) database; it is off until you turn it on.

</details>

## Licence

MIT, see [LICENSE](LICENSE). Included libraries and some single files have their own licences, named in their folders or at the
top of the file.
