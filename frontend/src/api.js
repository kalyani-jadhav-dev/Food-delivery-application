export async function api(url, options = {}) {
  const token = localStorage.getItem('token')
  const res = await fetch('/api/' + url, { ...options, headers: { ...options.headers, ...(token && { Authorization: token }) } })
  if (res.status === 401 && token) { localStorage.removeItem('token'); location.reload() }
  if (!res.ok) throw new Error(res.status)
  const text = await res.text()
  try { return JSON.parse(text) } catch { return text }
}
