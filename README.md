# NaviCtrl

**A full music player for your Navidrome server.**

[![Latest release](https://img.shields.io/github/v/release/VoidedKN0X/NaviCtrl?label=download)](https://github.com/VoidedKN0X/NaviCtrl/releases/latest) ![Android 15+](https://img.shields.io/badge/Android-15%2B-3DDC84?logo=android&logoColor=white) [![License: GPL-3.0](https://img.shields.io/badge/license-GPL--3.0-blue)](LICENSE) ![Telemetry-free](https://img.shields.io/badge/telemetry-none-brightgreen) [![Sponsor](https://img.shields.io/badge/sponsor-GitHub-ea4aaa?logo=githubsponsors&logoColor=white)](https://github.com/sponsors/VoidedKN0X)

NaviCtrl is an Android music player for self-hosted [Navidrome](https://www.navidrome.org/) servers.

Part of the [Ctrl series](#the-ctrl-series) by VKNXWorks.

<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/VoidedKN0X/NaviCtrl"><img src=".github/assets/badge_obtainium.png" alt="Get it on Obtainium" height="80"></a> <a href="https://voidedkn0x.github.io/CtrlF-Droid/"><img src=".github/assets/badge_ctrlf-droid.png" alt="Get it from our F-Droid repo" height="80"></a>

## Screenshots

<p>
<img src=".github/assets/screenshots/1-songs.png" width="200" alt="Songs">
<img src=".github/assets/screenshots/2-now-playing.png" width="200" alt="Now playing">
<img src=".github/assets/screenshots/3-playlist.png" width="200" alt="Playlist">
<img src=".github/assets/screenshots/4-favourites.png" width="200" alt="Favourites">
</p>

## Features

- **Songs tab** with your whole library, A to Z or by date added, that opens instantly
- **Shuffle all**: an endless random queue
- **Favourites tab** for songs, albums and artists
- **Star ratings:** rate a song from one to five stars in its menu (in any list and in Now playing); tap the rating it has to take it away. Rated songs show their stars in the lists, and the ratings are kept on your server
- **Playlists tab** with your playlists and the ones shared on your server: play, shuffle or download them, make new ones, rename or delete your own, and remove songs
- **Background playback** with lock screen and Bluetooth controls
- **Synced lyrics** that follow the song (tap a line to jump there), from your server or, if you turn that on, from [LRCLIB](https://lrclib.net) when your server has none; kept on the phone so each song is looked up once
- **Sleep timer**, and a mix of similar songs started from any song
- **Up next queue** you can reorder; your last queue comes back after a restart
- **Play queue sync between devices**: your queue, song and position are saved on your server (on every song change, pause and when you leave the app, and every 5 minutes while playing), and NaviCtrl offers to continue a queue saved on another device or app (with where and when it was saved), or on request with **Resume from another device**
- **Gapless playback**, **crossfade** (up to 12 seconds, skipped between songs that run on from the same album) and **ReplayGain** (track or album, with preamp and clipping prevention)
- **Equalizer** with your phone's presets or your own band levels, and bass boost
- **Parametric equalizer**: up to 10 bands of your own (peak, low shelf, high shelf) with frequency, gain and width, a preamp and a curve of the result; NaviCtrl's own filters, the same on every phone
- **Downloads** of songs, albums and playlists for offline listening, original or converted (MP3, Opus or AAC at the bitrate you pick), with Wi-Fi only, a space limit, resume after a dropped connection, and a **Downloaded only** view in the Songs tab; plus a cache of played songs
- **Scrobbling** to Last.fm and ListenBrainz through Navidrome
- **Album and artist pages**, search, and **Add to playlist** from any song or album
- **Internet radio**: the stations on your server's list, under Playlists. What a station says is on now shows with it and in the media notification
- **Now playing widget** for your home screen: cover, title and artist with previous, play and next. It's redrawn when the song, or play and pause, changes; never on a timer
- **Share links**: make a public link to a song, album or playlist from its menu and send it with Android's share sheet; see, copy (marked as private, so it isn't shown in clipboard previews) and delete your links under your profile picture (needs `EnableSharing` on your Navidrome server)
- **Scan for new music** on your server from the app (admin accounts)
- **Several servers and accounts**; streaming quality for Wi-Fi and mobile data, and optionally **loading the whole next song ahead on mobile data** so music carries on where reception drops
- **Short vibrations** when you switch tabs, flip a switch or type your PIN; a firmer one after a wrong PIN. They are Android's own touch feedback, which has its setting in Android
- **English, Dutch, French and German**, following your phone's language
- **Export and import of settings** as a file (no accounts, passwords or lock settings in it)
- **App lock** with its own PIN and optional fingerprint unlock; your server password stays encrypted while the app is locked, and music and downloads that are already running carry on
- **Hide in screenshots** and **Hide in recent apps**, two separate switches, both off by default

## Requirements

- Android 15 or newer, on a 64-bit ARM phone (nearly every phone from the last several years)
- A Navidrome server, or music stored on the phone (**Use music on this phone** on the sign-in screen)
- **Google-free and de-Googled:** no Google Play services, Firebase or other Google services, and the app never contacts Google. It works the same on de-Googled phones (GrapheneOS, CalyxOS, /e/OS, LineageOS without Google apps).

## Install

1. On your phone, open the [latest release](https://github.com/VoidedKN0X/NaviCtrl/releases/latest), scroll down to **Assets** and tap the file that ends in `.apk` (for example `NaviCtrl-v0.7.3.apk`) to download it. The "Source code" zip and tar.gz files are not the app; you don't need them.
2. Open the downloaded file. Android may ask you to allow installing apps from your browser or file manager.
3. Updates install over the old version. Your settings and login are kept.

**Automatic updates:** on your phone, tap one of the buttons below.

- **Obtainium:** install [Obtainium](https://github.com/ImranR98/Obtainium) first. The button adds NaviCtrl and installs every new release for you.
- **F-Droid:** adds the [CtrlF-Droid repo](https://voidedkn0x.github.io/CtrlF-Droid/) to F-Droid, Droid-ify or Neo Store, with every Ctrl app and automatic updates.

<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/VoidedKN0X/NaviCtrl"><img src=".github/assets/badge_obtainium.png" alt="Get it on Obtainium" height="80"></a> <a href="https://voidedkn0x.github.io/CtrlF-Droid/"><img src=".github/assets/badge_ctrlf-droid.png" alt="Get it from our F-Droid repo" height="80"></a>

If the Obtainium button doesn't open the app, add `https://github.com/VoidedKN0X/NaviCtrl` in Obtainium by hand.

## Is it safe to install?

- **Open source.** All of NaviCtrl's code is in this repo, under the GPL-3.0 license. Anyone can read it.
- **Built by GitHub, not on a personal computer.** Every release on the Releases page is built by [the build workflow](.github/workflows/build.yml) on GitHub Actions, straight from the code in this repo. The signing key is kept away from the build: one job builds the APK without any secrets, and a separate job that runs no code from this repo signs it and checks the signature against the fingerprint below.
- **Always signed with the same key.** Android refuses to install an update that's signed with a different key, so nobody else can publish an update over your copy. The [CtrlF-Droid repo](https://voidedkn0x.github.io/CtrlF-Droid/) only accepts APKs signed with this key too. The SHA-256 fingerprint of the signing certificate is:

  ```
  20:78:6F:26:52:F1:D3:27:F8:FC:C1:8B:3D:D5:43:06:6F:AD:33:34:90:E2:3B:FE:00:34:93:09:A1:10:FE:FC
  ```

  Advanced users can compare it with [AppVerifier](https://github.com/soupslurpr/AppVerifier).
- **Check a download:** the release notes list the APK's SHA-256 checksum, so you can compare it with the file you downloaded. With the [GitHub CLI](https://cli.github.com/), `gh attestation verify <apk> -R VoidedKN0X/NaviCtrl` proves the APK was built by this repo's build workflow from the tagged commit. The signing-certificate fingerprint above stays the check that matters for updates.

**Permissions** NaviCtrl asks for, and why:

| Permission | What it's for |
| --- | --- |
| Internet | Talking to your Navidrome server (music, artwork, lyrics, your library), and looking up lyrics on LRCLIB when your server has none (only if you turn that on) |
| Network state | Picking the Wi-Fi or mobile data streaming quality, and waiting for Wi-Fi for downloads when you ask |
| Notifications | The playback notification with its controls (Android asks you first) |
| Foreground service and media playback service | Keeping music playing while NaviCtrl is in the background |
| Wake lock | Keeping music and downloads going while the screen is off |
| Change audio settings | The equalizer and bass boost on NaviCtrl's own playback |
| Use biometrics | Optional fingerprint unlock for the app lock |
| Hide other apps' floating windows | Hiding other apps' floating windows (chat heads, overlays) over the PIN screen, sign-in and "can't be undone" confirmations, so nothing can cover them. No prompt, and nothing changes on other screens |
| Music and audio (optional) | **Music on this phone**: playing the songs stored on the phone, only asked for when you choose it |
| Run at startup | Picking up downloads that were still waiting when the phone restarted (they start after you unlock NaviCtrl) |

Android also lists a permission named after NaviCtrl itself (`DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`): it only lets NaviCtrl's own parts talk to each other, and no other app can hold it.

NaviCtrl can't read your contacts, location or microphone, or any of your files other than music (and those only after you choose Music on this phone). See [Privacy](#privacy) for what it sends and where.

## Getting started

No server? Tap **Use music on this phone** on the sign-in screen to play the songs stored on the phone. Favourites, playlists and play counts for them are kept on the phone.

1. Enter your Navidrome address, e.g. `https://music.example.com`. An `http://` address is accepted for a server on your own network or VPN; for a server on the internet use `https://`, so your password isn't readable on the way.
2. Sign in with your Navidrome username and password.
3. Tap **Shuffle all**, pick a song, or open the **Playlists** tab to start listening.

Downloads, **Settings**, accounts, sign out and (for admins) **Scan for new music** are behind your profile picture at the top right.

Tap the tab you are on (Songs, Favourites, Playlists or Search) to go back to the top of its list.

## Tips and troubleshooting

- **Plain HTTP** works, but the app warns you first because your password would be sent unencrypted.
- **Start a mix from this song** (in a song's menu) needs Last.fm set up in Navidrome.
- **Scrobbling** and play counts use **Settings > Report what I play**; Last.fm and ListenBrainz are linked in Navidrome itself.

## App lock

Turn it on under your profile picture › **Settings > Privacy and security > App lock**. It's off until you turn it on.

- **Its own app PIN** of at least 6 digits, separate from your phone's screen lock. Very obvious PINs such as 111111 or 123456 are refused.
- **Unlock with fingerprint** (optional) only accepts strong biometrics, such as the fingerprint sensor, checked by the phone's secure hardware. Face unlock that only uses the camera isn't accepted. Turning it on asks for your app PIN first. The PIN is still needed after the phone restarts and at least every 72 hours, and adding a new fingerprint to the phone turns fingerprint unlock off until you turn it on again.
- **Your server password is encrypted with the PIN while NaviCtrl is locked.** The key only exists in memory while the app is unlocked and is wiped the moment it locks. The PIN itself is never stored: it's stretched with 600,000 rounds of PBKDF2 and mixed with a key held in the phone's secure hardware, so a copy of the app's files isn't enough to guess it on a computer.
- **Wrong PINs:** after 5 tries you wait 30 seconds, doubling up to 15 minutes. Restarting the app or the phone, or changing the clock, doesn't skip the wait.
- **Lock again:** as soon as you leave the app (the default), after 1, 5 or 15 minutes or 1 hour away, or only when the app restarts. Opening a link from the About section and answering the notification permission question don't count as leaving, unless you stay away for more than 5 minutes.
- **Change app PIN** asks for your current PIN first, and turning the app lock off asks for the PIN too.
- **Forgot your PIN?** It can't be recovered, because it encrypts your server passwords. The lock screen offers to remove every account and delete the downloads, played music and artwork kept on the phone; nothing changes on your Navidrome server. If the phone has a screen lock, you confirm with it (or a fingerprint) first, so someone who picks up your unlocked phone can't simply reset NaviCtrl.
- **With the app lock on**, the recent-apps screen always shows a blank card, music that's already playing (or paused with a queue) and downloads in progress carry on while NaviCtrl is locked, with their controls in the notification, on the lock screen and on Bluetooth devices, and plays are still reported to your server: they keep the sign-in they need in memory until they stop, and anything new needs an unlock. Downloads that were waiting when the phone restarted start after you unlock.

Two more switches in the same section work with or without the app lock, and are both off until you turn them on:

- **Hide in screenshots**: screenshots and screen recordings show a blank screen (and so does the recent-apps view).
- **Hide in recent apps**: the recent-apps view shows a blank card instead of NaviCtrl. Screenshots still work.

The sign-in screen and the lock and PIN screens are always kept out of screenshots and recordings, whatever these switches say.

While the lock, PIN or sign-in screen or a "can't be undone" confirmation is showing, other apps' floating windows (chat heads, overlays) are hidden so nothing can cover it, and apps that read the screen through accessibility can't see the PIN or lock screen; real accessibility tools such as screen readers still work, and password managers can still fill the sign-in screen.

## Privacy

**Telemetry-free.** NaviCtrl has no analytics, crash reporting, usage stats or tracking of any kind. It talks to your own Navidrome server, and beyond it only to a radio station you tap, and to one other service for lyrics your server doesn't have (see below): cover art, similar songs and your server's lyrics all come through your server, and scrobbles to Last.fm and ListenBrainz are sent by Navidrome, not by the app. Your password is stored encrypted on the phone (and with your app PIN while the app lock is on), because Navidrome's music API needs it to sign every request; it's only ever sent to your server: as a salted hash for music requests, and as is (over your server's connection) when signing in to Navidrome's own API for the Songs tab and admin features.

- **Servers:** only the Navidrome servers you sign in to. A redirect to another server never gets your sign-in, and plain HTTP is only used for a server you chose after the "unencrypted" warning. **Music on this phone** never goes online.
- **Internet radio:** listening goes straight from your phone to the station you tap, so the station sees your phone's internet address and NaviCtrl's name and version, nothing of your account. Stations that broadcast without encryption are marked **not encrypted**. Nothing is contacted until you tap a station, and what you listen to isn't saved or scrobbled.
- **Lyrics from LRCLIB (off unless you turn it on):** with **Settings > Lyrics > Find lyrics online (LRCLIB)** on, when your server has no lyrics for a song, NaviCtrl asks [LRCLIB](https://lrclib.net) (a free, open lyrics database, no account). It sends only the song's title, artist, album and length, with a User-Agent naming NaviCtrl and this repo, as LRCLIB asks; never your server address, username or anything else about you. Each song is looked up once (the answer, including "none found" for a week, is kept on the phone). It is off by default; restoring a settings file can switch it (and **Report what I play**) off, never on. Music on this phone never uses it. The connection to LRCLIB is always HTTPS and only accepts certificates from the phone's built-in certificate authorities, not ones you (or someone else) installed on the phone.
- **Links:** the Support, Report a bug, Source code and Licence rows in About open in your browser only when you tap them; the app itself doesn't contact GitHub.
- **No update check:** NaviCtrl never checks for updates by itself; Obtainium or the F-Droid client does that if you use one.
- **Other apps** can't control playback or browse your library through NaviCtrl's music service; only NaviCtrl and the phone's own media controls (notification, lock screen, Bluetooth, car) can.
- **Encrypted on the phone:** the list of your downloads, the saved play queue, cached lyrics and, for music on this phone, your favourites, ratings, play counts and playlists are stored encrypted, with a key held by the phone's secure hardware. Downloaded songs, the playback cache and cached cover art are ordinary files in the app's private storage (named by hashes, not titles), because the player reads them directly. If that key is ever lost, only the pages that show this data are affected: Downloads (and "Downloaded only" on the Songs tab) and, for music on this phone, Favourites and Playlists say "Can't open your saved data" (with **Try again** and **Start empty**), while browsing, streaming and playback carry on; nothing is deleted or written over.
- **No backups:** Android doesn't back up NaviCtrl's data or move it to a new phone.

**Google-free.** No Google Play services, Firebase or other Google libraries, and nothing ever goes to Google. Every build checks its dependencies for them, and release builds write nothing about you to the phone's log.

## Security

Found a security problem? Please don't open a public issue: [report it privately](https://github.com/VoidedKN0X/NaviCtrl/security/advisories/new). [SECURITY.md](SECURITY.md) says what counts, which versions get fixes and how releases are built and protected.

**Certificate authorities:** NaviCtrl checks your server's certificate with Android's own list and the ones you installed yourself in Android's settings, so a server with its own certificate authority works too. Only install a certificate authority you trust.

## How NaviCtrl is made

NaviCtrl is a one-person project by VoidedKN0X (VKNXWorks). Much of the code is written with the help of AI (Claude, by Anthropic). I decide what the app does, review the changes and use the app myself. Every change is listed in the [changelog](CHANGELOG.md), and you can read every line of code here.

## Build from source

You need [Android Studio](https://developer.android.com/studio), or JDK 17 and the Android SDK.

1. Clone the repo:
   ```bash
   git clone https://github.com/VoidedKN0X/NaviCtrl.git
   cd NaviCtrl
   ```
2. Build the app:
   ```bash
   ./gradlew assembleDebug
   ```
   On Windows, use `gradlew.bat assembleDebug`.
3. The APK is in `app/build/outputs/apk/debug/`. Copy it to your phone and install it.

Or open the folder in Android Studio and press **Run** with your phone connected.

**Dependency verification:** every library and plugin the build downloads is checked against its SHA-256 checksum in `gradle/verification-metadata.xml`, and the build stops if one doesn't match. When you change a dependency, a plugin or the Gradle version, run the **Dependency verification metadata** workflow (Actions tab, **Run workflow**), decode the file it prints, check the diff and commit it together with the change.

## Support the project

NaviCtrl is free and open source. If it's useful to you, tap **Support NaviCtrl** under **About** on the You page (tap your profile picture) to sponsor development on [GitHub Sponsors](https://github.com/sponsors/VoidedKN0X). Found a problem or have an idea? Tap **Report a bug** in the same section, or [open an issue](https://github.com/VoidedKN0X/NaviCtrl/issues/new/choose) and pick the bug report or feature request form. Starring the repo helps too.

## The Ctrl series

Native apps for self-hosted services and everyday tools, all with the same Material You design. Most of them exist for Android and for Linux phones (postmarketOS / Phosh). The Android apps install from their Releases page or the [CtrlF-Droid](https://github.com/VoidedKN0X/CtrlF-Droid) F-Droid repo, the Linux apps with apk from the [Ctrl apk repository](https://github.com/VoidedKN0X/ctrl-apk).

| App | What it's for | Android | Linux |
| --- | --- | --- | --- |
| AdCtrl | Control your AdGuard Home DNS server | [AdCtrl](https://github.com/VoidedKN0X/AdCtrl) | [AdCtrl-Linux](https://github.com/VoidedKN0X/AdCtrl-Linux) |
| ArrCtrl | Radarr, Sonarr, Prowlarr, Bazarr, qBittorrent, autobrr and Cleanuparr in one app | [ArrCtrl](https://github.com/VoidedKN0X/ArrCtrl) | [ArrCtrl-Linux](https://github.com/VoidedKN0X/ArrCtrl-Linux) |
| AskCtrl | Chat with Claude, OpenAI and your own AI servers, with your own keys | [AskCtrl](https://github.com/VoidedKN0X/AskCtrl) | [AskCtrl-Linux](https://github.com/VoidedKN0X/AskCtrl-Linux) |
| AuthCtrl | Offline two-factor authenticator with an encrypted vault | [AuthCtrl](https://github.com/VoidedKN0X/AuthCtrl) | [AuthCtrl-Linux](https://github.com/VoidedKN0X/AuthCtrl-Linux) |
| BeamCtrl | TV remote for phones with an IR blaster | [BeamCtrl](https://github.com/VoidedKN0X/BeamCtrl) | – |
| BinCtrl | Waste collection calendar for Belgium, with reminders | [BinCtrl](https://github.com/VoidedKN0X/BinCtrl) | [BinCtrl-Linux](https://github.com/VoidedKN0X/BinCtrl-Linux) |
| CallCtrl | Phone app: dialer, call history and in-call screen | [CallCtrl](https://github.com/VoidedKN0X/CallCtrl) | – |
| CameraCtrl | Private camera with RAW (DNG) on every lens | [CameraCtrl](https://github.com/VoidedKN0X/CameraCtrl) | [CameraCtrl-Linux](https://github.com/VoidedKN0X/CameraCtrl-Linux) |
| ChatCtrl | Matrix chat client for matrix.org and self-hosted Synapse | [ChatCtrl](https://github.com/VoidedKN0X/ChatCtrl) | [ChatCtrl-Linux](https://github.com/VoidedKN0X/ChatCtrl-Linux) |
| ClockCtrl | Alarms, timers, stopwatch and world clock | [ClockCtrl](https://github.com/VoidedKN0X/ClockCtrl) | [ClockCtrl-Linux](https://github.com/VoidedKN0X/ClockCtrl-Linux) |
| ContactCtrl | Contacts: browse, edit, import and export | [ContactCtrl](https://github.com/VoidedKN0X/ContactCtrl) | – |
| CordCtrl | Unofficial, native Discord client | [CordCtrl](https://github.com/VoidedKN0X/CordCtrl) | [CordCtrl-Linux](https://github.com/VoidedKN0X/CordCtrl-Linux) |
| CraftyCtrl | Manage Minecraft servers on Crafty Controller | [CraftyCtrl](https://github.com/VoidedKN0X/CraftyCtrl) | [CraftyCtrl-Linux](https://github.com/VoidedKN0X/CraftyCtrl-Linux) |
| DateCtrl | Calendar for the calendars on your phone and your accounts | [DateCtrl](https://github.com/VoidedKN0X/DateCtrl) | [DateCtrl-Linux](https://github.com/VoidedKN0X/DateCtrl-Linux) |
| DiagCtrl | Offline phone tests and reports | [DiagCtrl](https://github.com/VoidedKN0X/DiagCtrl) | – |
| DocCtrl | Private, offline viewer for PDFs, e-books and comics | [DocCtrl](https://github.com/VoidedKN0X/DocCtrl) | [DocCtrl-Linux](https://github.com/VoidedKN0X/DocCtrl-Linux) |
| FilesCtrl | File manager with NFS, SMB, SFTP, FTP and WebDAV | [FilesCtrl](https://github.com/VoidedKN0X/FilesCtrl) | [FilesCtrl-Linux](https://github.com/VoidedKN0X/FilesCtrl-Linux) |
| FluxCtrl | Native Fluxer chat client with voice and video calls | [FluxCtrl](https://github.com/VoidedKN0X/FluxCtrl) | [FluxCtrl-Linux](https://github.com/VoidedKN0X/FluxCtrl-Linux) |
| FrigateCtrl | Watch and review your Frigate NVR cameras | [FrigateCtrl](https://github.com/VoidedKN0X/FrigateCtrl) | [FrigateCtrl-Linux](https://github.com/VoidedKN0X/FrigateCtrl-Linux) |
| GalleryCtrl | Private, offline gallery with an encrypted vault | [GalleryCtrl](https://github.com/VoidedKN0X/GalleryCtrl) | [GalleryCtrl-Linux](https://github.com/VoidedKN0X/GalleryCtrl-Linux) |
| HomeCtrl | Native app for your Home Assistant | [HomeCtrl](https://github.com/VoidedKN0X/HomeCtrl) | [HomeCtrl-Linux](https://github.com/VoidedKN0X/HomeCtrl-Linux) |
| ImmichCtrl | Photos and backup for your Immich server | [ImmichCtrl](https://github.com/VoidedKN0X/ImmichCtrl) | [ImmichCtrl-Linux](https://github.com/VoidedKN0X/ImmichCtrl-Linux) |
| JellyCtrl | Movies, shows, music and Live TV from Jellyfin | [JellyCtrl](https://github.com/VoidedKN0X/JellyCtrl) | [JellyCtrl-Linux](https://github.com/VoidedKN0X/JellyCtrl-Linux) |
| LijnCtrl | Live De Lijn bus and tram departures | [LijnCtrl](https://github.com/VoidedKN0X/LijnCtrl) | [LijnCtrl-Linux](https://github.com/VoidedKN0X/LijnCtrl-Linux) |
| LinkCtrl | Connect your phone and computer (KDE Connect) | [LinkCtrl](https://github.com/VoidedKN0X/LinkCtrl) | [LinkCtrl-Linux](https://github.com/VoidedKN0X/LinkCtrl-Linux) |
| LumenCtrl | Private, offline photo and video editor | [LumenCtrl](https://github.com/VoidedKN0X/LumenCtrl) | [LumenCtrl-Linux](https://github.com/VoidedKN0X/LumenCtrl-Linux) |
| MailCtrl | Email for Gmail and Proton Mail | [MailCtrl](https://github.com/VoidedKN0X/MailCtrl) | [MailCtrl-Linux](https://github.com/VoidedKN0X/MailCtrl-Linux) |
| MapsCtrl | Private, offline maps and navigation | [MapsCtrl](https://github.com/VoidedKN0X/MapsCtrl) | [MapsCtrl-Linux](https://github.com/VoidedKN0X/MapsCtrl-Linux) |
| MemoCtrl | Notes on your Memos server | [MemoCtrl](https://github.com/VoidedKN0X/MemoCtrl) | [MemoCtrl-Linux](https://github.com/VoidedKN0X/MemoCtrl-Linux) |
| **NaviCtrl** (this app) | Music player for Navidrome servers | [NaviCtrl](https://github.com/VoidedKN0X/NaviCtrl) | [NaviCtrl-Linux](https://github.com/VoidedKN0X/NaviCtrl-Linux) |
| NtfyCtrl | Shared ntfy push service for the Ctrl apps, with topics and history | – | [NtfyCtrl-Linux](https://github.com/VoidedKN0X/NtfyCtrl-Linux) |
| PaperCtrl | Scan and browse documents on Paperless-ngx | [PaperCtrl](https://github.com/VoidedKN0X/PaperCtrl) | [PaperCtrl-Linux](https://github.com/VoidedKN0X/PaperCtrl-Linux) |
| PrintCtrl | Bambu Lab printers through Bambuddy, and Spoolman spools | [PrintCtrl](https://github.com/VoidedKN0X/PrintCtrl) | [PrintCtrl-Linux](https://github.com/VoidedKN0X/PrintCtrl-Linux) |
| ProxCtrl | Manage your Proxmox VE server | [ProxCtrl](https://github.com/VoidedKN0X/ProxCtrl) | [ProxCtrl-Linux](https://github.com/VoidedKN0X/ProxCtrl-Linux) |
| RecorderCtrl | Private, offline voice recorder | [RecorderCtrl](https://github.com/VoidedKN0X/RecorderCtrl) | [RecorderCtrl-Linux](https://github.com/VoidedKN0X/RecorderCtrl-Linux) |
| ReelCtrl | Video and music player for the files on your phone and network streams | [ReelCtrl](https://github.com/VoidedKN0X/ReelCtrl) | [ReelCtrl-Linux](https://github.com/VoidedKN0X/ReelCtrl-Linux) |
| RideCtrl | Offline maintenance, fuel and mod log for your vehicles | [RideCtrl](https://github.com/VoidedKN0X/RideCtrl) | [RideCtrl-Linux](https://github.com/VoidedKN0X/RideCtrl-Linux) |
| SeerrCtrl | Request movies and shows on Seerr / Jellyseerr | [SeerrCtrl](https://github.com/VoidedKN0X/SeerrCtrl) | [SeerrCtrl-Linux](https://github.com/VoidedKN0X/SeerrCtrl-Linux) |
| SendCtrl | Send files and text to nearby devices with LocalSend | [SendCtrl](https://github.com/VoidedKN0X/SendCtrl) | [SendCtrl-Linux](https://github.com/VoidedKN0X/SendCtrl-Linux) |
| ShutterCtrl | Remote control and photo transfer for Canon cameras | [ShutterCtrl](https://github.com/VoidedKN0X/ShutterCtrl) | – |
| SkyCtrl | Weather, air quality, pollen and warnings for your places | [SkyCtrl](https://github.com/VoidedKN0X/SkyCtrl) | [SkyCtrl-Linux](https://github.com/VoidedKN0X/SkyCtrl-Linux) |
| SoundCtrl | JBL headphones and speakers, without the account | [SoundCtrl](https://github.com/VoidedKN0X/SoundCtrl) | – |
| SumCtrl | Offline calculator, unit converter and work tools | [SumCtrl](https://github.com/VoidedKN0X/SumCtrl) | [SumCtrl-Linux](https://github.com/VoidedKN0X/SumCtrl-Linux) |
| SynapseCtrl | Administer your Matrix Synapse server | [SynapseCtrl](https://github.com/VoidedKN0X/SynapseCtrl) | [SynapseCtrl-Linux](https://github.com/VoidedKN0X/SynapseCtrl-Linux) |
| TalkCtrl | Cardo intercom settings, radio and updates | [TalkCtrl](https://github.com/VoidedKN0X/TalkCtrl) | – |
| TapoCtrl | Tapo plugs, bulbs and cameras on your home network | [TapoCtrl](https://github.com/VoidedKN0X/TapoCtrl) | [TapoCtrl-Linux](https://github.com/VoidedKN0X/TapoCtrl-Linux) |
| TextCtrl | Private SMS and MMS messaging | [TextCtrl](https://github.com/VoidedKN0X/TextCtrl) | – |
| TrueCtrl | Monitor and manage your TrueNAS server | [TrueCtrl](https://github.com/VoidedKN0X/TrueCtrl) | [TrueCtrl-Linux](https://github.com/VoidedKN0X/TrueCtrl-Linux) |
| TubeCtrl | YouTube without ads, with SponsorBlock, Return YouTube Dislike and DeArrow | [TubeCtrl](https://github.com/VoidedKN0X/TubeCtrl) | [TubeCtrl-Linux](https://github.com/VoidedKN0X/TubeCtrl-Linux) |
| VaultCtrl | Bitwarden and Vaultwarden password manager | [VaultCtrl](https://github.com/VoidedKN0X/VaultCtrl) | [VaultCtrl-Linux](https://github.com/VoidedKN0X/VaultCtrl-Linux) |
| WakeCtrl | Keep the screen awake, per app or while charging | [WakeCtrl](https://github.com/VoidedKN0X/WakeCtrl) | – |
| WrtCtrl | Manage your OpenWrt router | [WrtCtrl](https://github.com/VoidedKN0X/WrtCtrl) | [WrtCtrl-Linux](https://github.com/VoidedKN0X/WrtCtrl-Linux) |

## License

NaviCtrl is licensed under the [GNU General Public License v3.0](LICENSE). © VKNXWorks

NaviCtrl is an independent app and isn't made by or affiliated with the Navidrome project.

NaviCtrl bundles no fonts: it uses your phone's own fonts.
