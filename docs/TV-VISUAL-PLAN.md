# Jellyflix TV: plan de pulido visual

**Método:** solo revisión de diseño (el detector no aplica: es una plataforma nativa). Recorrido completo en el emulador GoogleTV_A14 (1920×1080, 960×540 dp) con la build "Jellyflix Dev", más lectura de `Theme.kt`, `Components.kt` y `TitleParts.kt`. Usé las skills impeccable (crítica + rúbrica), taste (lente anti-genérico) y ui-ux-pro-max (accesibilidad, foco, navegación).

**Alcance:** mejorar lo que ya existe. **Nada de funciones nuevas.** Cada cambio de abajo modifica cómo se ve, cómo se mueve o cómo se lee algo que ya está.

---

## 1. Puntuación (heurísticas de Nielsen, 0–4)

| # | Heurística | Nota | Por qué |
|---|---|---|---|
| 1 | Visibilidad del estado | 2 | El foco se ve bien en tarjetas y botones, pero la pista bajo los iconos queda vieja ("Remove from favorites" después de quitarlo) y la carga es un spinner suelto. |
| 2 | Coincidencia con el mundo real | 3 | Los textos son claros. Pero los géneros de libros salen crudos ("Imaginary places -- Juvenile fiction"). |
| 3 | Control y libertad | 3 | Atrás funciona y vuelve arriba. En Ajustes, Atrás no sube al inicio. |
| 4 | Consistencia y estándares | 1 | **Es el problema principal.** Hay 4 lenguajes de botón: `IconTextButton` (Inicio, películas, series), `Pill` (música, libros, ajustes, reproductor, búsqueda: 190 usos), `ChoiceTab` (bibliotecas) y `Choice` (ajustes). Además, el foco usa una píldora blanca en unos sitios y un anillo blanco en otros. |
| 5 | Prevención de errores | 3 | Es difícil equivocarse. Pero pulsar OK sobre el héroe reproduce al instante (no hay pausa ni confirmación, y es fácil caer ahí). |
| 6 | Reconocer en vez de recordar | 2 | Los iconos de acción (visto, favorito, me gusta, no me gusta) no tienen texto hasta recibir el foco. |
| 7 | Flexibilidad y eficiencia | 3 | El menú lateral compacto, las pestañas de orden y la búsqueda funcionan bien. |
| 8 | Estética y minimalismo | 2 | Inicio, película y serie ya se ven de calidad. Libro, audiolibro, álbum, búsqueda, ajustes y reproductor siguen pareciendo otra app. |
| 9 | Recuperarse de errores | 3 | Los mensajes del reproductor son humanos ("The server is converting this video for your TV."). |
| 10 | Ayuda y documentación | 3 | Las notas de ajustes son útiles. La nota "lee esto en la web" de los libros es un texto suelto, sin forma. |
| | **Total** | **25 / 40** | Subió desde la auditoría anterior (16/32 en otra escala). Lo que falta es **uniformidad**, no ideas. |

**Veredicto de especificidad:** las tres pantallas rediseñadas ya pasan la prueba de que "lo hizo una empresa". El resto delata que es un proyecto: botones genéricos de Material, campos de texto con muesca, paneles con borde y columnas de texto pequeño. Una persona nota la diferencia en cuanto pasa de una película a un álbum o al reproductor.

## 2. Lo que funciona (no tocar)

- **El héroe de Inicio:** logo del título, una línea de datos, dos líneas de sinopsis, Reproducir/Más info con icono y puntos de paginación. Es el estándar a copiar.
- **La página de película o serie:** logo grande, etiquetas de datos, botón principal + fila de iconos y fondo con degradado lateral.
- **El menú lateral compacto (72 dp):** al abrirse, el elemento con foco es una píldora blanca y la sección actual tiene el icono en acento. Es claro y sobrio.
- **Las tarjetas de episodio 16:9** con número + título en acento y una sinopsis de 2 líneas.
- **La rejilla de bibliotecas:** 6 columnas, el contador "N titles" a la derecha y las pestañas de orden en texto.
- **La tipografía Inter con escala fija** y un solo acento azul.

---

## 3. Hallazgos

Prioridad: **P0** rompe la experiencia · **P1** se nota en cada sesión · **P2** se nota al mirar con atención · **P3** acabado fino.

