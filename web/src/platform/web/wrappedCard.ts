import type { CardLine } from '../../core/modules'

const WIDTH = 1080
const HEIGHT = 1350

/**
 * Draws a Wrapped card as a picture, here in the browser: nothing is sent anywhere. Returns null when the browser cannot draw
 * (the screen still shows the same figures).
 */
export async function renderCard(lines: readonly CardLine[], accent: string): Promise<Blob | null> {
  try {
    const canvas = document.createElement('canvas')
    canvas.width = WIDTH
    canvas.height = HEIGHT
    const g = canvas.getContext('2d')
    if (!g) return null
    const gradient = g.createLinearGradient(0, 0, WIDTH, HEIGHT)
    gradient.addColorStop(0, '#0d0d14')
    gradient.addColorStop(1, '#1b1030')
    g.fillStyle = gradient
    g.fillRect(0, 0, WIDTH, HEIGHT)
    g.fillStyle = accent
    g.fillRect(80, 90, 120, 10)
    g.textBaseline = 'top'
    let y = 150
    for (const line of lines) {
      const size = line.style === 'title' ? 72 : line.style === 'number' ? 120 : 44
      g.font = `${line.style === 'text' ? 500 : 800} ${size}px system-ui, sans-serif`
      g.fillStyle = line.style === 'number' ? accent : '#ffffff'
      // A line that is too long for the card is shortened with an ellipsis.
      let text = line.text
      while (text.length > 1 && g.measureText(text).width > WIDTH - 160) text = `${text.slice(0, -2)}…`
      g.fillText(text, 80, y)
      y += size + (line.style === 'text' ? 22 : 26)
      if (y > HEIGHT - 120) break
    }
    return await new Promise<Blob | null>((resolve) => canvas.toBlob((b) => resolve(b), 'image/png'))
  } catch {
    return null
  }
}
