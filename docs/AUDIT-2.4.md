# Jellyflix: auditoría para la 2.4

**Fecha:** 23 de diciembre de 2026 · **Punto de partida:** la 2.3.0 publicada · **Rama:** `polish/2.4` (sin publicar)

**Qué se revisó:** diseño, facilidad de uso, accesibilidad, rendimiento y seguridad de la app de TV, la web (escritorio y teléfono) y el contenedor de módulos, incluido lo que quedó fuera de la auditoría anterior (`TV-VISUAL-PLAN.md`): Módulos, Match, Retro TV, Seerr, el mando desde la web, Wrapped y Salud de la biblioteca.

**Cómo:** recorrido en el emulador de Google TV (1920×1080) y en el navegador, lectura del código y las pruebas del proyecto. La sección 6 dice qué **no** se pudo comprobar.

Prioridad: **P1** se nota en cada sesión · **P2** se nota al mirar con atención · **P3** acabado. Tamaño: **S** horas · **M** uno o dos días · **L** más.

---

## 1. Puntuación

Heurísticas de Nielsen, de 0 a 4. Es una valoración de diseño, no una medida: sirve para comparar con la anterior (TV: 25, y 32 al publicar la 2.3.0).

| # | Heurística | TV | Web | Qué falta para el 4 |
|---|---|---|---|---|
| 1 | Se ve en qué estado está | 3 | 3 | Seguir afinando las esperas: decir qué se espera, no solo que se espera |
| 2 | Habla como la gente | 4 | 4 | |
| 3 | Control y libertad | 3 | 3 | TV: volver a una ficha sube al principio (4.1). Web: con teclado, volver deja el foco al principio de la página (4.3) |
| 4 | Consistencia | 4 | 3 | Web: quedan pestañas hechas a mano, y en cuatro no funcionan las flechas del teclado (4.5) |
| 5 | Evita errores | 3 | 3 | Marcar como visto borra el punto donde ibas y no se puede deshacer (4.4) |
| 6 | Reconocer, no recordar | 3 | 4 | TV: los botones redondos solo dicen su nombre con el foco encima |
| 7 | Rapidez para quien ya sabe | 3 | 4 | TV: sin velocidad de reproducción y sin escribir desde el teléfono (sección 5) |
| 8 | Estética | 4 | 3 | Web: Administración va un paso por detrás de Módulos (4.6) |
| 9 | Recuperarse de un error | 3 | 3 | Decir siempre qué hacer después, no solo qué falló |
| 10 | Ayuda | 3 | 3 | |
| | **Total** | **33 / 40** | **33 / 40** | |

---

## 2. Fallos encontrados y arreglados

No son de estilo: algo no funcionaba.

| Dónde | Qué pasaba | Ahora |
|---|---|---|
| Retro TV, TV y web | Salir de un canal dejaba la película en «Seguir viendo». Había dos causas: un programa empezado se apuntaba como «visto hasta 0», y la posición se reponía a los 1,5 s, antes de que Jellyfin terminara de anotar la parada y la pisara | Se apunta desde el minuto en que entras y se repone cuando el servidor confirma la parada |
| Retro TV, TV | «Empezar de nuevo» en un canal tomaba la posición del canal como si fuera la tuya | Se conserva la que tenía el título antes del canal |
| Mando en la web | Después de Detener, o al acabar el título, la barra decía «Empezando…» para siempre | Se despide sola, y avisa si nada llega a empezar |
| TV, volver de una ficha | Abrir una tarjeta del final de una fila y volver dejaba la fila al principio y **el foco en ninguna parte** | Cada fila recuerda su sitio y el foco vuelve a la misma tarjeta, al mismo botón del banner o a la tarjeta del canal. Si ya no existe, va al primer control |
| TV, Búsqueda | Volver de un resultado abría el teclado encima de los demás | Vuelve al resultado. «Abajo» desde el campo cae en el primero, no en el del medio |
| TV, PIN | Atrás no cerraba la pantalla del PIN y el foco pasaba a lo que había debajo | Es una ventana propia: Atrás la cierra y el foco no se escapa |
| TV, menú lateral | En Música, abrir el menú subía la página al principio y se perdía el sitio | La página no se mueve y «derecha» vuelve al álbum |
| Módulos, canales rápidos | Todos los canales creados de una vez salían azules | Cada uno con su color |
| Web, fechas y horas | En español se leía «Wed 08:00 AM» | Fechas, horas y números en el idioma de la app |
| Match | Al final de una partida larga podía decir que no quedaban películas cuando sí quedaban: las ya repartidas llenaban la respuesta del servidor | Se piden de más para que quepan |
| Match y canales rápidos | Con algunas versiones de Jellyfin la lista de géneros llegaba vacía | Se pregunta por las dos vías que ofrece Jellyfin y se juntan |
| Web, Salud | «6 episodes missing» sin traducir | Traducido a los cinco idiomas |