### P1-A. Estados "a medio scroll" (en todas las pantallas con cabecera)
**Qué se ve:**
- **Inicio:** al bajar a "Discover", queda una franja del héroe arriba, con trozos de los botones Play y More info.
- **Bibliotecas:** sobre las pestañas de orden asoma una mancha azul del botón Play del banner.
- **Película:** al bajar al reparto, el logo queda cortado por el borde superior.
- **Serie:** al bajar a los episodios, la fila de acciones queda partida.

**Por qué importa:** es la señal más clara de que el scroll no está diseñado. Las apps de TV de calidad tienen **dos posiciones** por cabecera: entera o fuera.

**Cambio:**
1. Crear en `MainScreen.kt` (junto a `KeepBelowTopBar`) un `BringIntoViewSpec` de "pivote", llamado `TvScrollSpec`:
   - Si el elemento con foco está en la cabecera, el desplazamiento es `0` (todo arriba).
   - Si no, el elemento se alinea para que **el título de su fila** quede en `ContentTop` (56 dp; con menú arriba, `TopBarHeight + 56 dp`).
   - Nunca debe quedar una posición intermedia.
2. Aplicarlo con `LocalBringIntoViewSpec` a la `LazyColumn` de `HomeScreen`, `LibraryScreen` y `DetailScreen` (VideoDetail y la serie).
3. El fondo de la cabecera (backdrop) se queda fijo detrás y **se oscurece** (alpha de 1 a 0,25 en 200 ms) cuando el foco sale de la cabecera, en lugar de desplazarse con el contenido. Así la imagen sigue dando ambiente sin dejar trozos de botones.
4. En la página de detalle, el bloque "logo + datos + sinopsis + acciones" sale entero, con fundido de 150 ms, al bajar a la primera fila.

### P1-B. Cuatro lenguajes de botón → uno
**Qué se ve:**
- `Pill` (gris o acento, solo texto, se vuelve blanco con el foco) en música, libros, audiolibro, búsqueda (Voice), ajustes, reproductor y en las tarjetas compactas de Discover.
- `IconTextButton` en el héroe y las páginas nuevas.

**Cambio:** en `TitleParts.kt`, convertir `IconTextButton` en el único botón con 4 variantes y la misma altura (48 dp), el mismo radio (completamente redondo) y el mismo foco:

| Variante | Reposo | Con foco |
|---|---|---|
| `Primary` | Acento, tinta `AccentInk` | Acento + anillo blanco de 3 dp + escala 1,05 |
| `Secondary` | `Surface3` | Blanco, texto negro, escala 1,05 |
| `Icon` (circular de 48 dp) | `Surface3` | Blanco, icono negro + pista de texto debajo |
| `Tab` (`ChoiceTab`) | Texto `TextDim`, sin fondo | Píldora blanca; si está seleccionada y sin foco, texto blanco + barra de acento de 3 dp debajo |

- `Pill` pasa a ser un alias de `Secondary` o `Primary` (mantiene su firma para no tocar 190 llamadas de golpe) y se migra pantalla por pantalla.
- Cada botón de acción que tenga un icono natural lo usa:
  - Listen y Play album → `ic_play`.
  - Shuffle → nuevo `ic_shuffle`.
  - Voice → `ic_mic` (como `Icon`).
  - Pause, Back 10 s y Forward 10 s → iconos (ver P1-E).

### P1-C. La pista de las acciones queda desactualizada
**Qué se ve:** después de quitar un favorito, la pista sigue diciendo "Remove from favorites" hasta mover el foco.

**Cambio:** en `ActionIcon` (`TitleParts.kt`), calcular la pista a partir del estado actual (`isFavorite`) en cada recomposición, no al recibir el foco. Además, al cambiar el estado:
- El icono hace un pulso de escala 1 → 1,15 → 1 en 180 ms.
- El icono relleno usa el acento.

Así el cambio de estado se ve sin depender del texto.

### P1-D. Detalle de libro y audiolibro (`ClassicDetail`)
**Qué se ve:**
- **Libro:** no hay portada ni autor. Los géneros salen crudos, el acento va en "Mark as read" (que no es la acción principal en TV) y hay una nota de texto suelta. Media pantalla está vacía.
- **Audiolibro:** el fondo es la portada (240 px) ampliada a 1920 px, así que se ve pixelada. Los tres botones son `Pill` de texto y no hay portada visible.

