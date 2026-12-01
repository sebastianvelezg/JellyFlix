# Plan de la versión 2.1: solidez

> Escrito el 2026-11-25, después de la 2.0 (sin publicar todavía) y de su auditoría. Sale de `ROADMAP-2.x.md` (la versión 2.1 de ese documento) y recoge lo que la auditoría dejó pendiente.
> Tema: que seguir añadiendo cosas no rompa lo que hay. No lleva funciones nuevas para quien usa la app; lleva menos riesgo, menos peso y más pruebas.

## Cómo se trabaja
Igual que en la 2.0: cuatro partes, cada una con su criterio de «hecho», pruebas, textos si los hay, y `CHANGELOG`. Un solo release al final (2.1.0). Mientras la 2.0 no se publique, esto va en la misma rama.

| Parte | Tema | Tamaño |
|---|---|---|
| 1 | Estructura: partir `AppViewModel`, una sola fuente de la versión | M |
| 2 | Fiabilidad: pruebas que arrancan la app, Retro TV que no pierde el sitio, matriz de servidores | M-L |
| 3 | Cadena de suministro y seguridad: lo que la auditoría de la 2.0 enseñó, hecho regla | M |
| 4 | Rendimiento y accesibilidad: medir y vigilar el arranque | M |

---

## Parte 1 · Estructura y versión única

**Estado (2026-11-25): hecha en la rama `feature/ass-subtitles` (sin commit), con un recorte.** `AppViewModel.kt` baja de 2.662 a 2.567 líneas con dos controladores nuevos (`KidsController`, `ScreensaverController`); una prueba (`ViewModelSizeTest`) impide que pase de 2.600 (y el repositorio de 2.000). **Recortado:** la música (1d) es sobre todo navegación entre páginas: se queda para una pasada propia, con un diseño de por medio. La sincronización de preferencias (1c) se sacó después, en la parte 5 (`PrefsSyncController`). `tools/check-version.mjs` (con 6 pruebas) corre en la CI de la web y en el release.

**Problema.** `AppViewModel.kt` tiene 2.662 líneas (era 2.456 tras la auditoría anterior) y `JellyfinRepository.kt` 1.976. Cada cambio toca los mismos archivos y las zonas se pisan. La versión está escrita a mano en `web/package.json`, `web/package-lock.json` y `tv/app/build.gradle.kts` (más el contenedor), y nada comprueba que coincidan con el `CHANGELOG`.

1. **Partir `AppViewModel` por zonas, con el patrón de `LiveTvController`/`ModulesController`/`SyncPlayController`** (el controlador recibe lo mínimo: la sesión, cómo lanzar trabajo, y lo que necesita del resto): sin cambiar el comportamiento, un paso por zona y con las pruebas JVM verdes en cada uno. Orden, de menos a más acoplada:
   - 1a. Modo niños (estado, elección, activar y desactivar).
   - 1b. Salvapantallas.
   - 1c. Sincronización de preferencias con la cuenta.
   - 1d. Música (la zona más grande, ~230 líneas; solo si 1a-1c salen limpias).
2. **Una sola fuente de la versión.** Un script (`scripts/check-version.mjs`) que lee `web/package.json`, `tv/app/build.gradle.kts` y el primer `## [x.y.z]` del `CHANGELOG`, y falla si no coinciden (con el contenedor aparte, que lleva su propio número). Entra en la CI de la web y de la TV, y en el release.
3. **Prueba que impide que `AppViewModel` vuelva a crecer sin querer**: un test que falla si pasa de un tope (el de después de esta parte), con la instrucción de crear otro controlador.

**Hecho cuando:** `AppViewModel.kt` baja de 2.400 líneas con 1a-1c (o de 2.200 con 1d), las pruebas, el lint y el release de la TV pasan, y el script de versiones corre en la CI.
**Riesgos:** estado de Compose compartido entre zonas (se pasa por funciones, no por referencias a campos privados); cualquier cambio de comportamiento invisible en las pruebas: por eso cada extracción es mecánica y se revisa en el diff.

---

## Parte 2 · Fiabilidad

