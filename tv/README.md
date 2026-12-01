# Jellyflix TV

A native Android TV / Google TV client for your own Jellyfin server. Kotlin, Jetpack Compose for TV, Media3 (ExoPlayer) and the official Jellyfin Kotlin SDK. It talks only to the server you type in: no analytics, no other network calls,
and no addresses or credentials in the source (the session is kept in the app's private storage on the device, its token sealed with a key from the Android key store).

It is the sibling of the web client in [`../web`](../web/README.md) and follows the same look and the same rules: the same sections in the same order, the same themes and the same five languages.
What differs is how it is used: everything is built for a remote control and a TV seen from the sofa.

<p align="center">
  <img src="../docs/screenshots/tv-home.jpg" alt="Jellyflix TV, the home screen" width="49%">
  <img src="../docs/screenshots/tv-rows.jpg" alt="Jellyflix TV, a row of recommendations" width="49%">
</p>

**On this page:** [Features](#features) · [Remote control](#remote-control) · [Install it on your TV](#install-it-on-your-tv) · [Build and run](#build-and-run-development) · [How it is built](#how-it-is-built) · [Testing and compatibility](#testing-and-compatibility)

## Features

### Sign in
- **Sign in with a code (Quick Connect)** or with server address, user and password; the session and the last address are remembered. The screen shows a large six-digit code; you type it in Jellyfin on a phone or computer
  (user menu, Quick Connect, or the web client's Settings → Devices) and the TV signs in by itself, so nothing is typed with the remote. The server needs Quick Connect on (Dashboard → General).
- **Several accounts on one TV.** Add the other people of the house (password or Quick Connect) and a *Who's watching?* screen opens at the start. Each account has its own Home, libraries, history, look and optional **PIN** (4 to 6 digits, kept only as a salted hash; after five wrong tries in a row the next try waits 30 seconds, doubling up to fifteen minutes; the wait cannot be ended by changing the TV's date). The PIN guards opening the account from this TV; what the account may watch is still decided by Jellyfin. Switching stops the video or music of the account in use.
- **A QR code beside the Quick Connect code.** Scanning it opens a page of the web app that asks, with the code in front of you, whether to let that TV sign in as you. The QR holds only the web app's address and the six digits.
- A rejected token (revoked from the Jellyfin dashboard) returns to the sign-in screen with a message; a network failure shows a message instead of closing the app.
- The tabs depend on the libraries the account has: Home, Movies, Series, Anime, Music videos, Books, Live TV, Music, Collections, Search, Settings. Appearance → Top menu changes their order and turns some off (Home stays; Search and Settings always stay at the right end), and Appearance → Menu buttons shows icons and names, only icons or only names. The bar scrolls with the remote, so Settings is always reachable.

### Home and discovery
- A rotating **banner** (the newest titles plus random picks, movies and series in turns, ten seconds each, paused while the remote is on it, the next picture loaded ahead), then **Discover something new** (a random movie, a series you never started,
  a random album, each with Play / Details / a refresh button), Continue watching, Next up, **Watch later**, your **playlists** and **favorites**, **New since your last visit**, **Coming up** (episodes about to air, with "Today", "Tomorrow" or the date),
  Latest movies, Collections, New series, New anime and **Because you watched X** and **Because you liked X** (several rows, each from a different title). Each row is left out when it would be empty. Back from a title lands on the poster you left.
- **Movies, Series and Anime** open with a banner of their newest titles, then the sort and filter choices and the poster grid, as one page. **Music** opens with a wide random album. Every page starts clear of the top bar, so a focused button is never cut by it.
- **Search** across movies, series, collections, albums and artists, by typing or, on a TV that has a speech recognizer, by voice.
- **Kids mode** (Settings > Account): the account shows nothing above a chosen age rating (read from the server's list; a title without a rating is hidden), and a PIN is needed to turn it off. It guards this TV; for full protection also set the account's highest rating in Jellyfin.
- **Watch together** (SyncPlay): *Watch together* on a title makes a group on your server or joins one that a browser or another TV made; *Play this for the group* starts it for everybody, all TVs wait for each other and start at the same moment, and pause, play and seek on one go to the group. One title at a time.
- **Second subtitle:** *Second subtitle* in the audio and subtitles panel (text subtitles; not with a styled `.ass`) draws another track at the top of the picture; the language is remembered for each series.
- **Home:** *Pin to home* on a collection's page (up to six) and *Continue watching and Next up in one row* (Settings > Appearance). With the modules container, a row **Now on Retro TV** shows the channels on the air now, each a button that tunes in.
- **Diagnostic info** (Settings > Account): a report on its own screen to read out or type where you ask for help; made on the TV, sent nowhere, with no server address, account name, token or title.
- **Opens faster:** the app carries a baseline profile (compiled ahead of time at install, also when sideloaded), measured with `tools/measure-tv-start.sh`.
- **Search in Settings:** a *Search* button in the row of tabs finds a setting by name and opens its tab.

<p align="center">
  <img src="../docs/screenshots/tv-discover.jpg" alt="Discover something new: a random movie, series and album" width="49%">
  <img src="../docs/screenshots/tv-movies.jpg" alt="The Movies page with its banner and sort choices" width="49%">
</p>

### Music videos, books and Live TV
- **Music videos**: a tab with wide cards (the artist under the title), a title page, the usual player, search, a "New music videos" row on Home and a place in Continue watching. A video played on its own goes on with the other videos of its folder when it ends (with autoplay on). Browsing by folder, repeating the list and the mini player are for the web app.
- **Books**: a tab with books and audiobooks. **Audiobooks** play in the music player from where they were left. Books to read are not shown on the TV: choosing one says so and points to the web app or a phone.
- **Live TV**: your channels with what is on each (quality and notes of the name as small tags), "now and next", a guide view, and favorites. Watching a channel opens the stream your server provides: no seek bar, OK shows the controls, up and down (or the remote's channel keys) change channel, and a channel the server cannot play shows a message. Recording and timers are not built. The channels can be narrowed to Movies, Series, Sports, News, Kids or Favorites, the player says which channel up and down lead to, and a *Last watched* button goes back to the channel you left.

### Your libraries
- **Movies, Series, Anime, Collections**: poster grids (six across at 1080p), sort by recently added, name, year or rating, more titles loading as you scroll. A long title scrolls by itself while its poster has the remote.
  In A–Z order a row of letters (#, A–Z) lets you jump to the first title that starts with one.
- **Filters** (the Filters button): watched or not, favorites only, genre, decade, minimum rating, age rating and 4K, all chosen from lists, applied with "Show results" and counted on the button.
- **A menu on every title** (movies, series, episodes): hold OK on a poster or a still and choose Open, Start over, mark as watched, add to or remove from favorites, Watch later, or add to one of your playlists (or a new one). What you choose shows at once.
- **Title pages**: artwork, year, runtime, rating, genres, overview, Play / Resume (with the time) / Start over, watched and favorite toggles, and the cast (choosing someone lists what else they are in).
  A line says what **Play** will give ("1080p HEVC · Spanish · AC3 · Stereo · 3 subtitle tracks"), and a movie in a collection has a **Part of the collection** button. A series has its seasons and episodes and plays the next unwatched one.
  A title with several files (1080p and 4K merged in Jellyfin) shows a **Version** row.
- **Playlists and Watch later** live on the server, so the web app sees them too. A playlist opens as a page: Play all (it goes on to the next title when each ends) and, holding OK on a title, remove, move earlier or later, or play from here.

<p align="center">
  <img src="../docs/screenshots/tv-detail.jpg" alt="A movie's page: Plays as, the collection and the cast" width="49%">
  <img src="../docs/screenshots/tv-series.jpg" alt="The Series page" width="49%">
</p>

### Playback
- **ExoPlayer** with own controls. The server is asked how to play each title for this TV: it direct-plays what the TV can decode and converts the rest to H.264 + AAC over HLS (also the fallback when the audio cannot be decoded or the player fails).
- **Plays at the picture's own size.** At start the app asks the TV what it can do (which video decoders it has and the largest picture each takes, 10-bit, the HDR kinds the screen shows, which audio it can decode or pass through HDMI)
  and tells the server. A 4K file is sent as 4K and a 1080p file as 1080p; only what the TV cannot decode is converted.
- **Audio and subtitles menu** (text subtitles as separate files, image ones burned in by the server; **Search online…** asks your server's subtitle plugin (Open Subtitles and the like) in a language you pick, lists what it found and saves the chosen one on the server and switches it on), **skip intro / recap / credits / preview** when the server has segments (Intro Skipper or another provider), a **Next episode** button in the last 25 seconds and autoplay. **The audio and subtitle language you pick is remembered for the whole series** (Japanese audio with English subtitles, or no subtitles at all), so the next episode starts the same way; it is kept on the TV only and forgotten on sign out.
- **Chapters**: a gap in the progress bar marks each one, the current chapter's name shows above it, a Chapters button lists them and the remote's next / previous keys go chapter by chapter.
- **Pictures on the seek bar** (trickplay) when the server has made them. Nothing is asked until the bar first shows, then only the one sheet that holds the picture is downloaded.
- **Info panel** (the Info button or the remote's Info key): how the title is played (as it is, or converted, with the picture copied or re-encoded and **why**), the file's container and bitrate, video, audio, what the player is decoding right now with dropped frames, and what the screen is doing.
- **Frame-rate matching**: "seamless only" asks the screen for the video's rate when that does not blink; "always" also switches the screen to the mode that suits the video (24 Hz for a film) and puts it back after.
- **Leaving the app pauses the video.** Home, another app or the TV going to sleep pause it and tell Jellyfin where it was; it does not resume by itself. If a converted stream breaks (a Wi-Fi hiccup) the player asks for it again twice before closing with a message.
- **Are you still watching?** After 2, 3, 4, 6 or 8 titles in a row that began by themselves (never by default; Settings, Playback), the next one waits for your answer and playback stops if nobody answers in a minute. A **sleep timer** (15 to 120 minutes, or at the end of the episode) is in the player's buttons.
- **Hide from Continue watching / Next up.** The long-press menu of a card hides a title from *Continue watching* or a series from *Next up* (kept for each account on this TV; *Undo* at once, *Restore* in Settings). Jellyfin has no way to hide them, so nothing you have watched changes.
- **The system knows what plays:** a media session for video and music, so the assistant's voice commands and Bluetooth or HDMI-CEC remotes reach the player while the app is open.
- Position and watched state go back to Jellyfin. Errors are shown in plain words; a spinner shows while a video is being prepared and while it buffers.

### Music
- Overview (random album, shuffle all songs, jump back in, new albums, albums to try), all albums, artists and playlists; album, artist and playlist pages.
- **Mix of the day** (a few of your favourites, the radios of three of them and a few surprises; the same all day while the app is open) and a **Radio** button on album and artist pages, from your server's instant mix. Songs follow each other without a gap (crossfade, the visualizer and the cover colours are for the web app).
- A **now-playing bar** on every screen while music is queued, and a **full-screen player** with three faces chosen with three buttons along the bottom right: the cover and controls alone, the same with the **queue** beside them
  (with a **Reorder** mode: OK lifts a song, Up and Down move it, OK drops it), or the **lyrics** filling the screen. The **sleep timer** steps through off, 15, 30, 45, 60 minutes and "after this song".
- **Lyrics**: from the song's tags or a lyrics plugin such as LrcLib. Timed lyrics are large and centred and follow the music (press OK, then Up and Down choose a line and OK jumps the song there); lyrics without times scroll and offer
  **Find timed lyrics** (it asks the server's lyrics plugin and saves the result on the server; only an administrator may).
- Media keys on the remote work, and playing a video pauses the music. What is played is reported to Jellyfin.

<p align="center"><img src="../docs/screenshots/tv-music.jpg" alt="The Music page" width="70%"></p>

### Screensaver and catch-up with the web app
- **Screensaver** (Settings → Display, off by default): after 2 to 15 minutes without a key it shows backdrops from your library (movies, series or both, up to a highest age rating), drifting slowly; any key brings the app back and it never starts while a video plays. It is drawn by the app itself, not by Android's screensaver setting.
- *Titles under posters* can be turned off, *Next up* can look back only so far, the title page has *I like it* and *Not for me*, and an **Episodes** button in the player lists the series. Skippable stretches (intro, recap, credits, preview) each have their own choice, and a list of sound formats the server should convert (AC-3, E-AC-3, DTS, TrueHD, FLAC).

### Appearance
Settings → Appearance (the choices stay on the TV):
- The web client's six **backgrounds** (true black, charcoal, midnight, dusk, pine, cocoa) and eight **accent colours**, used at once on every screen. Every pair is tested for contrast; there is no free colour, because nobody types a hex code with a remote.
  The chosen background is also behind the window, so a dark blue app does not start with a black flash.
- **Poster size** (compact, comfortable, large): rows and grids fit one more or one fewer column.
- **Home**: the banner on or off, and every row on or off and moved up or down (the focus goes with the row), with a button that restores the order.
- **Back up the look on the server**: *Save to the server* writes the look into your own Jellyfin user's display preferences and *Load from the server* reads it back, so another TV or the web app can use it. Only when you press a button;
  it holds these choices only (never your account or server address) and keeps whatever else the saved file has. The file is the web client's own format, so a look saved there loads here and the other way round.

<p align="center"><img src="../docs/screenshots/tv-appearance.jpg" alt="Settings, Appearance: backgrounds, accent colours and poster size" width="70%"></p>

### Stats and plugins
- **Your stats** (Settings → Account → Your stats): hours watched, movies and episodes, the last twelve months as bars, the most watched genres and what you watched more than once (choose one to open it). It is worked out on the TV from what the server already knows,
  reads at most the latest 1,500 movies and 2,500 episodes (it says so when cut) and sends nothing anywhere.
- **Playback Reporting in the stats**: when the server has the plugin and the account is an administrator, Your stats ends with a card of what it recorded: the real time played in 12 months, the plays, the share played as it is, the hours of the day you
  watch at and your devices. The app asks the plugin a few fixed read-only questions about the signed-in user; nothing is shown without the plugin.
- **Plugins** (Settings → Plugins, read only, administrators): which of Intro Skipper, Lyrics, Open Subtitles, TMDb Box Sets, Fanart.tv, AniList and Playback Reporting the server has, their version and state, and their tasks with progress and last result.
  Tasks are started from the web client.

### Other devices and Google TV
- **Play on the TV from another device**: while the app is open the TV shows up in Jellyfin's "Play on" list. From the web client you can start a title here and pause, resume, seek and stop it; songs, albums and playlists sent from another device
  start the music player (everything sent becomes the queue). The server only knows the TV while the app is open.
- **Continue watching on the Google TV home screen**: what you were watching and the next episodes appear in the TV's own row (written to the TV's local database, nothing is sent anywhere); choosing a card opens the app and plays it.
- **Instant Home**: the main page is saved on the TV when it settles and drawn straight away the next time the app opens, while the server answers and replaces it. The file holds titles and picture addresses only (no token or password), belongs to one user on one server and is deleted on sign out.

### Modules (optional)
With the optional `jellyflix-modules` container running (see [`modules/`](../modules/README.md)) a **Modules** button appears in the top bar; without it the app asks for nothing and shows nothing. Set it up in **Settings > Modules**: the container's address (for example `http://192.168.1.10:8097`) and the web app's address (so the QR code of a Match opens it on a phone); both have a "use the suggested one" button built from the server's address.
- **Finding the server**: the sign-in screen asks the home network which Jellyfin servers are there (a UDP broadcast on port 7359, the way Jellyfin's own apps do) and offers them, so no address has to be typed. Not every router passes broadcasts; typing the address always works. Several servers: *Add an account on another server* in "Who is watching?".
- **Trailers**: the *Trailer* button on a title page plays a trailer kept on the server in the player; one the server only lists as a YouTube link opens in the YouTube app when the TV has it.
- **Languages**: English, Spanish, Portuguese, French and German, following the language of the TV.
- **Retro TV**: channels made from your library, shown as a grid of what is on now and as a guide. Tuning in plays the title that is on, at the right minute. The player shows one glass panel with what is on, start over, previous / next program, go live, channel up/down (the remote's CH keys and Up / Down also change channel) and the guide of the channel over the picture; a card says what is on and next when the program changes, and the next one is prepared before the current one ends. Channels are made on the web app (administrators only). Opening the channels tunes the last one watched (a switch beside the guide turns that off), and a *Last watched* button goes back to it.
- **Match**: the TV is the screen only. It needs the Jellyfin API key in the modules container (that is how the container knows what each person may watch); without it the TV shows the container's message. It creates the room, shows a QR code and the people who joined, and when the host starts, everybody swipes on their phone; the TV shows the rounds and plays the winner. **Couch mode** (*Who is playing*: 2 to 6 on this sofa) needs no phones: each person takes a turn with the one remote and the TV asks to pass it on. A Match nobody can settle ends with the three films that came closest, each one ready to play, and *Save them for another night* keeps them in a Jellyfin playlist of yours.
- **Seerr** (when the container has it on and Seerr answers): a card in Modules to look up a movie or series, see where it stands and ask for it with your own Seerr account (every season of a series; choosing seasons is on the web app), and to read your requests. The pictures come from TMDb's picture server.
- **Ratings** (when the container has the ratings module and a key): a line under a movie's or series' facts with the scores of IMDb, Rotten Tomatoes, Metacritic and others.
- **Wrapped and Library health** are on the web app only for now.

### Settings
In tabs (left and right move between the tabs, down goes into the open one):

| Tab | What is in it |
|---|---|
| **Playback** | play the next episode automatically (on), skip intros / recaps / credits automatically (off), **maximum quality** (no limit, 40, 20, 10 or 4 Mbps), **only play files as they are** (the server never converts; a title the TV cannot play as it is does not start and says why), **match the screen to the video's frame rate** |
| **Subtitles** | size, colour (white, yellow, cyan), background (shadow, box, none) and position, with a sample line; a switch to keep the own style of `.ass` subtitles (colours, places and sizes, on by default; the choices above then do not apply to those tracks) |
| **Modules** | address of the optional modules container and of the web app, with a check that says what it found |
| **Display** | text size (normal, large, larger) and **screen margin** for TVs that cut off the edges of the picture (everything except the video stays inside it), and what this TV plays |
| **Appearance** | see above |
| **Plugins** | see above |
| **Account** | who is signed in, the other accounts of this TV (add, remove, PIN), *Sync preferences* (optional: theme, menu, Home rows and a few playback choices the same as on the web app), the titles you hid, Your stats, clear the picture cache, sign out (asks twice) |

<p align="center"><img src="../docs/screenshots/tv-settings.jpg" alt="Settings, Playback" width="70%"></p>

English, Spanish, Portuguese, French and German, following the TV's language (a test checks that every text exists in all five, with the same placeholders).

## Remote control

| Where | Key | What it does |
|---|---|---|
| Any screen | Back | Closes the page, then goes to Home, then leaves the app |
| Top bar | Down | Always lands on the section's first control (banner Play, sort choices, search box…) |
| A title | hold OK | Opens its menu |
| Video, controls hidden | OK / Play-Pause | Pause and show the controls |
| Video | Left / Right | Skip 10 s; held down it grows to 30 s and then 60 s |
| Video | Up / Down / Menu | Show the controls (on a Retro TV channel, Up / Down and the CH keys change channel) |
| Video, "Skip" or "Next episode" showing | OK | Presses it |
| Music (outside a video) | Play / Pause / Next / Previous / Stop | Drive the music |

## Install it on your TV

Jellyflix TV is installed by *sideloading* the APK, which works on Google TV (including TVs from TCL, Sony, Philips and others), Android TV, Chromecast with Google TV and Nvidia Shield, on Android 9 or newer.
You will need your **Jellyfin server's address as the TV reaches it**, such as `http://192.168.x.x:8096`: never `localhost`, which on the TV would mean the TV itself. Nothing about your server is inside the APK.

### 1. Get the APK

**Download it:** the [Releases page](https://github.com/sebastianvelezg/JellyFlix/releases) has `jellyflix-tv-<version>.apk`.

**Or build it yourself:** you need [Android Studio](https://developer.android.com/studio) (it brings Java and the Android SDK) and the project files. Open the `tv` folder in Android Studio and let *Gradle sync* finish once (it writes `tv/local.properties`).
Then, in a terminal inside `tv`:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"    # Windows; Linux and macOS: a JDK 17+ in JAVA_HOME
.\gradlew.bat assembleRelease                                     # ./gradlew assembleRelease elsewhere
```

The file is `app/build/outputs/apk/release/app-release.apk` (about 7 MB).

**Your own signing key (do this once, before the first install on your TV).** Android only lets an app update itself if the new APK is signed with the same key as the installed one. Without setup the release build is signed with a shared *debug* key, fine for trying it
but not for something you keep. Make your own key once and keep the file safe (back it up: if you lose it you must uninstall the app to install a build signed with another key):

```bash
keytool -genkeypair -v -keystore jellyflix.jks -alias jellyflix -keyalg RSA -keysize 2048 -validity 10000
```

Move `jellyflix.jks` into the `tv` folder and create `keystore.properties` next to it:

```properties
storeFile=jellyflix.jks
storePassword=the password you typed
keyAlias=jellyflix
keyPassword=the password you typed
```

`*.jks` and `keystore.properties` are ignored by the project's `.gitignore`. **Never share them or commit them.** From then on `assembleRelease` signs with your key.

### 2. Put it on the TV

First turn on developer options: **Settings → System → About → Android TV OS build** (or "Build"), press OK **7 times**; then **Settings → System → Developer options** and turn on **USB debugging** (and **Wireless debugging** if offered).
Find the TV's address under **Settings → Network & Internet** and keep the TV on the same network as your computer.

**adb over Wi-Fi (recommended).** `adb` is part of Android's *platform-tools* (Android Studio installs it under `Sdk/platform-tools`).

```powershell
adb pair <TV address>:<pairing port>          # only with Wireless debugging: enter the code the TV shows
adb connect <TV address>:<port>               # the Wireless debugging port, or 5555 with plain USB debugging
adb devices                                   # the TV must be listed as "device", not "unauthorized"
adb install -r <path to the APK file>
```

Accept the "Allow USB debugging?" prompt on the TV (tick *Always allow*). `Success` means it is installed, and **Jellyflix** appears in the apps row. `-r` keeps your data when updating.

**A USB stick.** Copy the APK to a FAT32 or exFAT stick, plug it into the TV, open it with a file manager app, allow installing from that source when asked, and press **Install**.

**The Downloader app** (no computer at the TV). Install *Downloader* from the TV's store and allow it to install unknown apps. Serve the APK from your own network (for example `python -m http.server 8000` in the folder that holds it),
then enter `http://<your computer's address>:8000/<the APK file name>` in Downloader.

### 3. First start, updating, removing

1. Open **Jellyflix**, enter the server address (the one your TV reaches), and choose **Sign in with a code** (type the six digits in Jellyfin on your phone: user menu → Quick Connect) or type the user and password.
2. Settings lets you change the subtitle look, the maximum quality, the text size, the screen margin and the appearance.
3. **Update** by building or downloading the new APK and running the same `adb install -r …`. Because it keeps the same signing key, your login and settings stay.
4. **Remove** it from TV Settings → Apps → Jellyflix → Uninstall, or `adb uninstall app.jellyflix.tv`.

| Symptom | Fix |
|---|---|
| `adb connect` fails or times out | The TV and the computer are on different networks, USB debugging is off, or the TV went to sleep. Wake it and retry; some TVs need the port shown on the Wireless debugging screen. |
| `adb devices` shows `unauthorized` | Accept the prompt on the TV; if it never appears: Developer options → *Revoke USB debugging authorizations*, then connect again. |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | The installed copy is signed with another key (for example the debug key before you made your own): `adb uninstall app.jellyflix.tv` once, then install. |
| `INSTALL_FAILED_VERSION_DOWNGRADE` | The TV has a newer version: use `adb install -r -d …` or uninstall first. |
| The app is not in the apps row | Wait a minute and restart the home screen, or Settings → Apps → See all apps → Jellyflix → Open. |
| Cannot sign in | Use the server's IP address, not `localhost`, and check the TV can reach it. |
| Black picture or no sound for some titles | Lower **Settings → Playback → Maximum quality**; the server converts what the TV cannot decode. |

## Build and run (development)

1. Android Studio → **Open** → the `tv` folder. Let Gradle sync finish.
2. Create a TV emulator once: **Device Manager → Create Virtual Device → TV → Google TV (1080p)**, and download a system image when asked.
3. Pick the device in the toolbar and press **Run**.
4. In the emulator use the arrow keys, Enter (OK) and Esc (Back). The server address is the one your computer uses to reach Jellyfin. Do not use `localhost`: inside the emulator that is the emulator itself (the host machine is `10.0.2.2`).

From a terminal:

```powershell
.\gradlew.bat testDebugUnitTest    # the JVM unit tests
.\gradlew.bat assembleDebug        # app\build\outputs\apk\debug\app-debug.apk (about 49 MB, for development)
.\gradlew.bat assembleRelease      # app\build\outputs\apk\release\app-release.apk (about 7 MB, shrunk with R8)
```

The release build is the one to judge speed by. It is signed with the debug key unless you made your own (see above). It is not a store build.

## How it is built

Stack: Kotlin, Jetpack Compose for TV (`androidx.tv:tv-material`), Media3 / ExoPlayer, Coil, the Jellyfin Kotlin SDK; `minSdk` 28.

- `data/` – `JellyfinRepository` (all SDK calls, mapped to plain `MediaItem`, `Album`, `PlaybackPlan`…), the models, and the **pure, unit-tested rules**: the banner line-up, settings, stream info and the rule that picks a screen mode for a frame rate,
  filters, playlists and Watch later, the visit window, the upcoming dates and the stats (`Insights.kt`), the look and its contrast maths (`Appearance.kt`, `AppearanceBackup.kt`), the Playback Reporting queries (`PlayHistory.kt`), trickplay, lyrics, the sleep timer, plugins.
  `TvCapabilities.kt` asks the TV's decoders, screen and audio output what they can play, and the repository turns that into the profile the server uses.
- `ui/` – the screens (`MainScreen`, `HomeScreen`, `LibraryScreen`, `MusicScreen`, `NowPlaying`, `DetailScreen`, `PlayerScreen`, `SettingsScreen`, `StatsScreen`…), `Components` (cards, pills, the focus helper) and `Theme` (state-backed colours that every screen reads).
- `AppViewModel` – tabs, a stack of pages, library paging, search, playback reporting, preferences and error handling. Repository calls run on `Dispatchers.IO`: the SDK reads each response on the calling thread, which must not be the main one.
  Every coroutine starts through `launchSafe`, which turns a failure into the error banner (and a 401 into the sign-in screen) without cancelling its siblings.
- `music/MusicPlayer` – the music queue and its ExoPlayer, kept for the whole session. `WatchNext.kt` – the Google TV home screen row.
- `res/values`, `res/values-es`, `-pt`, `-fr` and `-de` – all texts; add every new text to all five (a test fails when one is missing).

**Speed on a TV.** The release build is minified by R8 (7 MB instead of 49 MB; R8 must see the whole app). Pictures are requested at the size they are drawn and cached (18 % of the heap plus 256 MB on disk). Lists do not ask the server to count (every list call sets
`enableTotalRecordCount`, and a unit test fails if one forgets). At most four reads are on their way at once, what a screen is made of first and the slow extras last. Compose recomposes only what changes. Every focus request retries for about a second,
because on a fast device the first one can arrive before the screen exists.

**Jellyfin behaviours the app works around.** The server answers 401 to `api_key` and `X-Emby-Token`, so every request, ExoPlayer's included, sends `Authorization: MediaBrowser Token="…"`. `PlaybackInfoDto.mediaSourceId` has to be the id without dashes.
HLS playlists are full length, so the app seeks to the resume point. On a file played as it is, the audio track is chosen on the player's side. `/Items/Latest` is empty for series, so a sorted `/Items` query is used.
Jellyfin returns playlist ids without dashes, so they are never parsed as UUIDs.

## Testing and compatibility

- **Logic:** the pure parts have JVM unit tests (`./gradlew testDebugUnitTest`), including one that fails if a list call forgets to say whether it needs a count and one that reads the example answers of the modules container (`modules/contract/examples/`) with the TV's own parsers. Every change also builds the release variant (R8) in CI.
- **Screens:** checked by hand on the Android Studio `Television_1080p` emulator (Google TV, API 36) against a real Jellyfin 12.x server: sign-in with Quick Connect, Home, library grids with the letter jump, series and movie pages, search, Settings,
  music playback with the now-playing bar, video playback (direct play and the server's HLS conversion), the Info panel, chapters, the Google TV *Continue watching* row and a title started from the web app.
- **Devices:** Android TV and Google TV running Android 9 or newer. The emulator only offers software decoders and one 60 Hz mode, so a few things can only be confirmed on a real TV: HDR and Dolby decisions, 4K, the automatic frame-rate switch,
  a screen that crops the picture (the *Screen margin* setting) and the version picker for merged titles. If you try one of these, please [open an issue](https://github.com/sebastianvelezg/JellyFlix/issues/new/choose) with what you saw.
- **Modules on the TV:** the data layer (Match, Seerr, ratings), the QR code and the channel logic have unit tests; the Modules screens and the channel player were built (debug and release) and checked on the Android TV emulator against the container (tuning a channel, the guide, the player panel, the Match lobby with its QR) but **not on a physical TV**; try them with a container on your network and report what you see. The newest screens (Seerr, the ratings line, *Now on Retro TV*, *Save them for another night*, the second subtitle and the diagnostic report) are built and their logic is unit-tested, but they have not been looked at on an emulator or a TV yet.
- **Servers:** developed against Jellyfin 12.x. Skip intro / recap / credits need segments from the server (for example the Intro Skipper plugin); without them the buttons simply do not appear.
- **Not built:** music playing after you leave the app, recording and timers for live TV, a reader for books, the first-run setup, and a queue of several titles for watching together. Administration tools are on the web app only, on purpose.

## License

[MIT](../LICENSE), the same as the rest of the repository. The libraries it uses keep their own licenses: see [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md).