**Cambio (sin funciones nuevas: la misma información, mejor colocada):**
- **Composición:** portada a la izquierda (220×330 dp, `Corners.Card`, sombra suave). A la derecha, título (`Display`), autor (`Lead`, `TextSoft`), una línea de datos (año · duración · tipo) y luego la sinopsis (que ya existe en los datos del ítem).
- **Fondo:** la portada **desenfocada** (`Modifier.blur(60.dp)` en API 31+; en API 28–30, una versión de 32 px escalada con `FilterQuality.Low`) con un velo `Black 0.75`. Nunca se amplía la portada nítida.
- **Géneros:** en la vista se separan por `--` y `,`, se quitan los duplicados y se muestran como máximo 2, recortados a la primera parte ("Imaginary places").
- **Botones:**
  - Audiolibro: Listen = `Primary` con `ic_play`; Mark as listened y Favorito = `Icon` con pista, igual que en las películas.
  - Libro: Mark as read pasa a `Secondary`; la acción principal no existe en TV, así que no hay botón de acento.
- **La nota "se lee en la web":** se convierte en una línea con `ic_info` + texto `Small` `TextDim` bajo los botones, alineada con ellos.

### P1-E. El reproductor
**Qué se ve:**
- Un panel gris con borde de 1 px que flota sobre el vídeo.
- Seis píldoras de texto ("Pause", "Back 10 s", "Forward 10 s", "Audio and subtitles", "Chapters", "Sleep timer") y una séptima cortada en el borde.
- Barra de capítulos gris uniforme, título en peso normal y spinner azul solo en el centro.

**Cambio (`PlayerScreen.kt`):**
- **Fuera el panel con borde.** En su lugar, un degradado inferior (transparente → `Black 0.85` en el 40 % inferior) y otro superior suave (`Black 0.6` → transparente, 120 dp) para el título.
- **Arriba a la izquierda:** el título en `Headline` SemiBold; debajo, "S1 E2 · Capítulo 01" en `Small` `TextSoft`.
- **Fila de transporte centrada,** con botones `Icon` de 56 dp: retroceder 10 (`ic_replay_10`), reproducir/pausa (64 dp, `Primary`), avanzar 10 (`ic_forward_10`).
- **A la derecha, en la misma fila:** botones `Icon` para Audio y subtítulos (`ic_subtitles`), Capítulos (`ic_chapters`) y Temporizador (`ic_timer`). La pista con su nombre aparece debajo al recibir el foco, igual que en la página de película. Se acaba el desborde horizontal.
- **Barra de progreso:**
  - 6 dp de alto (10 dp con foco); lo reproducido en acento, el buffer en `Line` y lo pendiente en `Surface3`.
  - Las marcas de capítulo son huecos de 2 dp, no segmentos grises.
  - Con foco, un pulgar blanco de 16 dp y la miniatura o tiempo flotante encima, que ya existe.
- **Tiempos:** a ambos lados en `Small`, con cifras tabulares (`fontFeatureSettings = "tnum"`).
- **Carga:** un spinner con el título debajo ("Preparando Moana…"), centrado. Si aparece la nota de conversión, va bajo el spinner, no dentro de un panel.

### P2-A. Las tarjetas compactas de Discover (Inicio)
**Qué se ve:** en modo 3 columnas siguen las `Pill` viejas (Play / Details / ↻), los datos salen cortados ("starts …"), los pósters de serie salen recortados ("ender / en Movies") y la portada cuadrada de música deja un hueco.

**Cambio (`Discover.kt`, `PickTile` en modo compacto):**
- Imagen a la izquierda con **la proporción real del ítem**: póster 2:3 a 96×144, cuadrado 1:1 a 120×120, 16:9 a 160×90. El ancho del texto se ajusta.
- Título en `Lead` SemiBold, con 2 líneas como máximo. Los datos en `Small`, con 1 línea y solo 2 datos (año · tipo).
- Botones `IconTextButton` `Primary` (`ic_play`) + `Icon` (`ic_info`) + `Icon` (`ic_refresh`), los mismos que en el modo ancho.
- Toda la tarjeta comparte un fondo `Surface2` con `Corners.Panel`. Con foco en cualquier botón, la tarjeta sube a `Surface4`, para que se lea qué tarjeta está activa.

