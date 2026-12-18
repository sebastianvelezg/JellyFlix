# Third-party software

Jellyflix is MIT licensed (see [LICENSE](LICENSE)). It is built on the open-source libraries below, each under its own license. The exact versions are
pinned in `web/package-lock.json` and in `tv/gradle/libs.versions.toml`; the full license texts ship with each library.

This list names the main direct dependencies. It is a courtesy summary, not a legal opinion: check the license of any library before you redistribute a build.

## Web (`web/`)

| Library | License |
|---|---|
| [React](https://react.dev) and React DOM | MIT |
| [@jellyfin/sdk](https://github.com/jellyfin/jellyfin-sdk-typescript) (Jellyfin API client) | MPL-2.0 |
| [axios](https://github.com/axios/axios) | MIT |
| [fflate](https://github.com/101arrowz/fflate) (opens EPUB and comic archives) | MIT |
| [hls.js](https://github.com/video-dev/hls.js) | Apache-2.0 |
| [JASSUB](https://github.com/ThaUnknown/jassub) (draws styled `.ass` subtitles; it bundles [libass](https://github.com/libass/libass), compiled to WebAssembly) | LGPL-2.1-or-later with permissive parts (MIT, ISC, FTL, Zlib); see its `LICENSE` |
| [pdf.js](https://github.com/mozilla/pdf.js) (`pdfjs-dist`, draws PDF books; it carries the OpenJPEG and qcms decoders, BSD-2-Clause and MIT) | Apache-2.0 |
| [qrcode-generator](https://github.com/kazuhikoarase/qrcode-generator) (draws the QR code of a Match invitation in the browser; it contacts no one) | MIT |
| [ZXing core](https://github.com/zxing/zxing) (draws the QR code of a Match invitation in the Android TV app; it contacts no one) | Apache-2.0 |
| [Inter](https://rsms.me/inter/) font, through `@fontsource-variable/inter` | SIL Open Font License 1.1 |
| [Tailwind CSS](https://tailwindcss.com) (build time) | MIT |
| [Vite](https://vite.dev), [Vitest](https://vitest.dev), [Testing Library](https://testing-library.com), ESLint, TypeScript (development only) | MIT / Apache-2.0 |
| [Playwright](https://playwright.dev) and [axe-core](https://github.com/dequelabs/axe-core) (development only) | Apache-2.0 / MPL-2.0 |

JASSUB brings two small packages that Jellyflix does not use: `rvfc-polyfill` (GPL-3.0, which this MIT project must not ship) and `lfa-ponyfill` (whose install
script downloads a font list from the internet). Both are replaced at build time by tiny stand-ins in `web/vendor/` (see `vite.config.ts`), and `web/.npmrc` stops
any dependency from running scripts when it is installed, so neither ends up in the build.

JASSUB and libass are LGPL: they are shipped as their own files (a worker and a WebAssembly module under `assets/`), not mixed into the app's code, and
you can replace them by building the web app with another build of the library. They are only downloaded when a styled subtitle is shown.

The Docker image serves the build with [nginx](https://nginx.org) (BSD-2-Clause).

## TV (`tv/`)

| Library | License |
|---|---|
| AndroidX (Core, Activity, Lifecycle, TV Provider), Jetpack Compose and TV Material | Apache-2.0 |
| [Media3](https://github.com/androidx/media) (ExoPlayer, HLS, UI) | Apache-2.0 |
| [Coil](https://github.com/coil-kt/coil) | Apache-2.0 |
| [Jellyfin Kotlin SDK](https://github.com/jellyfin/jellyfin-sdk-kotlin) | MPL-2.0 |
| [OkHttp](https://square.github.io/okhttp/) (through Coil and the Jellyfin SDK) | Apache-2.0 |
| [kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines) | Apache-2.0 |
| [SLF4J](https://www.slf4j.org) | MIT |
| [logback-android](https://github.com/tony19/logback-android) | EPL-1.0 or LGPL-2.1 (dual) |
| [Inter](https://rsms.me/inter/) font, in `tv/app/src/main/res/font/inter.ttf` (from [google/fonts](https://github.com/google/fonts/tree/main/ofl/inter)) | SIL Open Font License 1.1 |
| [Material Icons](https://github.com/google/material-design-icons) (the action icons in `tv/app/src/main/res/drawable/`) | Apache-2.0 |

## Artwork

The logo and wordmark in `branding/` identify the Jellyflix project and are not covered by the MIT license; see [branding/README.md](branding/README.md).

## Jellyfin

Jellyflix is an independent client for the [Jellyfin](https://jellyfin.org) media server and is not affiliated with the Jellyfin project.
