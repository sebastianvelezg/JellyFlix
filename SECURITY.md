# Security policy

## Reporting a vulnerability

Please **do not open a public issue** for a security problem. Use GitHub's private reporting: on the repository open the **Security** tab and choose
**Report a vulnerability**. Include what you found, how to reproduce it and which app (web or TV) and version are affected.

You can expect an answer within about a week. This is a volunteer project, so there is no bounty, but a fix and a thank-you in the release notes are certain.

## What is in scope

- Anything that could leak a user's session token, password or server address (logs, URLs, storage, the service worker, the Docker image).
- Cross-site scripting or injection in the web app, including through titles, subtitles, books (EPUB, PDF, comic archives) or other data a Jellyfin server returns.
- The book reader: a book is untrusted data. EPUB chapters are shown in a frame without scripts and with a policy that blocks the network, and a file that unpacks to something absurdly big is refused; pdf.js runs without `eval` and in a worker made from the app's own files.
- The web app or TV app contacting anything other than the user's own Jellyfin server and, when one is configured, the user's own modules container (and what that container is set up to ask: your Seerr, TMDb and MDBList; the apps also load Seerr's pictures from TMDb's picture server).
- The modules container (`modules/`): token validation, the handling of the optional Jellyfin API key, administrator-only routes, any way one user could read another's Match votes or join a Match without its code, and any request that makes the container call something other than the configured Jellyfin, Seerr and, for the ratings module, TMDb and MDBList. (Known and documented: the guide of a channel shows its titles to every account on the server, see `modules/README.md`.)
- Problems in the Docker image or `npm run serve` (path traversal, wrong headers).

## How the apps handle secrets

- The password is sent to the user's server while signing in and is never stored. Only a revocable session token is kept: in `sessionStorage` by default, in
  `localStorage` if the user ticks "Keep me signed in", and on the TV in the app's private storage, sealed with a key held by the Android key store.
- Tokens are sent in the `Authorization` header. The only places a token is put in a URL are a media request that cannot carry headers (a `<video src>`) and the address of the
  server's WebSocket (a browser cannot add headers to a socket), which is how Jellyfin's own web client works.
- The web app is served with a strict Content-Security-Policy (only its own scripts run: no inline script, no `eval`, nothing from another site), and signing out also forgets
  the recent searches and the last Live TV channel kept in the browser.
- On the TV the session is excluded from Android's cloud backup and from device-to-device transfer. The TV's players add the token only to requests for the Jellyfin server's own host; a PIN on the TV (hashed with a salt) guards opening an account from that TV, and its wait after wrong tries does not depend on the TV's date.
- In the modules container, the Jellyfin API key, the Seerr key and the TMDb and MDBList keys are read from its environment, stay inside the container and are never put in an answer. A Match on phones is refused without the Jellyfin key, because without it the container cannot check what each person may watch. The apps' session token is only used to ask Jellyfin who is calling and to read the library as that person.
- The TV release is signed with a key kept outside the repository; the release workflow refuses to publish without it and attaches the SHA-256 of the APK.
- There is no telemetry and no server of ours to receive anything.

## Hosting advice

The web app is static files and adds no accounts of its own. If you expose it, or your Jellyfin server, to the internet, use HTTPS, keep Jellyfin updated and use strong
passwords. See the [hosting guide](web/README.md#host-it-for-your-devices).

## Dependencies

- The web app's dependencies are installed with `ignore-scripts=true` (`web/.npmrc`): no package runs code when it is installed, in your machine, in CI or in the Docker build. A package that needs a script must be reviewed and allowed on purpose.
- Dependencies with a copyleft licence that the MIT licence cannot carry are not shipped; where a library brings one, a small stand-in replaces it (`web/vendor/`, `THIRD_PARTY_NOTICES.md`).
- The CI checks this on every change (`tools/check-dependencies.mjs`, with what was reviewed in `tools/dependency-review.json`): a production dependency with a licence that does not fit, or with an install script, fails the build until a person has looked at it.
- Before a dependency is added or updated, its own dependencies are looked at for install scripts, network calls and licences, not only its own code.

## Supported versions

Only the latest release receives fixes.
