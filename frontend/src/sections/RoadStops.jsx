import { useEffect, useRef } from 'react';
import { Link } from 'react-router';
import CarDrawing from '../components/CarDrawing.jsx';
import { CarFromAbove, Tree } from '../components/Scenery.jsx';
import { daysBetween, showDays, showMoney } from '../lib/format.js';
import { roadPath, roadX, sideOf } from '../lib/road.js';

const MAX_STOPS = 6;

function Road({ bends }) {
  const path = roadPath(bends);
  return (
    <svg className="road" viewBox={`0 0 100 ${bends * 100}`} preserveAspectRatio="none" aria-hidden="true">
      <path className="road-edge" d={path} />
      <path className="road-top" d={path} />
      <path className="road-line" d={path} />
    </svg>
  );
}

/** Puts the small car on the road at 55% of the window height, turned to follow the bend. */
function useDriver(section, driver, bends) {
  useEffect(() => {
    if (bends === 0) return undefined;
    const still = matchMedia('(prefers-reduced-motion: reduce)').matches;
    let frame = 0;
    const place = () => {
      frame = 0;
      const box = section.current.getBoundingClientRect();
      const road = section.current.querySelector('.road').getBoundingClientRect();
      const eye = still ? road.top + 120 : window.innerHeight * 0.55;
      const y = Math.max(road.top, Math.min(road.bottom - 1, eye));
      const distance = ((y - road.top) / road.height) * bends;
      const x = (d) => (roadX(d, bends) / 100) * road.width;
      const slope = (x(distance + 0.01) - x(distance - 0.01)) / ((road.height / bends) * 0.02);
      const turn = (-Math.atan(slope) * 180) / Math.PI;
      driver.current.style.transform =
        `translate(${road.left - box.left + x(distance)}px, ${y - box.top}px) rotate(${turn}deg)`;
    };
    const onMove = () => { frame ||= requestAnimationFrame(place); };
    place();
    window.addEventListener('scroll', onMove, { passive: true });
    window.addEventListener('resize', onMove);
    return () => {
      cancelAnimationFrame(frame);
      window.removeEventListener('scroll', onMove);
      window.removeEventListener('resize', onMove);
    };
  }, [section, driver, bends]);
}

/** One bend in the road for every car that is free for the chosen dates. */
export default function RoadStops({ dates, search }) {
  const section = useRef(null);
  const driver = useRef(null);
  const { status, cars, error, reload } = search;
  const days = daysBetween(dates.start, dates.end);
  const query = `start=${dates.start}&end=${dates.end}`;
  const stops = (cars || []).slice(0, MAX_STOPS);
  useDriver(section, driver, stops.length);

  return (
    <section className="stops" id="cars" ref={section} aria-labelledby="stops-title" aria-busy={status === 'loading'}>
      <h2 id="stops-title" className="stops-title">On the road for {showDays(days)}</h2>
      {stops.length === 0 && (
        <div className="stops-empty">
          {status === 'loading' && <p>Looking for free cars…</p>}
          {status === 'ready' && <p>No cars are free for those dates. Try different ones above.</p>}
          {status === 'error' && (
            <>
              <p>{error}</p>
              <button type="button" className="button" onClick={reload}>Try again</button>
            </>
          )}
        </div>
      )}
      <div className="drive">
        {stops.length > 0 && <Road bends={stops.length} />}
      <ol role="list">
        {stops.map((car, index) => (
          <li key={car.id} className={sideOf(index) === 1 ? 'stop stop-left' : 'stop stop-right'}>
            <Tree className="stop-tree" tone={index % 2 ? '#8b8a52' : '#77834f'} />
            <div className="stop-car">
              <CarDrawing car={car} />
              <h3>{car.brand} {car.model}</h3>
              <p><b>{showMoney(car.dailyRate)}</b> a day</p>
              <Link className="button" to={`/book?car=${car.id}&${query}`}>
                Book<span className="sr-only"> {car.brand} {car.model}</span>
              </Link>
            </div>
          </li>
        ))}
      </ol>
      </div>
      <div className="driver" ref={driver} hidden={stops.length === 0}><CarFromAbove /></div>
      <p className="stops-more"><Link to={`/cars?${query}`}>Search all cars by brand or price</Link></p>
    </section>
  );
}