### P2-B. El marquee del título de las tarjetas
**Qué se ve:** cuando el título se desplaza, aparecen cortes feos ("Broken   Your He", "Blender Ope"). En el reparto, los nombres salen truncados ("Jason Statl").

**Cambio (`Components.kt`, `MediaCard`):**
- Mantener `basicMarquee`, pero con `initialDelayMillis = 1200`, `velocity = 40.dp`, `spacing = MarqueeSpacing.fractionOfContainer(1/3f)` y un **degradado de borde** (8 dp a cada lado con `drawWithContent` + `BlendMode.DstIn`) para que el texto se desvanezca en lugar de cortarse.
- Sin foco: 1 línea con elipsis. En las tarjetas de reparto: 2 líneas (nombre + personaje), centradas, sin marquee.

### P2-C. Filas con pocos elementos
**Qué se ve:** filas de 2 ítems ("Jump back into music", Series) que dejan 3/4 de la pantalla vacía. Las imágenes con el título incrustado repiten el título debajo.

**Cambio:**
- Si una fila tiene **3 ítems o menos**, se pintan en el tamaño grande (landscape 272×153) aunque la fila sea de pósters. Así la fila ocupa el ancho de forma natural. Es una regla de presentación, no una función nueva.
- Si el ítem tiene un `logoUrl` o la imagen es "Thumb" con título incrustado (lo indica Jellyfin con `ImageTags.Thumb`), se oculta el título bajo la tarjeta cuando no tiene foco y se muestra al recibirlo.

### P2-D. La etiqueta técnica es demasiado pequeña a 3 metros
**Qué se ve:** "1080p H264 · Spanish AC3 5.1 · 6 subtitle tracks" a 12 sp, el mínimo absoluto.

**Cambio:**
- `TypeSize.Tiny` pasa de 12 a **13 sp** (solo para insignias). `MetaTag` pasa a `Small` (14 sp) con un padding de 8×3 dp y un borde `Line`.
- Regla del sistema: en TV, **ningún texto que haya que leer baja de 14 sp.** 12–13 sp solo vale para insignias decorativas.

### P2-E. La página de álbum
**Qué se ve:**
- Portada grande arriba a la izquierda y, debajo, el título, el artista, el año y "5 songs" en 4 líneas separadas.
- Los botones Play album y Shuffle están **apilados**, y Shuffle queda cortado por el borde inferior.
- Las pistas a la derecha usan texto de 12–13 sp para el artista.

**Cambio (`MusicPages.kt`):**
- **Columna izquierda:** portada 260 dp, título en `Headline`, "Kevin MacLeod · 2014 · 5 canciones" en una sola línea `Small` `TextSoft`, y los botones **en fila** (`Primary` Play + `Secondary` Shuffle con icono). Todo cabe en 540 dp.
- **Lista de pistas:**
  - Filas de 56 dp. El número va en `TextDim` y, si la pista está sonando, se cambia por un icono de ecualizador en acento.
  - El título va en `Body` y el artista en `Small`.
  - Si todas las pistas son del mismo artista que el álbum, **se oculta** el artista por fila (ahora se repite 5 veces).
  - Con foco, la fila pasa a `Surface4` con `Corners.Small`, sin escalar.
- **Fondo:** la portada desenfocada con un velo, como en P1-D, para que la página tenga el color del disco en lugar de negro plano.

### P2-F. Resumen de música
**Qué se ve:** dos píldoras a la derecha de las pestañas (Mix of the day, Shuffle all songs en acento) compiten con ellas. La pestaña seleccionada sin foco usa un fondo azul oscuro, distinto de `ChoiceTab`.

**Cambio:**
- Las pestañas Overview / Albums / Artists / Playlists pasan a `ChoiceTab` (el mismo estilo que en Bibliotecas).
- Mix of the day y Shuffle all songs pasan a `Secondary` con icono, **ninguno en acento**. El acento se reserva para la acción principal de la tarjeta destacada.
- La tarjeta destacada usa el mismo `PickTile` ancho de Discover (fondo desenfocado de la portada en lugar de `Surface2` plano).

### P2-G. Búsqueda
**Qué se ve:**
- El campo es un `OutlinedTextField` de Material con la etiqueta en la muesca, lo que tiene aspecto de formulario web.
- "Voice" es una píldora de texto.
- El estado vacío es una línea gris.

