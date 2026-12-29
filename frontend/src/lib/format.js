// Dates travel as text like 2027-01-31, the same form the API and date inputs use.
const DAY = 24 * 60 * 60 * 1000;
const toUtc = (iso) => new Date(`${iso}T00:00:00Z`);

export function today() {
  const now = new Date();
  return new Date(now.getTime() - now.getTimezoneOffset() * 60000).toISOString().slice(0, 10);
}
export const addDays = (iso, days) => new Date(toUtc(iso).getTime() + days * DAY).toISOString().slice(0, 10);
export const daysBetween = (start, end) => Math.round((toUtc(end) - toUtc(start)) / DAY);

const dateText = new Intl.DateTimeFormat('en-GB', { weekday: 'short', day: 'numeric', month: 'short', year: 'numeric', timeZone: 'UTC' });
export const showDate = (iso) => dateText.format(toUtc(iso));

const moneyText = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' });
export const showMoney = (amount) => moneyText.format(amount);
export const showDays = (days) => `${days} ${days === 1 ? 'day' : 'days'}`;

/** The limits the backend enforces; used here only to guide the date pickers. */
export const MAX_DAYS = 365;
const isDate = (text) => /^\d{4}-\d{2}-\d{2}$/.test(text || '') && !Number.isNaN(toUtc(text).getTime());

/** Reads dates from the page address, falling back to three days from today if they are missing or in the past. */
export function readDates(params) {
  const start = isDate(params.get('start')) && params.get('start') >= today() ? params.get('start') : today();
  const end = isDate(params.get('end')) && params.get('end') > start ? params.get('end') : addDays(start, 3);
  return { start, end };
}
