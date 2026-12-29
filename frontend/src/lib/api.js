// Every call to the backend goes through request(). A failed call throws ApiError with a message
// that is safe to show: the backend's own "detail" text, or a plain sentence when it cannot be reached.
export class ApiError extends Error {
  constructor(message, status) {
    super(message);
    this.status = status;
  }
}

const UNREACHABLE = 'The booking system is not answering. Check that the backend is running, then try again.';

async function request(path, { method = 'GET', body, headers, signal } = {}) {
  let response;
  try {
    response = await fetch(`/api${path}`, { method, body, headers, signal });
  } catch (error) {
    if (error.name === 'AbortError') throw error;
    throw new ApiError(UNREACHABLE, 0);
  }
  const isJson = (response.headers.get('content-type') || '').includes('json');
  const data = isJson ? await response.json() : null;
  if (!response.ok) throw new ApiError(data?.detail || UNREACHABLE, response.status);
  return data;
}

const sendJson = (path, method, value, headers) =>
  request(path, { method, body: JSON.stringify(value), headers: { 'Content-Type': 'application/json', ...headers } });

/** Leaves out empty values, so an empty search box means "any". */
function query(values) {
  const filled = Object.entries(values).filter(([, value]) => value !== '' && value != null);
  return new URLSearchParams(filled).toString();
}

export const findCars = (filters, signal) => request(`/cars?${query(filters)}`, { signal });
export const getQuote = (carId, startDate, days, signal) =>
  request(`/cars/${encodeURIComponent(carId)}/quote?${query({ startDate, days })}`, { signal });
export const rentCar = (booking) => sendJson('/rentals', 'POST', booking);
export const returnCar = (details) => sendJson('/returns', 'POST', details);
export const cancelBooking = (details) => sendJson('/cancellations', 'POST', details);

// Admin changes must repeat the token cookie in a header, which proves the request came from this site.
function csrfHeader() {
  const token = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]+)/)?.[1];
  return token ? { 'X-XSRF-TOKEN': decodeURIComponent(token) } : {};
}

export const checkSession = () => request('/admin/session');
export async function logIn(username, password) {
  await request('/admin/login', { method: 'POST', body: new URLSearchParams({ username, password }) });
  await checkSession(); // logging in replaces the token cookie; this fetches the new one
}
export const logOut = () => request('/admin/logout', { method: 'POST', headers: csrfHeader() });
export const getFleet = () => request('/admin/cars');
export const getHistory = () => request('/admin/rentals');
export const addCar = (car) => sendJson('/admin/cars', 'POST', car, csrfHeader());
export const removeCar = (id) =>
  request(`/admin/cars/${encodeURIComponent(id)}`, { method: 'DELETE', headers: csrfHeader() });