**Estado (2026-11-26): hecha en la rama `feature/ass-subtitles` (sin commit), con un recorte.**
- **Hecho y comprobado:** pruebas instrumentadas (`StartsUpTest`, 2 casos, pasan en el emulador `Television_test`) y `tools/smoke-tv-release.sh` (el APK de release con R8 arranca y sigue vivo, comprobado en el emulador); un trabajo `tv-smoke` en la CI con un emulador de TV (API 34), solo cuando cambia algo de la TV. **La CI misma no se ha ejecutado**: está escrita con las acciones fijadas por hash que ya usa el proyecto y sin acciones nuevas de terceros, pero hasta el primer pull request no se sabe si el emulador de GitHub arranca a tiempo. Retro TV en la TV pone el sitio de vuelta aunque la TV muera (`ChannelPending`, 11 pruebas; y ya no pisa lo visto en otro dispositivo, como la web) y la web escribe el sitio exacto al cerrar la página.
- **No hecho:** la **matriz de servidores** (Jellyfin 10.10, 10.11 y 12.x). Un servidor de pruebas que finge las versiones sería una suposición; lo que de verdad prueba es un Jellyfin real. Propuesta: un trabajo de la CI que levante `jellyfin/jellyfin` de cada versión en Docker, cree la biblioteca con vídeo sintético y ejecute `npm run smoke`. Hace falta descargar esas imágenes (no lo hago sin tu visto bueno), y se escribe y se prueba aquí antes de ponerlo en la CI.
- **Ramas:** hay 23 ramas locales. Tres existen **solo en este equipo** y no están en GitHub: `feature/phase-1-player` (21 commits), `feature/phase-2-household` (22) y `feature/player-and-music-upgrades` (8); `feature/music-videos-folders` tiene 2 sin subir. Casi todas las demás son ramas de PR ya fusionadas por *squash* (Git no lo detecta y las cuenta como distintas). No se ha borrado nada. Propuesta: subir las tres locales a GitHub (o guardarlas con una etiqueta) antes de borrar nada.

1. **Prueba de humo instrumentada de la TV en la CI**: arrancar la app en un emulador, iniciar sesión contra un servidor de pruebas (el mock de la web, que ya habla lo bastante de Jellyfin), ver la pantalla de inicio y abrir un reproductor. Atrapa errores de R8 y de arranque que hoy solo se verían en el APK publicado. Usa una acción de GitHub fijada por su hash.
2. **Retro TV recupera el sitio también en la TV** (hoy solo en la web, `M6` de la auditoría) y, en la web, al cerrar la pestaña (`pagehide`).
3. **Matriz de servidores:** el servidor de pruebas contesta con las formas de Jellyfin 10.10, 10.11 y 12.x donde difieren (`/Genres`, `NormalizationGain`, segmentos), y las pruebas de `core` corren contra las tres.
4. **Limpieza de ramas** (el informe de la auditoría dejó 23 ramas locales, cuatro con commits sin subir): lista y propuesta; borrar solo con tu visto bueno.

**Hecho cuando:** la CI arranca la app de la TV, y una prueba cierra un canal de Retro TV a mitad en la TV y comprueba que el título queda donde estaba.

---

## Parte 3 · Cadena de suministro y seguridad

**Estado (2026-11-26): hecha en gran parte en la rama `feature/ass-subtitles` (sin commit).**
- **Hecho y comprobado:** (1) `tools/check-dependencies.mjs` con 12 pruebas, que corre en la CI de la web y comprueba licencias, scripts de instalación, `ignore-scripts` y las sustituciones; (3) **fallo real corregido:** la TV mandaba el token a otro servidor cuando el Jellyfin redirigía un vídeo, subtítulo o canción; las pruebas instrumentadas (`TokenStaysHomeTest`, 3 casos, en el emulador) lo detectaron con el origen de datos viejo (falla) y pasan con OkHttp; (5) `server/src/backup.ts` con 4 pruebas (copia consistente, comprobada, sin sobrescribir); y un SBOM CycloneDX de la web en cada release (las imágenes ya llevaban procedencia y SBOM).
- **No hecho:**
  - **Firmar las imágenes** (cosign): necesita una acción nueva de terceros, que el proyecto fija por hash, y no puedo comprobar ese hash desde aquí. Se hace con una propuesta de Dependabot o con `gh api` en tu equipo.
  - **Probar `JELLYFLIX_STRICT_CSP` de verdad:** hace falta arrancar el nginx de la imagen (Docker y descargar imágenes).
  - **Revisar las ramas de Dependabot:** `gh` no está instalado y fusionar es una acción tuya en GitHub; la lista (13 propuestas abiertas: TypeScript 7 y Vitest 5 en web, pdf.js 6, axios, jsdom, el SDK de Jellyfin 1.9.4, Gradle 9.9.1, AGP 9.5.2, y acciones de GitHub) sigue la regla del plan: parches y acciones primero, las mayores de una en una con el e2e. Las dependencias nuevas pasarán por el comprobador nuevo.