---

## 3. Diseño, seguridad y rendimiento: qué se hizo

### TV
- **Módulos:** inicio nuevo, Retro TV con lo que hay en pantalla en imágenes y una guía por horas.
- **Match:** se elige primero cómo votar (con este mando o con los teléfonos), cartas grandes, deshacer, y salida cuando no hay acuerdo.
- **Reproductor:** audio, subtítulos, capítulos, episodios y guía en un mismo panel lateral. Si tarda, lo dice.
- **Música:** las filas se detienen con su título a la vista, como en Inicio.
- **Menú lateral:** el fondo es más oscuro bajo los iconos y los nombres; antes una carátula clara los tapaba.
- **Ficha:** la línea de datos muestra solo piezas enteras (antes «Termina a las» se cortaba sin la hora).
- **Buscador de Ajustes:** entiende otras palabras («audio», «letras», «niños») y dice cómo empezar.
- **Campos de texto:** pasar por encima ya no abre el teclado; lo abre OK.

### Web
- **Módulos, Retro TV, Match, Seerr, Wrapped y Salud** rediseñados con los mismos componentes (`.choice`, `.check`).
- **Barra del mando** nueva, con controles de tamaño táctil. Se carga solo cuando hace falta.
- **Cabecera:** cerrar sesión es un icono con nombre accesible y la búsqueda tiene su lupa.
- **Temporadas:** la marca de «vista» es un icono y el lector de pantalla también lo dice.

### Seguridad
- 14 avisos en herramientas de desarrollo de la web (2 críticos) → **0**. Las dependencias que llegan al usuario ya estaban a 0, también en módulos.
- No se tocaron permisos, sesiones ni la política de contenido (CSP).

### Rendimiento
- Web: 244,3 kB de JavaScript en la primera pantalla (límite 250) y 23,0 kB de CSS (**límite 23,0**).
- TV: APK de unos 9,1 MB.

---

## 4. Lo que queda por mejorar

| # | Pr. | Qué | Por qué | Cambio | Tam. |
|---|---|---|---|---|---|
| 4.1 | **P1** | TV: **volver a una ficha** (desde un actor, un álbum o una película relacionada) sube al botón Reproducir | Es el mismo problema que ya está resuelto en las secciones; en las fichas sigue | Guardar el estado de cada página abierta y pedir el foco del botón solo la primera vez (`DetailScreen`, `BookDetail`, `MusicPages`) | M |
| 4.2 | **P1** | **Capturas del README** de la TV: enseñan el diseño anterior a la 2.3 | Es lo primero que ve quien llega al proyecto | Repetir las 12 con contenido libre de derechos | S |
| 4.3 | **P2** | Web: **volver con el teclado** | Al cambiar de página el foco va siempre al principio del contenido, también al volver. La página recuerda el desplazamiento, pero no la tarjeta | Al volver, enfocar la tarjeta de la que se salió (`usePageFocus.ts`) | S |
| 4.4 | **P2** | TV y web: **deshacer «Marcar como visto»** | Un toque de más borra el punto donde ibas. Quitar la marca no lo devuelve | Un aviso con «Deshacer», como el que ya hay al ocultar un título, que reponga también la posición | S |
| 4.5 | **P2** | Web: **pestañas** | Hay 7 grupos hechos a mano. Las flechas funcionan en Ajustes, Administración y el editor de títulos, y no en Temporadas, Episodios del reproductor, Retro TV ni Seerr | Un componente `Tabs` con flechas, Inicio y Fin, usado en los 7 | S |
| 4.6 | **P2** | Web: **Administración** | Por línea de código usa cerca de un 50 % más de texto pequeño y de bordes que Módulos. Es una medida del código: no se rediseñó ni se repasó pantalla a pantalla | Las filas y los grupos de Módulos, un título por grupo y las notas junto a su control | M |
| 4.7 | **P2** | Web: **CSS en el límite** | La próxima pantalla no cabe en el presupuesto | Pasar las cadenas repetidas de clases a las clases comunes, en vez de subir el límite | M |
| 4.8 | **P2** | TV: **nombres de los botones redondos** | Visto, favorito, me gusta… solo se leen con el foco encima | Mostrar el nombre de todos cuando el foco entra en la fila | S |
| 4.9 | **P2** | TV: **archivos al límite** | `AppViewModel.kt` está en su tope (2520 líneas) y `PlayerScreen.kt` ronda las 1000: lo siguiente ya no cabe | Sacar las listas y colecciones a su propio controlador, como Música o Módulos | M |
| 4.10 | **P2** | **Vídeo en las pruebas** | Las pruebas de reproducción de la web necesitan `ffmpeg` y no corren en un equipo sin él | Un vídeo de prueba de unos segundos ya hecho, dentro del repositorio | S |
| 4.11 | **P3** | TV: **salvapantallas** | Usa colores sueltos en vez de los del tema | Usar los de `Theme.kt` | S |

