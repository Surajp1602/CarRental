import { MAX_DAYS, addDays, daysBetween, today } from '../lib/format.js';

/** Pick-up and return dates. Always gives the parent a valid pair: the return is after the pick-up. */
export default function DateRange({ start, end, onChange }) {
  const changeStart = (value) => {
    if (!value) return; // the field was cleared; keep the last valid date
    const length = daysBetween(start, end);
    onChange({ start: value, end: end > value ? end : addDays(value, length) });
  };
  return (
    <div className="dates">
      <label className="field">
        <span>Pick up</span>
        <input type="date" required value={start} min={today()} max={addDays(today(), MAX_DAYS)}
          onChange={(event) => changeStart(event.target.value)} />
      </label>
      <label className="field">
        <span>Bring back</span>
        <input type="date" required value={end} min={addDays(start, 1)} max={addDays(start, MAX_DAYS)}
          onChange={(event) => event.target.value > start && onChange({ start, end: event.target.value })} />
      </label>
    </div>
  );
}
