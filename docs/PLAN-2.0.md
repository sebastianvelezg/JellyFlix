# Plan de la versión 2.0: reproductor y paridad

> Escrito el 2026-11-25 sobre la 1.8.1. Sale de `ROADMAP-2.x.md` (la versión 2.0 de ese documento). **Estado (2026-11-30): construido y verificado (2.0.0 está en el changelog); lo que quedó para después se cerró en la parte 5 de [PLAN-2.1](PLAN-2.1.md).**
> Las versiones 2.1 (solidez) y 2.2 (módulos) vienen después y tienen su propio plan.

## Cómo se trabaja

- **Cuatro partes.** Cada una es una rama y un PR que deja web y TV compilando y con sus pruebas verdes; ninguna depende de otra salvo lo que se dice abajo, así que el orden se puede cambiar.
- **Un solo release al final** (2.0.0), con el patrón de siempre: PR de las funciones y un PR pequeño "Release 2.0.0: versión y changelog" (web `package.json`, `package-lock`, `core/jellyfin.ts`, `tv/app/build.gradle.kts`, `CHANGELOG`). La versión de la TV y la de la web se suben juntas.
- **Reglas de cada ítem** (las de `CONTRIBUTING`): prueba unitaria de la lógica pura, e2e contra el servidor de pruebas cuando toca la web, textos en los cinco idiomas (una prueba falla si falta alguno, también en la TV), axe, y el techo de tamaño de la primera pantalla (256 kB de JS) sin tocar: todo lo nuevo se carga a demanda.
- **Commits:** solo como Sebastian Velez, sin línea de Claude; nunca `tv/gradlew.bat`.
- **Lo que no se puede comprobar aquí** (servidor real, mando físico) se dice en el PR, no se da por hecho.

| Parte | Tema | Tamaño | Depende de |
|---|---|---|---|
| 1 | Subtítulos `.ass` con estilo (web y TV) | L | nada |
| 2 | Sonido y reproductor: ecualizador, volumen parejo, calidad al convertir, estadísticas | M | nada |
| 3 | La TV se pone al día y la biblioteca se afina | M-L | nada |
| 4 | SyncPlay en la TV y salida de la 2.0.0 | L | usa el reproductor de las partes 1 y 3 |

---

## Parte 1 · Subtítulos `.ass` con estilo

**Estado (2026-11-25): construida en la rama `feature/ass-subtitles`, sin commit.** Web: libass (JASSUB 2.5.38) en un worker, cargado a demanda, con las fuentes del archivo y el interruptor en Ajustes > Reproducción; la primera pantalla no cambió (239,6 kB). TV: perfil de dispositivo que pide `.ass`/`.ssa` tal cual, lector SSA de Media3, interruptor en Ajustes > Subtítulos. Pruebas: 989 unitarias web, 3 e2e nuevas (dibuja en rojo el color del guion; cae a WebVTT si el servidor no da el `.ass`; con el interruptor apagado), pruebas JVM, lint y release de la TV. Sin comprobar: un Jellyfin real entregando el `.ass` y el aspecto en un televisor.

**Problema.** El servidor convierte los subtítulos de texto a WebVTT (la web los carga con `loadSubtitleBlobUrl` y la TV los declara `TEXT_VTT` en `PlayerScreen.kt`). Un `.ass` pierde colores, posición, tipografías, rotaciones y efectos; en anime cambia mucho la experiencia.

**Idea.** Pedir al servidor la pista **original** (`.ass`/`.ssa`) y dibujarla con un renderizador de estilo; si algo falla, volver a WebVTT como hoy.