La auditoría de la 2.0 encontró dos problemas altos que venían de una dependencia nueva. Esta parte los convierte en reglas que la CI hace cumplir:

1. **Comprobación de dependencias en la CI** (`scripts/check-dependencies.mjs`): falla si hay una licencia que no cabe en MIT en lo que se distribuye (GPL/AGPL), si aparece un script de instalación en una dependencia de producción que no esté revisado, o si el `.npmrc` pierde `ignore-scripts`. Con la lista de lo revisado en un archivo.
2. **Imágenes y APK verificables:** firmar las imágenes (web y módulos) y adjuntar un SBOM a cada release; ya hay SHA-256 del APK.
3. **El token en redirecciones de la TV** (`B9`/`R7`): una fuente de datos propia que no repita las cabeceras al cambiar de servidor.
4. **`JELLYFLIX_STRICT_CSP`:** probarla de verdad (una prueba que arranca el nginx con ella y comprueba que el reproductor y los subtítulos con estilo siguen funcionando) y documentarla como recomendada.
5. **Copias de seguridad:** un script comprobado para `modules.db` y la guía de la clave de firma en dos sitios.
6. **Dependabot:** el repaso de las propuestas abiertas, por lotes (parches y acciones primero; TypeScript, Vitest y pdf.js una a una).

**Hecho cuando:** meter una dependencia GPL, o una con script de instalación, en una rama hace fallar la CI.

---

## Parte 4 · Rendimiento y accesibilidad

**Estado (2026-11-26): hecha en la rama `feature/ass-subtitles` (sin commit).**
- **Accesibilidad:** el axe pasa en las pantallas nuevas de la web (Ajustes > Reproducción con el ecualizador, y el reproductor con el panel de información; la página de serie con el progreso por temporada ya estaba en la prueba): sin hallazgos. En la TV, las pantallas nuevas (modo niños, ver juntos, búsqueda en Ajustes) usan los mismos `Pill`, diálogos y campos que el resto, así que el foco del mando es el de siempre; no se ha recorrido con un mando real.
- **Web, arranque:** la página de serie se precarga en reposo después del reproductor (salvo con ahorro de datos); `e2e/startup.spec.ts` mide cuántos scripts hacen falta antes de la página de inicio (30 hoy, tope 34), que no se pidan los pesados (reproductor, hls, PDF, renderizador de subtítulos) y un tiempo con margen ancho (195 ms aquí, tope 8 s: una CI compartida es lenta y ruidosa). Primera pantalla: 241,4 kB de 250.
- **TV, arranque:** perfil de línea base (`baseline-prof.txt`, por paquetes, más el instalador de perfiles para TV con APK instalado a mano) y `tools/measure-tv-start.sh`. En el emulador, arranque en frío de ~430-470 ms a ~340-350 ms (dos mediciones, mediana de 7 y 9). Un perfil medido con macrobenchmark sería más fino; este es el barato. **Memoria de la TV:** revisada: la caché de imágenes está acotada (18 % de la memoria y 256 MB de disco) y las rejillas son perezosas; no encontré nada que cambiar.
- **Informe de diagnóstico (web):** Ajustes > Acerca de > *Copiar información de diagnóstico*; texto sin dirección del servidor, nombre de cuenta, token ni títulos, con 7 pruebas unitarias y un e2e (que comprueba que un error con un token en la dirección sale limpio y que el portapapeles recibe lo mismo). **TV:** hecho en la parte 5 (se ve en pantalla, línea a línea; sin portapapeles).

