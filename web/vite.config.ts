import { createHash } from 'node:crypto'
import { createReadStream, existsSync, readFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { defineConfig, type Plugin } from 'vitest/config'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import { CSP } from './scripts/csp.mjs'

/**
 * Writes `sw.js` next to the built app: the service worker (scripts/sw.template.js) with the list of files to keep for opening the
 * app without a network, and a version made from their content so a new build is noticed by the browser.
 */
/** Built files the service worker does not download up front (see serviceWorker): hls.js, pdf.js, the styled-subtitle renderer and the texts of each language. */
function isFetchedWhenUsed(file: string): boolean {
  return /(^|\/)(hls|pdf|es|pt|fr|de|jassub|worker)-[^/]*\.js$/.test(file)
}

function serviceWorker(): Plugin {
  return {
    name: 'jellyflix-service-worker',
    apply: 'build',
    generateBundle(_options, bundle) {
      const files = Object.keys(bundle)
      // The video library (hls.js) is only needed for some streams, the PDF library (pdf.js) for some books, the texts of each language
      // other than English (about 35 kB each) for the people who use that language, and the non-Latin fonts for some languages: they are
      // kept the first time they are used instead of being downloaded up front.
      const upFront = files.filter((f) => /\.(js|css)$/.test(f) && !isFetchedWhenUsed(f)).concat(files.filter((f) => /inter-latin-wght/.test(f)))
      // The version changes with any file of the build, also one that is only kept when used, so the old copies are cleared out.
      const hash = createHash('sha256')
      for (const f of files.filter((f) => f.startsWith('assets/')).sort()) hash.update(f)
      const list = ['./index.html', ...upFront.map((f) => './' + f)]
      const source = readFileSync(new URL('./scripts/sw.template.js', import.meta.url), 'utf8')
        .replace('__VERSION__', hash.digest('hex').slice(0, 12))
        .replace('/*PRECACHE*/ []', JSON.stringify(list, null, 2))
      this.emitFile({ type: 'asset', fileName: 'sw.js', source })
    },
  }
}

/**
 * The files the PDF reader's library needs next to it (the decoders for JPEG 2000 images and colour profiles). They are served from
 * `pdfjs/wasm/` in development and written there in the build, where the reader asks for them.
 */
function pdfjsFiles(): Plugin {
  const dir = new URL('./node_modules/pdfjs-dist/wasm/', import.meta.url)
  const names = ['openjpeg.wasm', 'openjpeg_nowasm_fallback.js', 'qcms_bg.wasm']
  return {
    name: 'jellyflix-pdfjs-files',
    configureServer(server) {
      server.middlewares.use('/pdfjs/wasm/', (req, res, next) => {
        const name = (req.url ?? '').split('?')[0]?.replace(/^\//, '') ?? ''
        if (!names.includes(name) || !existsSync(new URL(name, dir))) return next()
        res.setHeader('Content-Type', name.endsWith('.wasm') ? 'application/wasm' : 'text/javascript')
        createReadStream(new URL(name, dir)).pipe(res)
      })
    },
    generateBundle() {
      for (const name of names) this.emitFile({ type: 'asset', fileName: `pdfjs/wasm/${name}`, source: readFileSync(new URL(name, dir)) })
    },
  }
}

/** The version in package.json: the one place it is written (the app tells Jellyfin and the Settings page from it). */
const appVersion = (JSON.parse(readFileSync(new URL('./package.json', import.meta.url), 'utf8')) as { version: string }).version

export default defineConfig({
  define: { __APP_VERSION__: JSON.stringify(appVersion) },
  // Relative file addresses, so the app works from any folder or sub-path it is put in (its routes live after the #).
  base: './',
  plugins: [react(), tailwindcss(), serviceWorker(), pdfjsFiles()],
  // Two packages that the styled-subtitle renderer (JASSUB) imports are replaced by small local stand-ins (web/vendor): `rvfc-polyfill` is GPL-3.0,
  // which this MIT project must not ship, and `lfa-ponyfill` downloads a font list from fonts.google.com when it is installed and can look fonts up
  // on the internet. Neither is needed here (see the notes in web/vendor and in THIRD_PARTY_NOTICES.md).
  resolve: {
    alias: {
      'rvfc-polyfill': fileURLToPath(new URL('./vendor/rvfc-polyfill.js', import.meta.url)),
      'lfa-ponyfill': fileURLToPath(new URL('./vendor/lfa-ponyfill.js', import.meta.url)),
    },
  },
  server: { host: 'localhost', port: 5173 },
  // The production build is previewed (and tested) with the same policy it is served with; the dev server needs inline code for hot reload.
  preview: { headers: { 'Content-Security-Policy': CSP } },
  // hls.js (~570 kB) is a lazily loaded chunk, only fetched when a stream needs HLS.
  build: {
    chunkSizeWarningLimit: 700,
    rollupOptions: {
      output: {
        // Libraries change much less often than the app: keeping them in their own files means a new version of the
        // app does not make browsers download React and the Jellyfin client again, and they load in parallel.
        manualChunks(id) {
          const inPackage = (names: string[]) => names.some((name) => id.includes(`/node_modules/${name}/`))
          if (inPackage(['react', 'react-dom', 'scheduler'])) return 'react'
          // The client of each part of the Jellyfin API (images, Live TV, plugins, SyncPlay...) goes with the screens that use it, so the
          // first screen does not carry the administration's or Live TV's. Only the shared base (axios, the SDK's core) stays together.
          if (inPackage(['@jellyfin']) && /\/(generated-client|utils)\/api\//.test(id)) return undefined
          if (inPackage(['axios', '@jellyfin'])) return 'jellyfin'
          return undefined
        },
      },
    },
  },
  test: {
    include: ['src/**/*.test.{ts,tsx}'],
    environment: 'jsdom',
    setupFiles: ['./src/test/setup.ts'],
    css: false,
    // A shared CI runner is several times slower than a laptop: the long tests of the whole app need room.
    testTimeout: 20_000,
  },
})
