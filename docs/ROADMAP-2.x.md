# Roadmap 2.x y revisión de Jellyflix

> **Estado (2026-11-30): la 2.0, la 2.1 (con su parte 5) y la 2.2 están construidas y verificadas, sin publicar.** Lo que se hizo y lo que quedó pendiente está en [PLAN-2.0](PLAN-2.0.md), [PLAN-2.1](PLAN-2.1.md) y [PLAN-2.2](PLAN-2.2.md). Este documento queda como el origen de esos planes.
>
> Escrito el 2026-11-25 sobre la 1.8.1, después de revisar web, TV y contenedor de módulos. Era una propuesta para decidir. Reemplaza la primera versión de este documento (que incluía un SDK de módulos, Tube, Trivia y cosas ya hechas; todo eso se quitó).
>
> Criterio: mejorar lo que ya existe y añadir solo funciones técnicas o arreglos que valgan la pena. Los módulos nuevos van al final.

## 1. Cómo está hoy (comprobado hoy)

| Comprobación | Resultado |
|---|---|
| Pruebas unitarias de la web | 980 pasan, 5 omitidas, 107 archivos |
| Typecheck de la web y de `core/` | Limpio |
| Pruebas del contenedor de módulos | 135 de 135 |
| `npm audit` (lo que se distribuye): web y contenedor | 0 vulnerabilidades |
| `TODO`/`FIXME` en el código propio | Ninguno relevante |
| CI | Web (tipos, lint, pruebas, build, tamaño), e2e en Chrome, TV (pruebas, lint, build debug y release), contenedor, seguridad |

No ejecuté hoy las pruebas de la TV (Gradle), ni los e2e, ni Docker. Lo que digo de la TV viene de leer el código.

## 2. Lo que ya existe (no se repite en el plan)

Lo comprobé en el código antes de listar nada:

- **Música (web):** sin pausa entre pistas (gapless), crossfade y temporizador de sueño (`platform/web/musicPlayer.ts`). **TV:** temporizador de sueño y letras.
- **Reproductor (web):** velocidad, PiP, bloqueo de pantalla activa, episodios, capítulos, saltar intro/recap/créditos, subtítulos con sincronización, búsqueda de subtítulos en línea, segunda línea de subtítulos.
- **Reproductor (TV):** cambio de frecuencia de pantalla (`ui/PlayerExtras.kt`), pasar audio por HDMI, `MediaSession`, pausa al salir de la app, reintento si se corta una conversión, búsqueda de subtítulos, trailers.
- **Otros:** perfiles con PIN en TV y web, varios servidores, descubrimiento del servidor, "¿Sigues viendo?", temporizador de sueño del vídeo, ocultar títulos, sincronización de ajustes, salvapantallas, Watch Next, cinco idiomas en ambas apps.

Una duda mía: dijiste que ya tienes ecualizador. En el código **no encontré ninguno** (ni en web ni en TV) ni normalización de volumen por ReplayGain. Si lo tienes en otra rama o con otro nombre, dime dónde y lo quito del plan.

## 3. Hallazgos de la revisión

Ordenados por lo que más valor da corregir. "Lectura" = lo vi en el código, no lo ejecuté.

| # | Área | Hallazgo | Cómo lo sé |
|---|---|---|---|
| R1 | Web y TV | **Los subtítulos `.ass` pierden su estilo** (colores, posición, tipografías, efectos): el servidor los convierte a WebVTT y la TV pide `TEXT_VTT`. Afecta sobre todo al anime | Lectura (`subtitleSync.ts`, `PlayerScreen.kt:175`) |
| R2 | TV | **`AppViewModel.kt` creció a 2.518 líneas y 113 funciones** (eran 2.456 tras el audit); `JellyfinRepository.kt` 1.796; `PlayerScreen.kt` 1.027. Cada cambio toca los mismos archivos | Medido |
| R3 | TV | **No hay pruebas instrumentadas** (no existe `androidTest`): la CI compila el release con R8 y corre pruebas JVM, pero nadie arranca la app ni abre un reproductor. Un error de R8 solo visible al ejecutar llegaría a un release | Lectura |
| R4 | Música | **No hay ecualizador ni normalización de volumen.** Jellyfin ya da la ganancia de cada pista (`NormalizationGain`), así que se puede usar sin calcular nada | Búsqueda en código |
| R5 | TV | **Faltan en la TV** cosas que la web ya tiene: segunda línea de subtítulos, modo niños, SyncPlay, Seerr, búsqueda dentro de Ajustes, búsqueda por voz | Lectura |
| R6 | Retro TV | **La restauración de la posición solo está en la web.** Si un canal se cierra a medias en la TV, el título queda movido en Jellyfin (M6 del audit, mitad pendiente) | Lectura |
| R7 | TV | El token viaja en redirecciones que el propio servidor envíe (B9), y no hay forma de evitarlo sin una fuente de datos propia | Lectura |
| R8 | Repositorio | 11 propuestas de Dependabot sin atender, 23 ramas locales (4 con commits que no están en `origin`), y la clave de firma solo está en un equipo (`signing/jellyflix.jks`) | Medido |
| R9 | Web | La primera pantalla pesa unos 234 kB de un techo de 256: queda poco margen. Cualquier función nueva debe cargarse a demanda | Medido (audit) |
| R10 | Versiones | Siguen escritas a mano: `versionName` de la TV y los `package.json` | Lectura |
| R11 | TV | Arranque en frío sin Baseline Profile (aplazado en el audit por riesgo de build) | Lectura |

