# Plan 2.2 · Módulos (2026-11-26, sin commit)

Tema (de `ROADMAP-2.x.md`): mejorar los tres módulos que ya existían y añadir pocos y útiles. Sin SDK, sin Tube, sin juegos nuevos.

## Hecho (primera tanda)

| # | Qué | Dónde |
|---|---|---|
| 2.2.6 | **Valoraciones externas.** Módulo nuevo `ratings` en el contenedor (`TMDB_API_KEY` y/o `MDBLIST_API_KEY`, que no salen del contenedor). `GET /v1/ratings/:type/:tmdbId` junta TMDb (su nota) y MDBList (IMDb, Rotten Tomatoes, Metacritic, Trakt, Letterboxd), cada una en 0-100, y las guarda un día. Si falla un sitio responde con el otro; si fallan todos, 502; sin clave el módulo queda "needs-setup" y sin rutas. La ficha de la web y la de la TV muestran los chips o la línea. | `modules/server/src/modules/ratings/`, `web/src/components/modules/ExternalRatings.tsx`, `tv/.../data/Ratings.kt` |
| 2.2.3 | **Match: guardar los finalistas.** `POST /v1/match/rooms/:id/save` (un miembro de un Match terminado sin acuerdo) crea con su propio token una lista de reproducción de Jellyfin *Match <fecha>* con los finalistas, visible (sin edición) para los demás de la sala; guardarla otra vez devuelve la misma. La sala dice a cada persona dónde la guardó (`saved`). Botón en la web y en la TV. | `modules/server/src/modules/match/`, `MatchRoom.tsx`, `ModulesScreen.kt` |
| 2.2.4 | **Seerr en la TV.** Buscar, ver el estado de un título y pedirlo (todas las temporadas), ver las propias solicitudes, abrir en la biblioteca si ya está. Solo aparece si el módulo `seerr` del contenedor está `ready` (el manifiesto también lista los que esperan configuración, por eso `readyModules`). | `tv/.../SeerrController.kt`, `data/Seerr.kt`, `ui/SeerrScreen.kt` |

Detalles que conviene saber:

- **Contrato:** `ModuleId` gana `ratings` (versión 1); `MatchRoomView.saved` y la ruta `save` son aditivos, así que la versión de Match sigue en 2.
- **Cambio interno:** el limitador de ritmo pasó de `seerr/service.ts` a `http/limiter.ts` para compartirlo; el cliente de Jellyfin del contenedor gana `post`.
- **Privacidad:** las claves de TMDb y MDBList solo viven en el contenedor; el cliente no sigue redirecciones; el módulo no pasa a la persona ni su cuenta a esos sitios (solo el id de TMDb del título).

## Hecho (segunda tanda)

| # | Qué | Dónde |
|---|---|---|
| 2.2.2 | **Ahora en Retro TV.** Fila nueva del inicio (`nowOnTv`, en web y TV) con los canales en el aire y un botón que sintoniza; solo si el módulo `channels` está listo. La vista previa de las horas siguientes al editar un canal ya existía (`POST /v1/channels/preview`). | `NowOnTvRow.tsx`, `HomeScreen.kt`, `homeLayout.ts`, `Appearance.kt` |
| 2.2.5 | **Salud de la biblioteca.** Módulo `health` (solo administradores): `GET /v1/library-health?language=`. Sin portada, sin subtítulos en el idioma de la app (una serie cuenta una vez), duplicados (TMDb o nombre y año), episodios que faltan (`isMissing`) y archivos que la mayoría de reproductores convertiría (códec de vídeo fuera de H.264/HEVC/VP9/AV1, H.264 de 10 bits, sonido DTS/TrueHD): es una estimación por códecs, no lo que hace cada reproductor. Lee hasta 20.000 elementos de cada tipo y guarda el resultado 15 minutos; el escaneo corre detrás de la respuesta (la primera petición lo arranca y contesta `scanning`, la web pregunta cada 3 s), porque con una biblioteca real de ~25.000 elementos tardó unos 160 s. Solo web. | `modules/server/src/modules/health/`, `HealthPage.tsx` |
| 2.2.1 | **Wrapped.** Módulo `wrapped`: `GET /v1/wrapped?period=2026|2026-11&scope=me|household`. Horas, películas, episodios, géneros/series/películas top, títulos por mes y (hogar) quién vio cuánto. Imagen para compartir dibujada en el navegador (`platform/web/wrappedCard.ts`). El hogar solo para administradores y con la clave del contenedor. Solo web. | `modules/server/src/modules/wrapped/`, `WrappedPage.tsx` |

Límite que conviene decir claro de Wrapped: Jellyfin guarda por título solo la **última** fecha de reproducción y el número de veces, así que un título cuenta en el periodo en que se vio por última vez y sus horas una sola vez. Con Playback Reporting se podría hacer exacto, pero no se asume que esté instalado.

## Sin hacer

- Salud de la biblioteca y Wrapped **en la TV** (solo hay web).
- Wrapped con Playback Reporting cuando esté instalado (cifras exactas por periodo).


## No verificado

Todo lo de 2.2: la salud de la biblioteca y Wrapped solo se han probado con un Jellyfin simulado (campos como `MediaStreams`, `isMissing` y `UserData.LastPlayedDate` según la documentación). Contra los sitios reales: no se ha probado con una clave real de TMDb ni de MDBList (la forma de la respuesta de MDBList, `ratings[].source/score/votes`, está escrita de su documentación y cubierta solo por pruebas con datos simulados). Tampoco se ha probado con un Seerr ni un Jellyfin reales, ni en un televisor: la creación de la lista usa `POST /Playlists` con `Users` (compartida) tal como la documenta Jellyfin 10.9+.