1. **Web:** medir el arranque en la CI (tamaño ya se mide; añadir el tiempo hasta la primera pantalla con un presupuesto) y precargar la pantalla siguiente probable.
2. **TV:** Baseline Profile (módulo nuevo de Gradle, medido en un emulador) y revisión de la memoria en rejillas largas y de la caché de imágenes.
3. **Accesibilidad:** pasar el axe a las pantallas nuevas de la 2.0 (ecualizador, información de reproducción, progreso de temporada) y repasar el foco del mando en las pantallas nuevas de la TV (modo niños, ver juntos, búsqueda en Ajustes).
4. **Informe de diagnóstico local:** exportar un archivo con versiones y errores recientes, sin enviarlo a ningún sitio.

**Hecho cuando:** hay un presupuesto de arranque que falla en la CI, el axe está limpio y el Baseline Profile mejora el arranque en frío medido.

---

## Decisiones
| # | Decisión | Mi propuesta |
|---|---|---|
| D1 | ¿Música (1d) dentro de la parte 1? | Solo si 1a-1c salen limpias |
| D2 | Emulador en la CI (parte 2): ejecuciones más largas y más caras | Sí, solo en pull requests que toquen `tv/` |
| D3 | ¿Firmar imágenes? Necesita una identidad de firma | `cosign` sin clave (identidad de GitHub), sin secretos nuevos |

## Fuera de esta versión
Funciones nuevas: los módulos (2.2), la segunda línea de subtítulos de la TV, fijar colecciones, la app móvil, Chromecast y las tiendas.

---

## Parte 5 · Cierre de lo que quedaba (2026-11-26, sin commit)

Lo que sobraba de las partes 2.0 y 2.1 y se podía hacer sin permisos nuevos:

- **Segunda línea de subtítulos en la TV.** `data/SecondSubtitle.kt` (lector de WebVTT y SubRip, búsqueda del texto en un instante), `SecondSubtitleController`, la descarga en el repositorio (`/Videos/{id}/{fuente}/Subtitles/{n}/0/Stream.vtt`, tope de 4 MB y 20.000 líneas), un apartado *Segundo subtítulo* en el panel de pistas y el texto dibujado arriba del vídeo con el color y el fondo de los ajustes. El idioma se guarda por serie (`SeriesTracks.secondLanguage`). 9 pruebas.
- **Fijar colecciones y unir Continuar con Siguiente**, en la web y en la TV: la distribución del inicio gana `mergeContinue` y `pinned` (hasta 6 ids; solo letras, números y guiones, porque van a una petición) y la fila `pinned`; se sincronizan y entran en la copia del servidor. Pruebas unitarias en las dos y un e2e (`e2e/homerows.spec.ts`).
- **Sacar de `AppViewModel`** la sincronización de preferencias (`PrefsSyncController`) y, del repositorio, las llamadas de ver juntos (`SyncPlayApi`): 2.662 → 2.487 líneas y 1.976 → 1.907; los topes bajan a 2.520 y 1.950. La música (1d) sigue dentro.
- **Informe de diagnóstico en la TV** (Ajustes > Cuenta), con la misma limpieza que el de la web; además, **corregido en los dos**: una dirección en un mensaje de error perdía la consulta pero conservaba el servidor, y la tarjeta dice que el informe no lleva la dirección del servidor. Ahora el servidor sale como `<server>`.

**Verificado:** 1.016 pruebas unitarias de la web, lint, build y presupuesto de tamaño (241,9 de 250 kB); e2e de inicio, apariencia, sincronización, ocultos, diagnóstico, arranque y accesibilidad; en la TV, las pruebas JVM (con las nuevas), el lint y el APK de release (8.443.585 bytes). **No probado en un televisor real ni con un servidor real:** que Jellyfin entregue la pista elegida como WebVTT (`Stream.vtt`), el aspecto del texto sobre un vídeo, y las filas fijadas con una colección de verdad.