No encontré fallos de seguridad nuevos. Lo que quedaba de los dos audits (A1-A3, M1-M9, B1-B12) está corregido salvo R6, R7 y R8.

## 4. Las tres versiones, en el orden en que se harían

Los módulos nuevos van al final, como pediste.

### 2.0 · Reproductor y paridad

Tema: lo que se ve y se oye cada día, y que web y TV digan lo mismo.

| # | Ítem | Tamaño | Notas |
|---|---|---|---|
| 2.0.1 | **Subtítulos `.ass` con estilo, en web y TV** (R1) | L | **Web:** renderizador libass compilado a WebAssembly, servido desde la propia app y cargado solo cuando hay una pista `.ass`; la política de seguridad ya permite `wasm-unsafe-eval` y workers locales. **TV:** primero el lector SSA de Media3 (sin dependencias nuevas); libass nativo solo si no basta. Se pide al servidor el `.ass` original y, si algo falla, se vuelve a WebVTT como hoy. Las fuentes incrustadas del MKV son la parte difícil |
| 2.0.2 | **Música: ecualizador y normalización de volumen** (R4) | M | Web con filtros de Web Audio (ya hay un grafo para el crossfade); TV con los efectos de audio de Android. Normalización con `NormalizationGain` de Jellyfin; ajustes en Reproducción |
| 2.0.3 | **Segunda línea de subtítulos en la TV** (R5) | M | Render propio encima del vídeo; el recuerdo por idioma ya existe en la web |
| 2.0.4 | **Modo niños en la TV** | M | Perfiles y PIN ya existen; falta el filtro por clasificación en las peticiones de la TV |
| 2.0.5 | **SyncPlay en la TV** | L | Es la función más pedida para Android TV en el foro de Jellyfin. La web ya tiene el protocolo; hay que adaptar el reloj y la reconexión |
| 2.0.6 | **Búsqueda por voz y búsqueda dentro de Ajustes en la TV** | S | Cierran las dos diferencias restantes del punto R5 |
| 2.0.7 | **Elegir la calidad del vídeo cuando el servidor tiene que convertirlo** ("un flujo más pequeño") | S | Ya mostramos por qué se convierte; falta dejar elegir |
| 2.0.8 | **Estadísticas del reproductor** (códec, bitrate, fotogramas perdidos, por qué se convierte) | S | Útil para quien se pregunta por qué un archivo "va a tirones" |
| 2.0.9 | **Página de serie con progreso por temporada** y siguiente episodio fijo arriba | S | Comprobar antes qué muestra hoy `SeriesPage.tsx` |
| 2.0.10 | **Novedades de mis series** (episodios nuevos desde la última visita) | M | Ya hay filas de novedades (`NewRows.tsx`); se une con las series que sigues |
| 2.0.11 | **Fijar colecciones en el inicio y unir "Continuar" con "Siguiente"** (opcional) | S | Encaja en las filas configurables |

### 2.1 · Solidez: código, pruebas, seguridad y rendimiento

Tema: que seguir añadiendo cosas no rompa lo que hay.