### 1A · Web
1. **Detectar** una pista `.ass`/`.ssa` (el códec ya llega en `core/tracks.ts`) y pedir su contenido original en vez del WebVTT (`platform/web/browser.ts`, `useSubtitleTrack.ts`).
2. **Renderizador:** libass compilado a WebAssembly, en un worker, **servido desde la propia app** (nada externo). La política de seguridad ya permite `wasm-unsafe-eval` y `worker-src 'self' blob:` (`web/docker/security-headers.conf`); se comprueba que el modo `JELLYFLIX_STRICT_CSP` también.
3. **Carga a demanda:** el código y el `.wasm` son un trozo aparte que solo se pide cuando hay una pista `.ass`; el service worker no los precachea (como los idiomas), así que el presupuesto de la primera pantalla no cambia. `check-size.mjs` falla si entra en la primera pantalla.
4. **Fuentes:** los MKV llevan fuentes incrustadas (adjuntos). Se piden al servidor; las que falten se sustituyen por una fuente por defecto del sistema, sin descargar nada de internet.
5. **Integración con lo que ya hay:** el desfase (`useSubtitleSync`), el tamaño y el color de los ajustes de subtítulos **no** se aplican a un `.ass` con estilo (se explica en el menú: "Esta pista tiene su propio estilo"), con un interruptor para forzar el estilo del usuario (usa el WebVTT). La segunda línea de subtítulos sigue siendo texto plano.
6. **Rendimiento:** pausar el renderizador con el vídeo en pausa, y limitarlo a la resolución del vídeo.
7. **Respaldo:** si el worker o el WASM no cargan, o la pista no se puede leer, se usa el WebVTT y se muestra un aviso discreto.

### 1B · TV
1. **Pedir el `.ass` original** en el plan de reproducción (`JellyfinRepository.plan`: `subtitleUrl` con formato original y mime `text/x-ssa`).
2. **Lector SSA de Media3** (sin dependencias nuevas): da colores, negrita/cursiva y posición. Se mide en una pista real con estilos.
3. **Decisión tras medir (D1):** si el lector de Media3 queda corto en las pistas de prueba, se evalúa libass nativo (más fiel, APK más grande y una dependencia nativa); se decide con el tamaño del APK delante, y solo entonces.
4. **Respaldo:** si la pista no carga, vuelve a WebVTT. Las pistas de imagen (PGS) siguen quemadas por el servidor.
5. **Ajustes de la TV:** el tamaño/margen de subtítulos no cambia un `.ass` con estilo; misma nota en el menú.

### Pruebas
- Unitarias: elección de formato (cuándo se pide `.ass`, cuándo WebVTT), respaldo ante error, reglas del interruptor "forzar mi estilo".
- Web e2e: una pista `.ass` de prueba (con color y posición) se dibuja con estilo; con el WASM bloqueado cae a WebVTT sin romper el reproductor.
- Archivos de prueba: un `.ass` pequeño creado para el repositorio (sin material con derechos).
- Tamaño: `npm run size` igual que antes; el trozo del renderizador aparece como chunk aparte.

**Hecho cuando:** un `.ass` con colores y posición se ve con su estilo en la web y en la TV (el lector de Media3), cae a WebVTT si falla, y la CI y el presupuesto de tamaño están en verde.
**Riesgos:** fuentes incrustadas; coste de CPU en la web con efectos pesados; el lector de Media3 puede no igualar a libass (por eso D1).

---

## Parte 2 · Sonido y reproductor

**Estado (2026-11-25): construida en la rama `feature/ass-subtitles` (sin commit), con dos correcciones al plan.** Ya existían la elección de calidad máxima (web: Ajustes, menú del reproductor y TV en vivo; TV: Ajustes) y el panel de información de la TV (`InfoOverlay`), así que 2C no se hizo y 2D es solo el panel de la web (tecla I). Hecho: ecualizador de diez bandas con presets y curva propia en la web (cadena de filtros de Web Audio sobre el grafo que ya usaba el visualizador, con preamp contra el recorte); en la TV, los mismos presets sobre el efecto `Equalizer` de Android (sin curva propia: con el mando no compensa); volumen parejo solo bajando (`NormalizationGain`), sin modo por álbum porque la pista no trae la ganancia del álbum. No se sincroniza con los ajustes de reproducción (decisión pendiente). Pruebas: 1.000 unitarias web, e2e nuevas del ecualizador, del volumen parejo y del panel, pruebas JVM, lint y release de la TV. Sin comprobar: que el sonido cambie de verdad en un altavoz y el efecto en televisores concretos.

