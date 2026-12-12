async function request(path, options = {}) {
  const res = await fetch(`/api${path}`, {
    headers: { 'Content-Type': 'application/json' },
    ...options,
  });
  const body = await res.json().catch(() => null);
  if (!res.ok) {
    const error = new Error(body?.message || `Request failed (${res.status})`);
    error.status = res.status;
    throw error;
  }
  return body;
}

export const api = {
  concerts: () => request('/concerts'),
  concert: (id) => request(`/concerts/${id}`),
  blocks: (id) => request(`/concerts/${id}/blocks`),
  seats: (id, block) => request(`/concerts/${id}/seats${block ? `?block=${encodeURIComponent(block)}` : ''}`),
  book: (payload) => request('/bookings', { method: 'POST', body: JSON.stringify(payload) }),
  bookingsFor: (email) => request(`/bookings?email=${encodeURIComponent(email.trim())}`),
  cancel: (reference) => request(`/bookings/${reference}`, { method: 'DELETE' }),
};
