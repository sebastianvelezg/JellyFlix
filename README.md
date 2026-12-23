<div align="center">

<img src="branding/banner.png" alt="Jellyflix" width="640">

### Your own Jellyfin library, with a streaming-service feel. On the web and on your TV.

Independent and open source. No accounts, no telemetry, no server of ours: it talks only to the Jellyfin server **you** run.

[![CI](https://github.com/sebastianvelezg/JellyFlix/actions/workflows/ci.yml/badge.svg)](https://github.com/sebastianvelezg/JellyFlix/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/sebastianvelezg/JellyFlix?color=8b5cf6)](https://github.com/sebastianvelezg/JellyFlix/releases)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
[![Jellyfin 10.10+](https://img.shields.io/badge/Jellyfin-10.10%2B-8b5cf6)](https://jellyfin.org)
[![Web + Android TV](https://img.shields.io/badge/platforms-Web%20%7C%20Android%20TV-0ea5e9)](#what-each-app-has)
[![Docker](https://img.shields.io/badge/docker-ready-2496ed?logo=docker&logoColor=white)](web/README.md#host-it-for-your-devices)
[![PRs welcome](https://img.shields.io/badge/PRs-welcome-22c55e.svg)](CONTRIBUTING.md)

[**What's new**](#-whats-new) ·
[**A look around**](#-a-look-around) ·
[**Features**](#-features) ·
[**Play on…**](#-play-on-another-device) ·
[**Make it yours**](#-make-it-yours) ·
[**Accounts**](#-accounts-for-the-whole-house) ·
[**Administration**](#%EF%B8%8F-for-server-administrators) ·
[**Plugins**](#-plugins-and-integrations) ·
[**Get started**](#-get-started) ·
[**FAQ**](#-faq) ·
[**Contributing**](#-contributing)

<br>

<img src="docs/screenshots/hero.jpg" alt="Jellyflix on a laptop, a TV and a phone" width="920">

<sub>Real screenshots from the author's own Jellyfin server, each one in a different look. See the [disclaimer](#-disclaimer) about what the pictures show.</sub>

</div>

<br>

## Why Jellyflix?

Jellyfin is a wonderful server, and its stock clients are powerful and plain. Jellyflix is for people who want the *front door* to their library to feel like the services they are used to:
a banner that mixes movies and series, rows that follow what you are watching, a random pick when you cannot decide, a look you can change to your taste, and a player and a remote-friendly TV app that just work.

- **Pure client.** Static files for the web, one APK for the TV. Nothing to sign up for, nothing that phones home.
- **Your server does the work.** The apps never transcode; they tell Jellyfin what the device can play and use what it answers.
- **Two apps, one look.** The web app and the TV app share their design, their rules and their sections, so moving between them feels natural.
- **Yours to shape.** Backgrounds, accent colours, poster size and the rows of the home page are all your choice, on both apps.
- **Run your server from it.** Server administrators get tools to scan, fix, edit and manage, right where they watch (web app).

## 🆕 What's new

The full list is in the [changelog](CHANGELOG.md).

### 2.4.0

The new look reaches the rest: Modules, Match, Retro TV and Seerr, on the TV and on the web.

- **Retro TV on the TV** shows what is on every channel as pictures, or a guide by the hour, and leaving a channel no longer fills *Continue watching* with its films.
- **Match on the TV** asks first how you will vote, with this remote or with your phones; the last vote can be undone, and there is a way out when you cannot agree.
- **Going back on the TV** returns to the card or button you came from, also at the end of a long row and in Search.
- **One panel in the TV player** for sound, subtitles, chapters, episodes and the channel guide, and a search in **Settings** that understands other words for the same thing.
- **On the web,** Modules, Seerr, Wrapped, Library health and the bar that controls another device are redrawn, and dates and numbers follow the language of the app.

### 2.3.0

A new look for the TV app, made for the sofa. Nothing to relearn: the same sections and settings, drawn better.

- **A side menu** of icons that opens with the names of the sections (the bar at the top is still a choice in Settings).
- **Movie and series pages that fill the screen,** with the title's logo, its facts on one line, Play and round buttons that say their name.
- **Book, audiobook and album pages** with the cover over a blurred copy of itself; **Settings** laid out like the TV's own; a cleaner **player** and **search**.
- **One button, one focus, one type scale** across the whole app, pages that show their shape while they load, and calmer motion that follows the TV's *Remove animations*.

### 2.2.0

More from the modules container, a TV that catches up with the web, and a tidier home page.

- **Wrapped.** Your year or month in watching: hours, movies and episodes, your top genres, series and movies, the titles of each month, and a picture to download and share (made in your browser). Administrators can also see the whole house together.
- **Ratings from other sites** on every title's page (IMDb, Rotten Tomatoes, Metacritic, Letterboxd, Trakt, TMDb), on the web and on the TV, with your own free TMDb or MDBList key kept in your container.
- **Library health** for administrators: titles with no cover or no subtitles in your language, duplicates, missing episodes and files most players would convert.
- **Seerr on the TV:** look up a movie or series, see where it stands and ask for it, with your own Seerr account.
- **Now on Retro TV:** a row of Home with the channels that are on the air now, a press away from tuning in. And in **Match**, when nobody agrees, *Save them for another night* keeps the finalists in a playlist.
- **A second subtitle line on the TV** (to read the original and your language at once), **pin collections to Home** and **Continue watching and Next up in one row**, on the web and on the TV.
- **A diagnostic report** (web and TV) to paste or read out when you ask for help, made on the device and sent nowhere, and a faster-opening TV app.

### 2.0.0

A bigger step: styled subtitles, a music equalizer and a TV that catches up with the web.

- **Styled subtitles keep their style.** `.ass` subtitles (the usual ones in anime) show their colours, positions and fonts on the web and on the TV, instead of plain white text.
- **A music equalizer** (ten bands, presets and your own curve on the web; presets on the TV) and **even volume** between songs.
- **Watch together on the TV:** make or join a group on your server's SyncPlay and press play for everybody at once.
- **Kids mode on the TV, voice search, search in Settings,** and *how much of the season you have watched* on the series page.
- **Playback info on the web player:** press **I** to see how the file is delivered and why the server converts it.

## 📸 A look around

<table>
<tr>
<td width="50%"><img src="docs/screenshots/web-home.jpg" alt="Jellyflix Web: the home page with a featured banner and Discover something new"><br><sub><b>Web — Home:</b> a banner that mixes movies and series, and something new to try.</sub></td>
<td width="50%"><img src="docs/screenshots/tv-home.jpg" alt="Jellyflix TV: the home screen with a featured banner"><br><sub><b>TV — Home:</b> the same banner, made for a remote.</sub></td>
</tr>
<tr>
<td><img src="docs/screenshots/web-music-player.jpg" alt="Jellyflix Web: the full-screen music player with the cover, the controls, the queue and the sleep timer"><br><sub><b>Music player:</b> full screen, with the queue, lyrics and a sleep timer.</sub></td>
<td><img src="docs/screenshots/tv-detail.jpg" alt="Jellyflix TV: a movie's page with Play, Trailer, how it will play and the cast"><br><sub><b>A title on the TV:</b> how it will play, a trailer and the cast.</sub></td>
</tr>
</table>

<p align="center"><img src="docs/screenshots/web-themes.jpg" alt="The same home page of Jellyflix Web in six looks: true black with ocean, midnight with violet, dusk with rose, pine with emerald, cocoa with amber and charcoal with aqua" width="100%"></p>
<p align="center"><sub>One page, six looks: each background and accent colour is a choice in Settings → Appearance, on the web and on the TV. The pictures in this page use a different one each.</sub></p>

## ✨ Features

<table>
<tr>
<td width="33%" valign="top">

**A home that follows you**

A banner mixing movies and series, *Discover something new* (a random movie, a series you never started, an album), Continue watching (a title can be hidden from it, and a series from Next up, without touching what you have watched), Next up, Watch later, "New since your last visit", "Coming up" and "Because you watched…". An optional *Are you still watching?* stops a long run of titles that began by themselves, and a sleep timer stops the video at the time you choose.

</td>
<td width="33%" valign="top">

**Your whole library**

Movies, series, anime, music videos, books, collections and music, each with a banner, sort, filters (genre, decade, rating, 4K…), an A–Z jump, cast pages and search. Music keeps playing while you browse.

</td>
<td width="33%" valign="top">

**A real player**

Direct play or the server's HLS conversion, audio tracks, subtitles you can style and time-shift, skip intro and credits, chapters, seek-bar pictures, next episode with an Up next card, cinema mode, subtitles searched on your server's plugin, a quality limit, and progress synced to Jellyfin.

</td>
</tr>
<tr>
<td valign="top">

**Music and lyrics**

Albums, artists, playlists, a full-screen player with a reorderable queue, a sleep timer, and lyrics that follow the song (timed lyrics from your server's lyrics plugin).

</td>
<td valign="top">

**Organise**

Playlists of movies and episodes that play through, a one-click Watch later, favorites, and a menu on every poster.

</td>
<td valign="top">

**Sign in without typing**

Quick Connect: a six-digit code you approve from another device, so no password on a TV remote. The TV even finds your server on the home network.

</td>
</tr>
<tr>
<td valign="top">

**One controls the other**

Start a movie or a song on your TV, your phone or another computer, control it from any of them, and hand over what is playing without losing your place.

</td>
<td valign="top">

**Your stats**

Hours watched, your months and genres, what you watched twice. With the Playback Reporting plugin: the real time played, when you watch and on which devices.

</td>
<td valign="top">

**Made for the sofa**

D-pad navigation, a Google TV *Continue watching* row, a screen margin and text size for TVs that crop the picture, and an Info panel that tells you why the server is converting.

</td>
</tr>
<tr>
<td valign="top">

**Plugin aware**

Uses Intro Skipper, lyrics, subtitle, box-set, artwork and playback-reporting plugins when your server has them. Nothing breaks when it does not.

</td>
<td valign="top">

**Easy to host**

A tiny Docker image (`amd64` and `arm64`), `docker compose up`, plain Node, or any static web server. Your Jellyfin address is a setting, not a rebuild. Installable as an app (PWA).

</td>
<td valign="top">

**Five languages, on both apps**

English, Spanish, Portuguese, French and German on the web and on the TV. The web switches in Settings, the TV follows the language of the TV, and a test keeps every text translated. Accessibility is checked automatically (WCAG 2.1 A and AA).

</td>
</tr>
<tr>
<td valign="top">

**Books and audiobooks**

A Books library gets its own tab. The web app reads **EPUB**, **PDF** and **comics (CBZ)** in its own reader (dark, light or sepia pages) and remembers where you stopped; audiobooks play in the music player on both apps.

</td>
<td valign="top">

**Live TV**

Your channels with what is on each, a guide, favorites and the live stream your server provides: channel up and down on the arrow keys or the remote, and a quality choice on the web.

</td>
<td valign="top">

**A menu that is yours**

The buttons at the top can show icons and names, only icons or only names, in the order you want, and the ones you do not use can be turned off. The bar scrolls instead of cutting anything off.

</td>
</tr>
<tr>
<td valign="top">

**Accounts for the house**

Several accounts on one browser or one TV, a *Who is watching?* screen, an optional PIN for each, and accounts on more than one server.

</td>
<td valign="top">

**Know before you press Play**

"This device plays it as it is", or "the server will convert it, because the audio format is not supported". Trailers on both apps.

</td>
<td valign="top">

**Modules (optional)**

Retro TV channels made from your own library, Match to choose what to watch together, Seerr to ask for what you do not have, Wrapped, ratings from other sites and a library health report.

</td>
</tr>
<tr>
<td valign="top">

**More about each title**

Scores from IMDb, Rotten Tomatoes, Metacritic and others on the title's page (with the optional modules container and a free key of your own).

</td>
<td valign="top">

**A home page your way**

Pin a collection as a row of its own, put *Continue watching* and *Next up* in one row, show what is on your retro TV channels now, and hide or reorder any row.

</td>
<td valign="top">

**For when something breaks**

A diagnostic report (version, device, a few settings and the latest errors) that you copy or read out. It is made on your device and sent nowhere, with no server address, name or title in it.

</td>
</tr>
</table>

### What each app has

| | **Jellyflix Web** | **Jellyflix TV** |
|---|---|---|
| Home banner, Discover, rows that follow you | ✅ | ✅ |
| Movies, Series, Anime, Music videos, Music, Collections | ✅ | ✅ |
| Books and audiobooks | ✅ reads EPUB, PDF and CBZ; plays audiobooks | ✅ plays audiobooks (books to read are for the web) |
| Live TV: channels, guide, favorites | ✅ | ✅ |
| Filters, A–Z jump, search | ✅ | ✅ |
| A menu on every title (watched, favorite, Watch later, playlists) | ✅ "⋯" | ✅ hold OK |
| Playlists, Watch later, New since your last visit, Coming up | ✅ | ✅ |
| Music, lyrics, queue, sleep timer | ✅ | ✅ |
| Music mixes: mix of the day, radio of an artist, album or song | ✅ | ✅ |
| Music videos played one after the other | ✅ | ✅ (the other videos of the folder) |
| Music videos: folders, repeat the list, play button on the card, mini player | ✅ | — |
| Subtitle search on your server's plugin, collections that play through | ✅ | ✅ |
| Gapless music | ✅ (+ crossfade, colours from the cover) | ✅ (no crossfade) |
| Music equalizer (presets; the web also draws your own curve) and even-volume songs | ✅ | ✅ (presets) |
| Cinema mode, Up next card with a countdown, visualizer | ✅ | — |
| Seek-bar pictures, skip intro / credits, chapters, audio and subtitle tracks | ✅ | ✅ |
| Episodes list in the player, a choice per kind of skippable stretch, converted sound formats | ✅ | ✅ |
| A second subtitle line (another text track at the top) | ✅ | ✅ (not with a styled `.ass` first track) |
| Version / audio / subtitle choice before Play, seek-bar labels | ✅ | — |
| Styled `.ass` subtitles keep their colours, positions and fonts | ✅ (fonts included) | ✅ (colours, places and sizes) |
| Live TV by kind (movies, sports, news…), back to the last channel | ✅ | ✅ |
| Watch together (SyncPlay) | ✅ | ✅ (one title at a time) |
| Like / dislike a title, titles under the posters, what a Continue watching card does | ✅ | ✅ |
| Kids mode with a PIN, search in Settings | ✅ | ✅ |
| Pin collections to Home; Continue watching and Next up in one row | ✅ | ✅ |
| A diagnostic report to paste or read out | ✅ copy it | ✅ on its own screen |
| First-run setup | ✅ | — |
| Voice search | — | ✅ (when the TV has a speech recognizer) |
| Trailers | ✅ opens the trailer's own site | ✅ plays the ones kept on the server, or opens the YouTube app |
| Says before Play if it plays as it is or will be converted, and why | ✅ | ✅ (*Plays as*, and the Info panel while playing) |
| "Continue watching" updates when another device stops | ✅ | ✅ |
| Several accounts, *Who is watching?* and a PIN for each | ✅ | ✅ |
| Accounts on more than one server | ✅ | ✅ |
| Finds your server on the home network | — | ✅ |
| Languages | English, Spanish, Portuguese, French, German | the same five |
| Screensaver with backdrops from your library | — | ✅ |
| Appearance: backgrounds, accents, poster size, home rows, top menu (icons or names, order, hide) | ✅ (+ any colour) | ✅ |
| Back up your look on the server | ✅ | ✅ |
| Your stats, and Playback Reporting data | ✅ | ✅ |
| Sign in with a code (Quick Connect) | ✅ (and approve a code) | ✅ |
| Play on another device | ✅ controls and receives | ✅ receives |
| Plugins page | ✅ run their tasks | ✅ read only |
| Modules: Retro TV channels (watch, guide, back to the last channel) | ✅ (+ set channels up, with a weekly grid editor) | ✅ opens on the last channel |
| Modules: Match with friends | ✅ on your phone or one screen; ends without a winner when nobody agrees | ✅ the screen (QR code, plays the winner), or **couch mode** with one remote |
| Modules: Match, keep the finalists in a playlist when nobody agrees | ✅ | ✅ |
| Modules: Now on Retro TV (a row of Home) | ✅ | ✅ |
| Modules: Seerr (look up and request what the library does not have) | ✅ | ✅ (asks for every season of a series) |
| Modules: ratings from other sites on a title's page | ✅ | ✅ |
| Modules: Wrapped (your year or month, a picture to share) | ✅ | — |
| Modules: Library health (administrators) | ✅ | — |
| **Administration and the title editor** | ✅ | — |
| Settings export and import, subtitle files from your device, installable (PWA) | ✅ | — |
| Plays at the picture's own size, frame-rate matching, Info panel, version picker | — | ✅ |
| Google TV *Continue watching* row, Instant Home | — | ✅ |

## 🧩 Modules (optional)

Extras that live in a small second container, [`jellyflix-modules`](modules/README.md), next to Jellyfin. Run it and a **Modules** button appears on the web and on the TV; leave it out and Jellyflix is exactly what it was: no button, no page, no request.

- **Retro TV.** Channels made from your own library: a marathon of one anime, Saturdays of Marvel, horror at midnight. Nothing is broadcast and nothing runs while nobody watches: a channel is a schedule, and tuning in plays the title that is on, at the right minute, with the normal player. It has a guide, start over, previous and next program, go live and channel up and down. Administrators set channels up on the web (by hand, with rules, one per genre in one click, or a weekly grid with mornings, afternoons, evenings and late nights); everybody watches, on the web and on the TV, and the TV opens on the last channel you watched.
- **Match.** Two or more people, each on their own phone and Jellyfin account, swipe the same films; what everybody liked goes on to the next round until one is left, and it plays on the screen. The TV shows a **QR code** and plays the winner. Filter by genre, decade, length and series, and see at the end how much you agreed. If nobody can agree, it shows the three films that came closest. On the TV there is also a **couch mode**: two to six people share one remote and take turns, with no phones.

  - **Now on Retro TV** is a row of Home (web and TV) with the channels that are on the air now, each a button that tunes in.
  - If nobody agrees, **Save them for another night** keeps the films that came closest in a Jellyfin playlist of yours, which the others of the room can see.
- **Seerr** (off unless you turn it on). Look up movies and series your library does not have and ask for them, as yourself: your own Seerr account's permissions and quota apply. On the web it is also offered from the search of the library ("Search “…” in Seerr"); on the TV it has its own page, with your requests. Needs Seerr 3.3 or later.
- **Ratings** (off unless you give it a key). The scores that IMDb, Rotten Tomatoes, Metacritic, Letterboxd, Trakt and TMDb give a title, shown on its page on the web and on the TV. The key of TMDb or of MDBList (both free) stays in your container, a score is asked once a day per title, and nothing is asked without a key.
- **Wrapped** (off unless you turn it on; web). Your year or month in watching, with a picture to download. Administrators can see everybody together. Jellyfin keeps only the last time you played a title, so a title counts in the period it was last played, and its hours once.
- **Library health** (off unless you turn it on; web, administrators only, read-only). Reads the library and lists what needs a look: no cover, no subtitles in your language, duplicates, missing episodes and files most players would convert (a guess from the codecs).

<table>
<tr>
<td width="50%"><img src="docs/screenshots/web-modules.jpg" alt="Jellyflix Web: the Modules page with Retro TV, Match, Seerr, Wrapped and Library health as cards"><br><sub><b>Modules:</b> each module that the container has turned on is a card; one that waits for setup says what it needs.</sub></td>
<td width="50%"><img src="docs/screenshots/web-wrapped.jpg" alt="Jellyflix Web: Wrapped, a year in watching with hours, top genres, series and movies and titles per month"><br><sub><b>Wrapped:</b> your year or month, with a picture to share.</sub></td>
</tr>
<tr>
<td><img src="docs/screenshots/web-health.jpg" alt="Jellyflix Web: Library health, with titles with no cover, no subtitles in your language and duplicates"><br><sub><b>Library health:</b> what needs a look, one click from the title.</sub></td>
<td><img src="docs/screenshots/web-now-on-tv.jpg" alt="Jellyflix Web: Home with the row Now on Retro TV, six channels and what is on each"><br><sub><b>Now on Retro TV:</b> the channels on the air, a click from tuning in.</sub></td>
</tr>
</table>

Set it up in the [modules README](modules/README.md) (one `docker compose up`), then point the web image at it with `JELLYFLIX_MODULES_URL` or the TV at it in **Settings → Modules**.

## 📡 Play on another device

Start something on one screen, watch it on another. Every movie, episode, album and playlist has a **Play on…** button that lists your devices Jellyfin can control: the TV app, and the web app open on a phone, a tablet or another computer.
Pick one and the title starts there, resuming where you left off, while a small floating remote on the screen you are holding shows what is playing, with a position bar you can drag, previous / next, pause, ±30 s and stop.

- **Phone → TV, web → TV, computer → phone:** send it from wherever you are and control it from there.
- **Hand over what is playing:** the video and music players have **Play on…** too, and the movie or the songs carry on in the other device from the same second.
- **Take it back:** when a device is already playing, the app offers "On *device*: *title*", and its remote has **Play here** to bring it to the screen you are on.
- Nothing is installed or woken up: the app has to be open on the device that receives it. It works through your own Jellyfin server and nothing else.

<p align="center"><img src="docs/screenshots/web-play-on-picker.png" alt="The Play on… list under the home banner, with a computer and the TV app as devices you can send it to" width="62%"></p>

## 🎨 Make it yours

Settings → **Appearance**, in both apps. The choices stay on the device; the whole app follows at once.

- **Six backgrounds:** true black, charcoal, midnight, dusk, pine and cocoa.
- **Accent colours:** eight presets, and on the web any colour you pick. Text on the accent is adjusted automatically so it stays readable, and every preset is tested for WCAG contrast on every background.
- **The top menu:** icons and names, only icons or only names (with both, the names give way to the icons when they do not fit), the order of the buttons and which ones show. Home always stays.
- **Poster size:** compact, comfortable or large; rows and grids fit one more or one fewer column. On the web also the interface size, the space between rows and the banner height.
- **Your Home page:** the banner and every row on or off, in the order you want (Discover, Continue watching, Next up, Watch later, playlists, favorites, New since your last visit, Coming up, Now on Retro TV, the latest movies, collections, the collections you pinned, new series, new anime, new music videos, new books, new music…). Continue watching and Next up can share one row.
- **Take it with you:** back your look up on your own Jellyfin server and load it on another device (a button, nothing automatic); the web app can also export and import all its settings as a file.

<table>
<tr>
<td width="50%"><img src="docs/screenshots/web-appearance.jpg" alt="Web: Settings, Appearance"></td>
<td width="50%"><img src="docs/screenshots/tv-appearance.jpg" alt="TV: Settings, Appearance"></td>
</tr>
<tr>
<td colspan="2"><img src="docs/screenshots/web-home-rows.jpg" alt="Web: Settings, Appearance, the rows of Home with Continue watching and Next up in one row, Now on Retro TV and Pinned collections"><br><sub><b>Your Home:</b> every row on or off and in your order, with <i>Continue watching and Next up</i> in one row if you like.</sub></td>
</tr>
<tr>
<td><img src="docs/screenshots/web-layout.jpg" alt="Web: Settings, Appearance, Layout chosen from drawn cards, and the menu buttons"></td>
<td><img src="docs/screenshots/web-top-menu.jpg" alt="Web: Settings, Appearance, Top menu: show, hide and reorder the buttons at the top"><br><sub><b>Your menu:</b> show, hide and reorder the buttons at the top.</sub></td>
</tr>
</table>

## 👨‍👩‍👧 Accounts for the whole house

One browser or one TV, several people. Each keeps their own account, their own rows, searches and place in every title.

- **Who is watching?** When the app opens with two or more accounts kept, it asks first. Switch later from the header (web) or from Settings.
- **A PIN for each account** (4 to 6 digits) decides who may open it on that device. It is a lock for the sofa, not for the server: what an account may watch is still decided by Jellyfin, and for children the right tool is the age limit in Jellyfin (and Kids mode on the web).
- **Several servers:** each saved account carries its own server, so a family member can keep an account on another Jellyfin.
- On the TV, *Add an account on another server* and the servers found on the home network make it quick; on the web the accounts are kept only when you choose to stay signed in.

<p align="center"><img src="docs/screenshots/web-accounts.jpg" alt="Web: Settings, Accounts on this device, with the switch to ask who is watching, a PIN and the buttons to switch or add an account" width="62%"></p>

## 🛠️ For server administrators

Sign in to Jellyflix Web with an **administrator** account and **Settings → Open administration** appears, plus an **Edit** button on every title. Everything is also in Jellyfin's dashboard; Jellyflix puts the everyday parts one click away from where you watch.

- **Library:** scan one library or all, list **the titles the server could not recognise** (with their path, so you can see what is wrong with the file name), and change **up to 100 titles at once** (mark watched, refresh, replace details, lock, add a tag) after a preview.
- **Title editor:** edit details with a review of what changes, identify a title in the metadata providers, refresh it, change its pictures (from the providers or your own file) and put edited details back from a local history.
- **Accounts:** who is an administrator or disabled, each account's allowances (libraries, playing, converting, parental rating, sessions, downloads, deleting…), new accounts and new passwords.
- **Devices:** who is connected and what they are watching, whether the server converts it and why; send a message, stop a playback, sign a device out, revoke an API key.
- **Server:** version, failed tasks, notices (an update is available, a restart is pending), scheduled tasks you can start or stop, and the activity log.

It is built to be safe: **nothing changes without a review**, destructive actions need you to type a name, the page **refuses anything that would lock you out**, API keys show only their last four characters, and **the server stays the authority**
(an account that is not an administrator is refused by Jellyfin itself, and sees none of this). Details are in [web/README.md](web/README.md#administration).

<p align="center"><img src="docs/screenshots/web-admin.jpg" alt="Web: the administration page, devices connected now" width="70%"></p>

## 🧩 Plugins and integrations

Jellyflix works with a plain Jellyfin and gets better with plugins. It recognises them, shows their state, and (on the web, for administrators) runs their scheduled tasks after telling you what they do.

| Plugin | What you get in Jellyflix |
|---|---|
| **Intro Skipper** (or any segment provider) | Skip intro / recap / credits / preview buttons while you watch; "Find intros" for a season |
| **Lyrics** (for example LrcLib) | Lyrics in the music player, timed ones that follow the song, and "Find timed lyrics" |
| **Open Subtitles** | Shows its state and its "Download missing subtitles" task |
| **TMDb Box Sets** | The collections page: it builds the box sets |
| **Fanart.tv**, **AniList** | Recognised; they work when a title's details are refreshed |
| **Playback Reporting** | **Your stats** gains the real time played, the hours of the day you watch at and your devices, plus its backup and trim tasks |

Playback Reporting is read through its own query route with a few fixed, read-only questions about the signed-in user, and only for administrators; without the plugin the stats page is exactly as before.

## 🌐 Jellyflix Web

A fast, installable web app that talks directly from your browser to your Jellyfin server. Host it on a NAS or a Raspberry Pi and open it from any device in the house.

<table>
<tr>
<td width="50%"><img src="docs/screenshots/web-home.jpg" alt="Web: the home page with a featured banner and Discover cards"><br><sub><b>Home:</b> a banner that mixes movies and series, and Discover something new.</sub></td>
<td width="50%"><img src="docs/screenshots/web-rows.jpg" alt="Web: Continue watching and Next up rows"><br><sub><b>Rows that follow you:</b> Continue watching, Next up, Watch later…</sub></td>
</tr>
<tr>
<td><img src="docs/screenshots/web-movies.jpg" alt="Web: the movies page with a banner, sort and filters"><br><sub><b>Movies:</b> a banner, sort, filters and an A–Z jump.</sub></td>
<td><img src="docs/screenshots/web-details.jpg" alt="Web: a movie's page with synopsis, genres, audio and subtitle choices"><br><sub><b>A title:</b> what Play will give and whether it plays as it is, your rating, trailers and Play on…</sub></td>
</tr>
<tr>
<td><img src="docs/screenshots/web-series.jpg" alt="Web: a series page with its seasons and episodes"><br><sub><b>Series:</b> seasons, episodes, progress and Mark season watched.</sub></td>
<td><img src="docs/screenshots/web-music.jpg" alt="Web: the music page with a mix of the day, radios and albums to jump back into"><br><sub><b>Music:</b> made-for-you mixes, albums, artists, playlists and lyrics.</sub></td>
</tr>
<tr>
<td><img src="docs/screenshots/web-music-player.jpg" alt="Web: the full-screen music player with the cover, the controls, the queue and the sleep timer"><br><sub><b>The player:</b> full screen, with the queue, lyrics and a visualizer.</sub></td>
<td><img src="docs/screenshots/web-accounts.jpg" alt="Web: Settings, Accounts on this device"><br><sub><b>Accounts:</b> switch, add and lock with a PIN.</sub></td>
</tr>
<tr>
<td><img src="docs/screenshots/web-books.jpg" alt="Web: the Books tab with covers, the kind of each book and its year"><br><sub><b>Books:</b> covers, A–Z and filters, like any other library.</sub></td>
<td><img src="docs/screenshots/web-book.jpg" alt="Web: a book's page with its author, format, genres and synopsis, and the Read and Download buttons"><br><sub><b>A book:</b> author, format, synopsis, Read and Download.</sub></td>
</tr>
<tr>
<td><img src="docs/screenshots/web-reader.jpg" alt="Web: the book reader on dark pages with a chapter list, text size and page colours"><br><sub><b>The reader:</b> EPUB, PDF and comics, with your place remembered.</sub></td>
<td><img src="docs/screenshots/web-search.jpg" alt="Web: search results grouped by kind, with the kinds as tabs"><br><sub><b>Search:</b> movies, series, music videos, books and music in one place.</sub></td>
</tr>
<tr>
<td><img src="docs/screenshots/web-anime.jpg" alt="Web: the Anime page with its banner, Continue watching and Next up"><br><sub><b>Anime:</b> its own banner and rows, with the accent you chose.</sub></td>
<td><img src="docs/screenshots/web-livetv.jpg" alt="Web: Live TV with the channels, their quality and notes as small tags"><br><sub><b>Live TV:</b> channels with their quality as tags, a guide and favorites.</sub></td>
</tr>
</table>

<p align="center"><img src="docs/screenshots/web-mobile.jpg" alt="Web on a phone: the home page, and the rows below it, with the menu at the bottom of the screen" width="480"></p>
<p align="center"><sub><b>On a phone:</b> the menu moves to the bottom, the cards grow for a thumb, and it installs as an app.</sub></p>

**Host it with Docker** on a NAS or any always-on machine:

```bash
git clone https://github.com/sebastianvelezg/JellyFlix.git
cd JellyFlix/web
docker compose up -d --build
```

Then open `http://<IP address of that machine>:8080` from any device on your network (`localhost` only works on that same machine). The step-by-step guide, with every method, the two addresses you need to understand,
HTTPS and troubleshooting, is in **[web/README.md](web/README.md#host-it-for-your-devices)**.

## 📺 Jellyflix TV

A native app built for a remote control and a TV seen from the sofa: big targets, predictable focus, a banner you can skim with the D-pad.

<table>
<tr>
<td width="50%"><img src="docs/screenshots/tv-home.jpg" alt="TV: the home screen with a featured banner"><br><sub><b>Home:</b> the banner you skim with the D-pad.</sub></td>
<td width="50%"><img src="docs/screenshots/tv-discover.jpg" alt="TV: Discover something new, with a random movie, series and album"><br><sub><b>Discover:</b> a random movie, a series you never started and an album.</sub></td>
</tr>
<tr>
<td><img src="docs/screenshots/tv-rows.jpg" alt="TV: the Continue watching row with the focus on a card"><br><sub><b>Rows:</b> the focus is always easy to see.</sub></td>
<td><img src="docs/screenshots/tv-movies.jpg" alt="TV: the Movies page with its banner and sort choices"><br><sub><b>Movies:</b> a banner, sort and filters.</sub></td>
</tr>
<tr>
<td><img src="docs/screenshots/tv-detail.jpg" alt="TV: a movie's page with how it will play, its collection and the cast"><br><sub><b>A title:</b> how it will play, a trailer, its collection and the cast.</sub></td>
<td><img src="docs/screenshots/tv-series.jpg" alt="TV: the Series page, a grid of posters"><br><sub><b>Series:</b> a grid of posters, with more loading as you scroll.</sub></td>
</tr>
<tr>
<td><img src="docs/screenshots/tv-music.jpg" alt="TV: the Music page with a random album and albums to jump back into"><br><sub><b>Music:</b> overview, albums, artists, playlists, Mix of the day.</sub></td>
<td><img src="docs/screenshots/tv-livetv.jpg" alt="TV: Live TV with the channels, their quality and notes as tags, and the top bar with icons"><br><sub><b>Live TV:</b> channels, a guide and favorites.</sub></td>
</tr>
<tr>
<td><img src="docs/screenshots/tv-settings.jpg" alt="TV: Settings, Playback: next episode, quality limit and frame-rate matching"><br><sub><b>Settings:</b> playback, subtitles, display, appearance, plugins and account.</sub></td>
<td><img src="docs/screenshots/tv-menu.jpg" alt="TV: Settings, Appearance: choosing the order of the top menu and turning sections off"><br><sub><b>Your menu:</b> the order of the top menu and which sections show.</sub></td>
</tr>
</table>

<sub>Jellyflix TV running on a Google TV emulator against a real Jellyfin server, each picture in a different look. Compatibility and testing notes are in [tv/README.md](tv/README.md#testing-and-compatibility).</sub>

**Install it** by sideloading the APK (adb over Wi-Fi, a USB stick or the Downloader app). **[tv/README.md](tv/README.md#install-it-on-your-tv)** walks through the whole process: getting the APK (download it or build it), putting it on the TV, signing it with your own key and the first sign-in.

## 🚀 Get started

You need a **Jellyfin server** (10.10 or newer; developed against 12.x) and a normal Jellyfin user. No API key and no administrator account (only the administration tools and the Playback Reporting data need one; the optional modules container asks for a key for a Match on phones).

> **One thing to know:** Jellyflix asks for your **Jellyfin server's address** as the device reaches it: the IP address (or domain name) of the machine that runs Jellyfin, such as `http://192.168.x.x:8096`.
> Never `localhost`: that always means the device you are holding. The hosting guide explains this in detail.

| I want to… | Do this |
|---|---|
| Host the web app on my NAS or home server | [web/README.md → Host it](web/README.md#host-it-for-your-devices): Docker Compose, a ready-made image, NAS apps, Node, any web server |
| Put the TV app on my TV | [tv/README.md → Install it on your TV](tv/README.md#install-it-on-your-tv) |
| Work on the code | [CONTRIBUTING.md](CONTRIBUTING.md): `cd web && npm install && npm run dev` runs the development server for the web app |

Prebuilt downloads (a web bundle, a Docker image and a TV APK) are attached to each [GitHub release](https://github.com/sebastianvelezg/JellyFlix/releases).

### Compatibility

| | Developed on | Expected to work |
|---|---|---|
| **Jellyfin server** | 12.x | 10.10 and newer |
| **Web browsers** | Chrome | Edge, Firefox, Safari |
| **TV** | Google TV (Android 16, API 36) on an emulator | Android TV and Google TV, Android 9 and newer |

## 🔒 Privacy and principles

These are rules of the project, not just how it behaves today. A contribution that breaks one will not be merged.

- **Talks only to servers you run.** Your Jellyfin server and, if you choose to install it, your own [modules container](modules/README.md). No analytics, no crash reporting, no ads, no third-party calls unless *you* turn on something that needs one. Today those are three, all optional: the ratings module asks TMDb or MDBList for scores (with your own key, kept in the container), the Seerr module talks to your own Seerr, and Seerr's search pictures come from TMDb's picture server (so it sees the address of the device that shows them).
- **No credentials or server addresses in the source.** Your password is sent once to your server and never stored; only a revocable session token is kept.
- **No backend of ours.** The web app is static files and the TV app is a single APK. There is nothing to sign up for.
- **Your server does the heavy lifting.** The apps never transcode.
- **Both apps stay equivalent**, and every text exists in English, Spanish, Portuguese, French and German on both of them.

## ❓ FAQ

<details>
<summary><b>Is it affiliated with Jellyfin?</b></summary>

No. Jellyflix is an independent client. "Jellyfin" is the name of the media server it connects to.
</details>

<details>
<summary><b>Does it need an admin account or an API key?</b></summary>

No. A normal Jellyfin user is enough. An administrator additionally gets the administration tools, the plugins page, the Playback Reporting data and, with the modules container, Library health and the household view of Wrapped. Match for phones needs the container to have an API key; nothing else requires one.
</details>

<details>
<summary><b>Can I use it outside my home network?</b></summary>

Yes, as far as your Jellyfin server can be reached from there. If you serve the web app over HTTPS, your Jellyfin must also be HTTPS (browsers block mixed content). See [the hosting guide](web/README.md#https-cors-and-reverse-proxies). Expose your server to the internet only if you understand the risks.
</details>

<details>
<summary><b>Is my password safe?</b></summary>

It is sent only to your own server while signing in and never stored. After that the app keeps a revocable session token (you can revoke it from the Jellyfin dashboard). Both apps can sign in with Quick Connect so you never type a password. Details are in [SECURITY.md](SECURITY.md).
</details>

<details>
<summary><b>Can the administration tools break my server?</b></summary>

They can change it, as Jellyfin's own dashboard can, so every change shows a review first and the dangerous ones ask you to type a name. They refuse to lock you out, and they leave out the riskiest actions on purpose (restarting the server, installing plugins, deleting accounts). Try them first against the mock server (`npm run mock`).
</details>

<details>
<summary><b>Why does a video "convert" or stutter?</b></summary>

When a file's format is not playable by the device, Jellyfin converts it on the fly. That work is done by your server, not by Jellyflix. The TV app's Info panel (press INFO while playing) and the web player's playback details tell you why it was converted, and the settings let you cap the quality or refuse conversion.
</details>

<details>
<summary><b>Can I read books with it?</b></summary>

On the web app, yes: EPUB, PDF and comic archives (CBZ) open in its own reader, which keeps your place in this browser. Audiobooks play in the music player on both apps. The TV app does not show books to read; it says so and points to the web app or a phone. Other formats (Mobi, RAR comics) can be downloaded. Your account has to be allowed to download files.
</details>

<details>
<summary><b>Can several people share one TV or one browser?</b></summary>

Yes. Each person keeps their own account (on the TV up to eight, on the web up to six), the app asks who is watching when it opens, and each account can have a PIN. The PIN only guards opening the account on that device; the server still decides what the account may watch.
</details>

<details>
<summary><b>Is it on the Play Store / App Store?</b></summary>

Not at the moment. The TV app is installed by sideloading and the web app is hosted by you.
</details>

<details>
<summary><b>Does it work with Plex, Emby or Kodi?</b></summary>

No, only Jellyfin.
</details>

## 🛣️ What could come next

Jellyflix is complete for daily use. Ideas, in no particular order, and where a contribution would help most:

- **Modules:** Wrapped and Library health on the TV, an exact Wrapped for those who run the Playback Reporting plugin, and a "YouTube without YouTube" module; see the [module plan](docs/MODULES-PLAN.md).
- **Playback:** casting to Chromecast and AirPlay from the web, recording and timers for live TV.
- **Books:** a reader for the TV app, Mobi and RAR comics.
- **Reach:** a mobile app with downloads, Fire TV, a public demo of the web app.
- **Quality:** a mock server the TV app can use, and testing on more physical TVs (HDR, 4K and frame-rate switching vary a lot between models).

What each release did and what is left is written down in the plans: [2.0](docs/PLAN-2.0.md), [2.1](docs/PLAN-2.1.md) and [2.2](docs/PLAN-2.2.md).

Have an idea? [Open an issue](https://github.com/sebastianvelezg/JellyFlix/issues/new/choose).

## 🤝 Contributing

Issues, translations and pull requests are welcome, from a typo to a feature. Start with [CONTRIBUTING.md](CONTRIBUTING.md): it covers the setup, the tests, the project rules and how to add a language.
By taking part you agree to the [Code of Conduct](CODE_OF_CONDUCT.md). Found a vulnerability? See [SECURITY.md](SECURITY.md).

Reports from different servers, libraries, browsers and TVs are very welcome. If something breaks for you, please open an issue.

## 📚 Documentation

| | |
|---|---|
| [web/README.md](web/README.md) | Jellyflix Web: every feature, hosting step by step, the security model, administration, plugins, architecture and testing |
| [tv/README.md](tv/README.md) | Jellyflix TV: every feature, the remote control, installing it on a TV, how it is built, testing and compatibility |
| [CONTRIBUTING.md](CONTRIBUTING.md) | Setup, tests, the rules of the project, adding a language |
| [modules/README.md](modules/README.md) | The optional modules container (Retro TV, Match, Seerr, Ratings, Library health, Wrapped): how to run it, its settings and how Jellyflix finds it |
| [docs/](docs/) | The plans and audits of each release, the module guides ([Retro TV](docs/MODULE-CHANNELS.md), [Seerr](docs/MODULE-SEERR.md)) and the roadmap |
| [CHANGELOG.md](CHANGELOG.md) | What changed in each version |

Project files: [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) · [SECURITY.md](SECURITY.md) · [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) · [LICENSE](LICENSE)

## 🗂️ Repository layout

```
JellyFlix/
├── web/        Jellyflix Web: React + TypeScript + Vite, Dockerfile, tests (Vitest, Playwright) and a mock Jellyfin server
├── tv/         Jellyflix TV: Kotlin + Jetpack Compose for TV + Media3, JVM unit tests
├── modules/    The optional modules container (Retro TV, Match, Seerr, Ratings, Library health, Wrapped): Node 24, no dependencies, SQLite, tests
├── docs/       The screenshots used by the READMEs, the plans and audits of each release, and the module guides
├── branding/   Logo, wordmark and the scripts that make every icon and the README images
└── .github/    CI, the release workflow, issue and pull request templates
```

The two apps share no code (one is TypeScript, the other Kotlin); they share a design, a set of rules and the way they talk to Jellyfin.

## 🙏 Acknowledgements

Jellyflix exists because of [Jellyfin](https://jellyfin.org) and its official SDKs. Thanks also to the open-source libraries listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## 📜 Disclaimer

The posters, covers, artwork, titles and every other piece of media that appear in the screenshots belong to their respective owners. They come from the author's own Jellyfin library and are shown only to illustrate how the apps look.

- **Jellyflix does not host, store, distribute or provide any media.** It is a client: it shows what *your* Jellyfin server already has, and it plays it from there. It contains no content, no catalogue and no link to any source of content.
- **The pictures are samples, not a recommendation.** Nothing in them is offered, shared or endorsed by the project.
- **You are responsible for what is on your server** and for having the right to use it where you live.
- Jellyfin and every other name, brand or logo mentioned are the property of their owners. Jellyflix is independent and has no affiliation with them.

If you are a rights holder and something in a picture should not be there, [open an issue](https://github.com/sebastianvelezg/JellyFlix/issues/new/choose) and it will be replaced.

## 📄 License

The code is released under the [MIT License](LICENSE), copyright © 2026 Sebastian Velez and the Jellyflix contributors. Third-party libraries keep their own licenses, listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

The **Jellyflix name, logo and wordmark** (in [`branding/`](branding/)) identify this project only and are **not** covered by the MIT license; see [branding/README.md](branding/README.md). You are free to fork and change the code,
but a fork must use its own name and logo and must not present itself as Jellyflix.

Jellyflix is an independent project. It is **not affiliated with, endorsed by or sponsored by the Jellyfin project**.

<div align="center">
<sub>Made with care for people who run their own media server.</sub>
</div>