### 2A · Ecualizador de música
1. **Web:** cadena de filtros de Web Audio (`BiquadFilter`) entre cada `<audio>` y el analizador; hoy `musicPlayer.ts` ya crea un `AudioContext` con `createMediaElementSource` para el visualizador, así que se extiende ese grafo (sin romper el crossfade y el gapless). Diez bandas, ajustes preestablecidos (Plano, Graves, Voces, Agudos, Rock, Clásica), uno propio guardado, y un botón de "reiniciar".
2. **TV:** efecto de ecualizador de Android (`android.media.audiofx.Equalizer`) ligado al `audioSessionId` del `MusicPlayer.kt`; los preestablecidos del sistema y el propio, con la misma pantalla de Ajustes de música.
3. **Dónde vive:** Ajustes → Reproducción (web) y Ajustes → Música (TV). Se guarda en el dispositivo y entra en la sincronización de ajustes de reproducción (`syncPrefs` / `SyncPrefs.kt`) solo las preestablecidas, no los valores de banda (varían por altavoz).
4. **Si el dispositivo no ofrece el efecto** (algunos televisores no lo exponen), el ajuste se oculta y se dice por qué.

### 2B · Volumen parejo (normalización)
1. Jellyfin guarda por pista una ganancia (`NormalizationGain`, y la del álbum). Se pide ese campo y se aplica como ganancia: en la web con un nodo `GainNode`; en la TV con `LoudnessEnhancer` o volumen del reproductor.
2. Tres modos: apagado, por pista, por álbum (recomendado). Tope para no recortar (limitador suave) y se respeta el crossfade.
3. Sin ganancia en la pista, no se toca nada.

### 2C · Calidad al convertir (vídeo)
1. Hoy se muestra "el servidor lo convertirá porque..." (`core/playChoice.ts`, ficha del título). Se añade **elegir calidad**: Automática (la actual), o un tope de resolución/bitrate (4K, 1080p, 720p, 480p).
2. Web: selector en la ficha y en el menú del reproductor; el tope entra en el perfil de dispositivo (`core/deviceProfile.ts`). TV: la misma opción en el menú del reproductor.
3. La elección se recuerda por dispositivo; "Automática" es el valor por defecto y no cambia el comportamiento actual.

### 2D · Estadísticas del reproductor
1. Panel opcional (tecla `I` en la web, un botón en el menú de la TV): códec de vídeo y audio, resolución, bitrate, fotogramas perdidos, buffer, método (directo / remux / conversión) y el motivo. Reutiliza el cálculo que ya hay para "se convierte porque...".
2. Solo se lee; no envía nada a ningún sitio.

### Pruebas
- Unitarias: curvas de los preestablecidos, ganancia (con y sin `NormalizationGain`, tope), elección de calidad en el perfil, texto del panel.
- Web e2e: el ecualizador no corta el crossfade ni el gapless; el selector de calidad cambia la petición al servidor de pruebas.
- TV JVM: preestablecidos y cálculo de ganancia; paridad de textos.

**Hecho cuando:** el ecualizador y el volumen parejo funcionan en música de web y TV sin tocar el crossfade, la calidad se puede limitar y el panel de estadísticas muestra datos reales.
**Riesgos:** el grafo de Web Audio (un nodo mal conectado deja la música en silencio): primero pruebas con el servidor de pruebas; límites de `Equalizer` según el televisor.

---

## Parte 3 · La TV se pone al día y la biblioteca se afina

**Estado (2026-11-25): construida a medias en la rama `feature/ass-subtitles` (sin commit).** Hecho: modo niños en la TV (filtro en el único sitio que crea tarjetas, con una prueba que falla si una lista se salta el filtro; exige PIN), búsqueda por voz, búsqueda en Ajustes, y progreso por temporada en web y TV. Ya existían antes: las novedades (fila *New since your last visit*), *Next up* y *Coming up* en la web, así que *Novedades de mis series* no se rehízo. **Cerrado después (parte 5 de la 2.1, 2026-11-26):** la segunda línea de subtítulos en la TV (el texto se lee del servidor como WebVTT y la app lo dibuja arriba; el idioma se recuerda por serie; no con un `.ass` con estilo) y *fijar colecciones / unir Continuar y Siguiente* (campos `mergeContinue` y `pinned` en la distribución del inicio, en la web, la TV, la sincronización y la copia en el servidor).

### 3A · Segunda línea de subtítulos en la TV
- Un segundo `SubtitleView` propio encima del vídeo con su pista (formato texto); color y posición propios; el idioma se recuerda como en la web (`SeriesTracks.kt`, por serie). ExoPlayer solo pinta una pista de texto, por eso va aparte.
- Menú: "Segundo subtítulo" bajo el primero. Se desactiva si el primero es un `.ass` con estilo (se dice).

