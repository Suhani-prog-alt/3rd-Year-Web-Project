// WebSocket/STOMP integration scaffold.
// Set VITE_WS_URL when the Spring Boot STOMP endpoint is ready.
export function connectArena(onMessage) {
  const url = import.meta.env.VITE_WS_URL
  if (!url) return { connected: false, close() {} }

  const socket = new WebSocket(url)
  socket.addEventListener('message', (event) => {
    try { onMessage(JSON.parse(event.data)) } catch { onMessage(event.data) }
  })
  return {
    get connected() { return socket.readyState === WebSocket.OPEN },
    close: () => socket.close()
  }
}