**Cambio (`SearchScreen.kt`):**
- Un campo propio de 64 dp, `Surface3` con `Corners.Panel`, `ic_search` a la izquierda, texto en `Lead` y marcador "Películas, series, música y libros". Con foco, pasa a `Surface4` con un anillo blanco de 2 dp.
- El botón de voz es un `Icon` (`ic_mic`) **dentro** del campo, a la derecha.
- **Estado vacío:** un icono `ic_search` de 48 dp en `TextDim`, centrado en el área de resultados, con "Escribe un título para buscar en tu biblioteca" en `Lead`. Solo cambia la presentación de lo que ya existe.
- **Resultados:**
  - Las secciones usan `SectionTitle` con el número de resultados en `TextDim` ("Movies and series · 6").
  - Las filas de pósters usan el mismo tamaño que en Inicio (140×210), no 280×420. Ahora mismo los resultados son el doble de grandes que en cualquier otra parte.

### P2-H. Ajustes
**Qué se ve:** la fila de pestañas corta "Playback" y "Search" en los bordes. Las opciones son `Choice` genéricas y Atrás no vuelve arriba.

**Cambio (`SettingsScreen.kt`):**
- **Navegación:** las pestañas se sustituyen por una **lista vertical a la izquierda** (240 dp) con el icono y el nombre de cada sección (el patrón nativo de ajustes en Google TV). El contenido va a la derecha. Se acaba el corte horizontal.
- **Filas de ajuste:** 64 dp con el título en `Body`, el valor actual a la derecha en `TextDim` y la nota debajo en `Small`. Con foco, la fila pasa a `Surface4`.
- **Opciones dentro de una fila:** se usa `ChoiceTab`, no `Choice`.
- **Atrás:** desde el contenido vuelve primero a la lista de secciones. Desde la lista, sube al inicio y al menú. Es el mismo modelo que en Inicio.

### P2-I. El foco en las tarjetas de episodio y en las pestañas de temporada
**Qué se ve:** el anillo de foco del episodio queda pegado a la tarjeta de al lado porque escala sin margen. La pestaña de temporada con foco es una píldora blanca enorme comparada con las demás.

**Cambio:**
- `LazyRow` de episodios con `horizontalArrangement = spacedBy(20.dp)` (ahora es 12) y `contentPadding` vertical de 12 dp, para que la escala de 1,08 no choque.
- Las temporadas usan el `ChoiceTab` unificado de P1-B (texto + barra de acento si está seleccionada y sin foco).

### P3-A. Movimiento
- Crear `object Motion` en `Theme.kt` con:
  - `Fast = 150` (foco, pista)
  - `Base = 200` (cambio de cabecera, fundido de fondo)
  - `Slow = 300` (crossfade del héroe)
  - `EaseOut = CubicBezierEasing(0.2f, 0f, 0f, 1f)`
- Todas las animaciones del TV usan estos valores. Ahora mismo hay `tween` sueltos y por defecto.
- Las imágenes entran con un crossfade de 200 ms (`crossfade(200)` en el `ImageRequest` de Coil), nunca con un salto.
- Si el sistema pide menos animaciones (`Settings.Global.ANIMATOR_DURATION_SCALE == 0`), no hay escalas ni marquee, solo cambios de color.

### P3-B. Carga
- Sustituir los spinners de las páginas por **esqueletos** con la forma final: bloques `Surface2` con un brillo suave de 1,2 s. Aplica a:
  - El héroe: un bloque de 380×96 para el logo + 3 líneas.
  - Las filas: tarjetas vacías del tamaño correcto.
  - La rejilla de la biblioteca: 12 pósters vacíos.
- El spinner solo queda en el reproductor (P1-E).

### P3-C. Espaciado
- Crear `object Space` con `xs 4 · s 8 · m 12 · l 16 · xl 24 · xxl 36 · xxxl 56` y sustituir los valores sueltos por estos tokens. Ahora mismo hay 10, 14, 18, 22 y 44 dp mezclados.
- **Final de página:** toda `LazyColumn` acaba con `Spacer(56.dp)`. La página de película termina pegada al reparto.