| # | Ítem | Tamaño | Notas |
|---|---|---|---|
| 2.1.1 | **Partir `AppViewModel` y `JellyfinRepository`** (R2): música, perfiles y reproducción, uno por vez, con el patrón de `ModulesController` y `LiveTvController` | M-L | Sin cambiar comportamiento; cada paso con sus pruebas JVM |
| 2.1.2 | **Prueba de humo instrumentada en CI** (R3): arrancar la app en un emulador, iniciar sesión contra el servidor de pruebas y abrir un reproductor | M | Atrapa errores de R8 y de arranque |
| 2.1.3 | **Restaurar la posición de Retro TV en la TV**, también al cerrar la página en la web (`pagehide`) (R6) | S | |
| 2.1.4 | **Seguridad:** `JELLYFLIX_STRICT_CSP` activo en la imagen oficial; revisar R7 (fuente de datos propia que no repita cabeceras); nueva auditoría de lo añadido en 2.0 | M | Mismo método de las dos anteriores |
| 2.1.5 | **Cadena de suministro:** firmar las imágenes y adjuntar un SBOM a cada release; atender Dependabot (R8) por lotes: parches y acciones primero, TypeScript, Vitest y pdf.js una a una con el e2e | M | |
| 2.1.6 | **Copias de seguridad:** de la clave de firma (a mano, dos sitios) y de `modules.db` con un script comprobado | S | |
| 2.1.7 | **Rendimiento web:** vigilar el presupuesto (R9), precargar la pantalla siguiente y medir el arranque en CI | M | |
| 2.1.8 | **Rendimiento TV:** Baseline Profile y revisión de la caché de imágenes y de la memoria en rejillas largas (R11) | M | Exige un módulo nuevo de Gradle |
| 2.1.9 | **Versión única:** una sola fuente para web, TV y contenedor, y el changelog comprobado en CI (R10) | S | |
| 2.1.10 | **Matriz de servidores** (Jellyfin 10.10, 10.11, 12.x) con el servidor de pruebas, y limpieza de ramas viejas (R8) | M | |
| 2.1.11 | **Accesibilidad y teclado:** repaso con el axe actual a las pantallas nuevas y foco del mando en TV | S | |

### 2.2 · Módulos (al final)

Tema: mejorar los tres que ya existen y añadir pocos y útiles. Sin SDK, sin Tube, sin juegos nuevos.

| # | Ítem | Tamaño | Notas |
|---|---|---|---|
| 2.2.1 | **Wrapped:** resumen anual y mensual de lo visto y escuchado, por persona y del hogar, con tarjetas para compartir | M | Usa Playback Reporting y las estadísticas propias; solo lectura |
| 2.2.2 | **Retro TV:** vista previa de la programación de esta noche al editar un canal, y fila "Ahora en TV" en el inicio | M | La vista previa hace visibles las reglas del canal |
| 2.2.3 | **Match:** guardar los finalistas "para otra noche" (lista de reproducción de Jellyfin del grupo) | S-M | |
| 2.2.4 | **Seerr en la TV:** buscar y pedir, y estado de la solicitud en la ficha | M | El módulo ya existe |
| 2.2.5 | **Salud de la biblioteca** (administradores, solo lectura): sin póster, sin subtítulos en tu idioma, duplicados, episodios que faltan, archivos que siempre se convierten | M | Reutiliza el cálculo de "por qué se convierte" |
| 2.2.6 | **Valoraciones externas** (TMDb, MDBList) con la clave guardada en el contenedor | S | Mismo patrón que la clave de Seerr |

## 5. Fuera del plan (por ahora)

SDK de módulos, Tube, Trivia, Noche de cine, Chromecast y AirPlay (exigen un script de Google y romper la regla de "nada fuera de tu servidor"), app móvil con descargas, DVR, un segundo reproductor (MPV), Google Play y política de privacidad. Cualquiera se puede retomar más adelante.

## 6. Lo que quiero que decidas

1. **`.ass` en la TV:** lector SSA de Media3 primero (más ligero, menos fiel) o libass nativo directo (fiel, APK más grande). Recomiendo empezar por Media3 y medir.
2. **Ecualizador:** ¿lo tienes ya en alguna parte? Si no, ¿lo quieres en web y TV o solo en web?
3. **SyncPlay en la TV (2.0.5):** es la pieza más grande de 2.0. ¿Dentro de 2.0 o pasa a 2.1?
4. **Orden:** ¿te sirve 2.0 → 2.1 → 2.2 (módulos al final)?
