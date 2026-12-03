const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'

async function request(path, options = {}) {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    headers: { ...(options.body instanceof FormData ? {} : { 'Content-Type': 'application/json' }), ...options.headers },
    ...options
  })
  if (!response.ok) {
    const message = await response.text()
    throw new Error(message || `Request failed (${response.status})`)
  }
  if (response.status === 204) return null
  return response.json()
}

// API integration points. Demo mode is used until a Spring Boot endpoint is connected.
export const api = {
  createPitch: (payload) => request('/pitches', { method: 'POST', body: JSON.stringify(payload) }),
  uploadPitchPdf: (formData) => request('/pitches/upload', { method: 'POST', body: formData }),
  createOffer: (pitchId, payload) => request(`/pitches/${pitchId}/offers`, { method: 'POST', body: JSON.stringify(payload) }),
  counterOffer: (offerId, payload) => request(`/offers/${offerId}/counter`, { method: 'POST', body: JSON.stringify(payload) }),
  getScorecard: (pitchId) => request(`/pitches/${pitchId}/scorecard`),
  getDealHistory: (pitchId) => request(`/pitches/${pitchId}/history`)
}
