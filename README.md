<p align="center">
  <img src="docs/readme/header.svg" alt="YouTV Plus: YouTube on your TV, made simple" width="100%">
</p>

<h3 align="center"><a href="https://github.com/mbnetworku/YouNew/releases/latest/download/YouTvPlus.apk">⬇ Download YouTV Plus</a></h3>

<p align="center">Free. For Android TV boxes, Android TVs, tablets and phones.</p>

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

## Install in 3 steps

1. **Get the file.** Open this page on your TV and press [Download](https://github.com/mbnetworku/YouNew/releases/latest/download/YouTvPlus.apk). Or download it on a computer and copy it
   to the TV with a USB stick.
2. **Open the file** on the TV. If Android asks, allow it to install apps.
3. **Press Install, then Open.** That's it.

The app tells you when a new version is ready. You can also check yourself: **Settings > About > Check for updates now**.

## Use the remote

| Press | What happens in a video |
| --- | --- |
| **OK** | Shows the buttons |
| **Left / Right** | Goes 5 seconds back or forward. Hold the key to go further. |
| **Down** | Goes to the buttons, then to the next videos |
| **Back** | Goes back, or closes the video |

## Questions

**Do I need a Google account?**<br>
No. Sign in only if you want to see your own subscriptions and playlists. You can do it with your phone: just scan the code on the TV.

**Will I never see an ad?**<br>
We can't promise that. We saw none in our tests, but YouTube can change things at any time.

**Google Play Protect shows a message. Why?**<br>
The app is not in the Play Store, so Android may ask first. Install it only if you trust this page.

**It says "App not installed". What can I do?**<br>
Remove the old copy of the app first, then install again. This also removes the history and settings saved in the app.

**Nothing loads. What can I do?**<br>
Check the date and time of your TV box. If they are wrong, the app can't connect.

**Does it work on my device?**<br>
It is made for Android 5.0 and newer. We test it on an Android 12 TV box. On a phone, hold it sideways.

**I need help.**<br>
[Write to us here](https://github.com/mbnetworku/YouNew/issues). Tell us your device and the app version (**Settings > About**).
Please leave out your name, e-mail and other private things.

## What's new

**Version 33.35:** a new red logo, a search box and buttons that look like glass, and smaller steps when you move through a video.

The download can be one version behind this page. See [all changes](docs/HISTORY.md) and [all downloads](https://github.com/mbnetworku/YouNew/releases).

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

YouTV Plus is an independent project. It is not made, checked or supported by Google or YouTube.
