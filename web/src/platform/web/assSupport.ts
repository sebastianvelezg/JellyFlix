/**
 * Whether this browser can run the renderer for styled (`.ass`) subtitles: it needs WebAssembly, a worker, an offscreen canvas and
 * `requestVideoFrameCallback` (to draw in step with the video; the polyfill the renderer would bring is not shipped, it is GPL). Without
 * them the plain WebVTT subtitles are used, as always.
 */
export function canDrawStyledSubtitles(): boolean {
  try {
    return (
      typeof WebAssembly === 'object' &&
      typeof Worker === 'function' &&
      typeof OffscreenCanvas === 'function' &&
      typeof HTMLVideoElement !== 'undefined' &&
      typeof HTMLVideoElement.prototype.requestVideoFrameCallback === 'function'
    )
  } catch {
    return false
  }
}