### P3-D. Pequeños detalles
- **Contador de la biblioteca:** "2 titles" → "2 títulos", localizado con plurales (`plurals.xml`) en los 5 idiomas.
- **Puntos del héroe:** el punto activo anima su ancho (6 → 20 dp) en 300 ms en lugar de saltar.
- **El logo "JellyFlix" del menú abierto:** el wordmark usa el degradado morado del icono. Con taste, el color debe salir del material: se pasa el wordmark a blanco y se deja el color solo en el icono.

---

## 4. Personas

- **Ana, en el sofá (uso casual).** Abre la app, elige algo del héroe y lo ve.
  - Sufre: los estados a medio scroll (P1-A), el reproductor con aspecto de panel de control (P1-E).
  - Agradece: el héroe nuevo, sin cambios.
- **Marco, con una biblioteca grande.** Usa bibliotecas, filtros, búsqueda y ajustes.
  - Sufre: la búsqueda con pósters gigantes (P2-G), los ajustes con pestañas cortadas (P2-H) y los botones distintos en cada sección (P1-B).
- **Lucía, con poca visión, a 3 metros.**
  - Sufre: el texto de 12 sp (P2-D) y los iconos sin texto (P1-C).
  - Agradece: el anillo blanco de foco y el contraste alto que ya existen.

## 5. Recorrido emocional

| Momento | Hoy | Objetivo |
|---|---|---|
| Abrir la app | "Uy, qué bien" (héroe) | Igual |
| Bajar por Inicio | Duda (franja de héroe cortada) | Fluido, por filas |
| Entrar a una película | Muy bien | Igual, sin el logo cortado al bajar |
| Entrar a un álbum o libro | "Esto es otra app" | Misma familia que películas |
| Pulsar reproducir | Panel de herramientas | Cine: vídeo limpio, controles mínimos |
| Ajustes | Formulario | Ajustes nativos de TV |

## 6. Orden recomendado

Cada fase se compila, se instala en el emulador y se verifica con capturas antes de pasar a la siguiente.

| Fase | Contenido | Archivos | Riesgo |
|---|---|---|---|
| **1. Sistema** | P1-B (botón único), P3-A (Motion), P3-C (Space), P2-D (tamaños mínimos) | `Theme.kt`, `TitleParts.kt`, `Components.kt` | Bajo. `Pill` queda como alias |
| **2. Scroll** | P1-A (pivote y cabeceras enteras), P3-C final de página | `MainScreen.kt`, `HomeScreen.kt`, `LibraryScreen.kt`, `DetailScreen.kt` | Medio (foco). Hay que probar con el menú arriba y al lado |
| **3. Inicio** | P2-A, P2-B, P2-C, P3-D puntos | `Discover.kt`, `Components.kt`, `Hero.kt` | Bajo |
| **4. Detalle** | P1-C, P2-I, P1-D (libro y audiolibro) | `TitleParts.kt`, `DetailScreen.kt` | Bajo |
| **5. Reproductor** | P1-E | `PlayerScreen.kt` (1165 líneas: solo la capa de controles) | Medio. No tocar la lógica de reproducción |
| **6. Búsqueda y ajustes** | P2-G, P2-H | `SearchScreen.kt`, `SettingsScreen.kt` | Medio (ajustes cambia de navegación) |
| **7. Música** | P2-E, P2-F | `MusicScreen.kt`, `MusicPages.kt` | Bajo |
| **8. Carga** | P3-B (esqueletos) | `HomeScreen.kt`, `LibraryScreen.kt`, `DetailScreen.kt` | Bajo |

**Fuera de alcance:** Módulos, Seerr, TV en directo, Estadísticas, Perfiles e inicio de sesión. Heredan automáticamente el botón unificado de la fase 1 (por el alias de `Pill`), pero su composición no se toca.

## 7. Verificación por fase

- Capturas antes y después de cada pantalla tocada, en 960×540 dp, con el menú **al lado y arriba**.
- **Foco:** cada botón y tarjeta muestra el mismo foco. No queda ningún estado intermedio de scroll al recorrer cada pantalla con ↓ y ↑.
- **Contraste:** el texto sobre la imagen mantiene ≥ 4,5:1 (degradados actuales o más oscuros, nunca más claros).
- **Texto:** ninguno que haya que leer baja de 14 sp.
- **Atrás:** desde cualquier punto lleva arriba y luego al menú, como ahora.