### 3B · Modo niños en la TV
- El filtro por clasificación de edad que ya tiene la web (`core/parental.ts`) se porta a la capa de peticiones de la TV (`JellyfinRepository`/`AuthorizedHttp`): se pide al servidor que deje fuera lo que pase de la clasificación y se **vuelve a comprobar cada respuesta**; sin clasificación = oculto.
- Se activa por perfil (perfiles y PIN ya existen): un perfil "Niños" con clasificación máxima y PIN para salir.
- Antes de activarlo se comprueba que el servidor da `OfficialRating` (como en la web). Prueba que recorre todas las pantallas.

### 3C · Búsqueda por voz y búsqueda en Ajustes (TV)
- Voz: botón de micrófono en el campo de búsqueda con `RecognizerIntent`; si el televisor no tiene reconocimiento, el botón no aparece.
- Ajustes: campo que filtra los ajustes por nombre y salta a su sección (la web tiene `settingsIndex.ts`; se hace la lista equivalente en Kotlin).

### 3D · Biblioteca (web y TV)
1. **Progreso por temporada** en la página de serie: barra por temporada, "X de Y vistos" y el siguiente episodio fijo arriba. Se comprueba antes qué enseña hoy `SeriesPage.tsx` y `DetailScreen.kt` y solo se añade lo que falta.
2. **Novedades de mis series:** episodios nuevos de series en curso desde la última visita (el `lastVisit` por usuario ya existe), como fila del inicio y avisos en el menú; se une a `NewRows.tsx`.
3. **Fijar colecciones** en el inicio y **unir "Continuar" con "Siguiente"** (opcional, desactivado por defecto), dentro de las filas configurables (`homeLayout.ts` / `Appearance.kt`); entra en la sincronización.

### Pruebas
- Unitarias: filtro por clasificación en todas las rutas de la TV, "sin clasificación = oculto", orden de las filas con colecciones fijadas, cálculo de progreso y de novedades.
- e2e web: progreso y novedades. TV JVM: filtro y ajustes. Paridad de textos en cinco idiomas.

**Hecho cuando:** un perfil niños de la TV no muestra nada por encima de su clasificación en ninguna pantalla, hay segunda línea de subtítulos, búsqueda por voz y en Ajustes, y las series y el inicio muestran progreso y novedades.
**Riesgos:** el modo niños toca todas las listas (un solo filtro, llamado desde todas partes); el reconocimiento de voz depende del televisor.

---

## Parte 4 · SyncPlay en la TV y salida de la 2.0.0

**Estado (2026-11-25): construida en la rama `feature/ass-subtitles` (sin commit).** SyncPlay en la TV con las reglas de la web (`data/SyncPlay.kt`, con 16 pruebas: reductor del grupo, reloj, comandos y deriva), llamadas y mensajes del servidor en el repositorio, un controlador (`SyncPlayController`), el reproductor que manda sus pausas, juegos y saltos al grupo y le dice cuándo está listo, y un diálogo *Ver juntos* en la ficha del título. Versión subida a 2.0.0 (web y TV; el contenedor sigue en 0.4.0), `CHANGELOG` y README al día. **Sin hacer:** capturas nuevas (necesitan que apruebes un código de Quick Connect), probarlo con un servidor real y un segundo dispositivo, cola de varios títulos.

**Auditoría corta de lo añadido en 2.0** (sin hallazgos altos):
- `.ass` en la web: el guion se limita a 8 MB y las fuentes a 24 MB cada una, 96 MB en total y 40 fuentes; libass trabaja con sus límites de memoria y de glifos por defecto (128 MB, 3.000), no busca fuentes en internet (`queryFonts: false`), todo se sirve de la propia app y las fuentes se piden con la cabecera de autorización solo al servidor de la sesión.
- Modo niños en la TV: el único sitio que crea tarjetas rechaza un título bloqueado y una prueba lee el código para impedir listas que se salten el filtro; se desactiva con PIN y no se puede quitar el PIN mientras está activo; sin clasificaciones del servidor no se activa. Límite conocido: protege el uso de esa TV, no sustituye la clasificación máxima de la cuenta en Jellyfin.
- SyncPlay en la TV: un mensaje del grupo no puede hacer esperar al televisor más de 30 s (*corregido durante la auditoría*: antes un reloj equivocado podía dejarlo esperando sin límite); un título bloqueado por el modo niños no se abre aunque el grupo lo pida; las posiciones se acotan al reproducir. Pendiente de probar con un servidor real.
- Búsqueda por voz: solo escribe lo oído en el cuadro de búsqueda; no pide permiso de micrófono (lo hace el reconocedor del televisor).
- Panel de información y ecualizador: solo leen el reproductor y el audio; nada se envía.