---

## 5. Funciones nuevas que valdrían la pena

Ninguna está hecha. Se comprobó en el código que no existen ya, y todas usan lo que Jellyfin o Android ofrecen: sin servicios de fuera.

| # | Función | Qué resuelve | Cómo | Tam. |
|---|---|---|---|---|
| 5.1 | **Escribir en la TV desde el teléfono** | Escribir con el mando es lo más lento de la app | La web ya maneja la TV. Con un campo de búsqueda abierto en la TV, el mando de la web enseña un cuadro de texto y lo manda con la orden `SendString` de Jellyfin | M |
| 5.2 | **«¿Por dónde iba?»** | Volver a una serie semanas después sin recordar nada | Si pasaron más de dos semanas, antes de reproducir se muestra el último episodio visto con su sinopsis y cuándo fue. Un OK sigue adelante | S |
| 5.3 | **Velocidad de reproducción en la TV** | La web la tiene y la TV no | Una fila más en el panel de audio, recordada por serie. Se apaga al ver juntos | S |
| 5.4 | **Voces claras y modo noche en la TV** | Diálogos bajos y explosiones altas | Efectos de audio de Android sobre el vídeo. Límite real: no actúa si el sonido sale sin decodificar hacia una barra o un receptor, y habría que decirlo ahí | M |
| 5.5 | **«Tengo 40 minutos»** | Elegir por el tiempo que hay | Un filtro de duración en Películas y Series que cuenta lo que **falta** de lo empezado. Match ya filtra por duración | S |
| 5.6 | **Wrapped en la TV** | El resumen del año se disfruta en el sofá | Seis u ocho pantallas a sangre con los datos que ya calcula el contenedor | M |

**Descartado por ahora:** más juegos o módulos nuevos, un segundo reproductor, y Chromecast o AirPlay (exigen depender de servicios de fuera).

**Orden recomendado para la 2.4:** 4.1 a 4.5 (casi todas pequeñas), después 5.2 y 5.3, que se usan cada semana, luego 5.1, y al final el resto.

---

## 6. Qué se comprobó y qué no

| Prueba | Resultado |
|---|---|
| Web: tipos, lint, pruebas unitarias (1035), compilación y presupuesto | Pasa. Una prueba de Ajustes falló una vez y no se repitió en las cinco ejecuciones siguientes; causa sin determinar |
| Módulos: tipos, contrato y pruebas (164) | Pasa |
| TV: pruebas unitarias (358), lint y compilación de publicación | Pasa |
| Web: pruebas de navegador (e2e) | Fallan las de reproducción, por falta de `ffmpeg` en el equipo. Otras cuatro pasaron al ejecutarlas solas. No se repitieron después de los últimos cambios; en GitHub pasan todas |
| TV: pruebas en un emulador (`connectedDebugAndroidTest`, 5) y arranque de la versión de publicación | Pasa en un emulador limpio de este equipo. En GitHub nunca habían llegado a ejecutarse: el emulador no encontraba el televisor virtual y el trabajo esperaba 45 minutos |

**Sin comprobar en pantalla:**
- El arreglo de Retro TV en la web. Está cubierto por pruebas unitarias; en la TV sí se vio funcionando.
- «Empezar de nuevo» en un canal con un título a medias (hay prueba unitaria).
- Seerr, TV en directo y el inicio de sesión en la TV.
- El aviso del mando cuando nada llega a empezar.
- La TV con «Quitar animaciones» activado, y cualquier televisor real.