### 4A · SyncPlay en la TV
- La web ya habla el protocolo (`core/syncplay.ts`, 303 líneas, con pruebas y un servidor de pruebas que lo imita). En la TV se escribe el equivalente en Kotlin con el mismo comportamiento: crear o unirse a un grupo, pausa/play/salto sincronizados, y espera de todos antes de empezar.
- **Reloj:** estimar el desfase con el servidor (tiempo de ida y vuelta) antes de sincronizar; corregir deriva pequeña con velocidad ligeramente distinta y saltar si la deriva es grande (la web solo corrige al pausar, buscar o bufferizar; aquí se mejora en la TV y, si va bien, se lleva a la web).
- **Reconexión:** si el socket cae, se vuelve a unir al grupo sin cortar el vídeo.
- **Pantalla:** un botón "Ver juntos" en la ficha y en el reproductor; lista de grupos, crear, salir; quién está dentro. Con el mando, sin teclado.
- **Spike primero:** comprobar, con el servidor de pruebas y con un Jellyfin 12.x, la secuencia de eventos y el comportamiento de `Ready`/`Buffering`.
- Fuera de esta parte: cola de varios títulos (cada título es su propia cola, como en la web).

### 4B · Salida de la 2.0.0
1. Repaso final de paridad web/TV (tabla de `PRODUCT.md` y READMEs al día: `.ass`, ecualizador, volumen parejo, calidad, modo niños TV, SyncPlay TV).
2. **Auditoría corta** de lo añadido (seguridad: el WASM y el worker, los adjuntos de fuentes, el filtro de niños, SyncPlay), con el mismo método de las anteriores, y correcciones.
3. Capturas nuevas para el README (pantallas de ecualizador y de subtítulos con estilo), con el mismo flujo de siempre (Playwright en la web y el emulador de pruebas para la TV).
4. `CHANGELOG`, versión 2.0.0 en web, TV y contenedor (si no cambia, el contenedor sigue en 0.4.0), y el PR de release.

### Pruebas
- Web: sin cambios de protocolo (las pruebas existentes). TV JVM: máquina de estados de SyncPlay, estimación del reloj, reconexión; prueba de contrato con el servidor de pruebas.
- Dos clientes (web y TV simulada) en el mismo grupo.

**Hecho cuando:** web y TV comparten un grupo de SyncPlay sin desfase notable, la auditoría no deja nada alto abierto y el release 2.0.0 está en el PR.
**Riesgos:** reloj y reconexión en redes con latencia; es la parte más grande: si pesa demasiado, se separa y sale como 2.0.1 sin retrasar las otras tres.

---

## Decisiones

| # | Decisión | Mi propuesta |
|---|---|---|
| D1 | `.ass` en la TV: lector SSA de Media3 primero o libass nativo desde el principio | Media3 primero, medir con pistas reales y decidir después |
| D2 | Ecualizador: ¿web y TV, o solo web? | Los dos; en la TV oculto si el televisor no lo ofrece |
| D3 | Qué parte primero | **Parte 1** (`.ass`), que es la que más querías, y luego 2, 3 y 4 |
| D4 | SyncPlay en la TV: ¿dentro de 2.0.0 o como 2.0.1? | Dentro, pero separable si pesa |

## Fuera de esta versión

SDK de módulos, Tube, Chromecast y AirPlay, app móvil, DVR, un segundo reproductor, Google Play. Y lo de 2.1 (partir `AppViewModel`, prueba instrumentada, seguridad de cadena de suministro, rendimiento) y 2.2 (módulos), que ya están en `ROADMAP-2.x.md`.
