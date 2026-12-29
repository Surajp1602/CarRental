import { Link } from 'react-router';
import CarDrawing from '../components/CarDrawing.jsx';
import DateRange from '../components/DateRange.jsx';
import { Tree } from '../components/Scenery.jsx';
import { showMoney } from '../lib/format.js';

function Hills() {
  return (
    <svg className="hills" viewBox="0 0 1440 520" preserveAspectRatio="xMidYMax slice" aria-hidden="true">
      <circle cx="1090" cy="150" r="74" fill="#fff3d4" />
      <path d="M0 250c120-60 210-92 330-70 90 16 140 60 240 42 130-24 190-122 330-116 120 6 170 88 290 96 100 6 170-36 250-52v370H0z" fill="#dfae90" />
      <path d="M0 330c150-70 260-60 390-22 140 40 220 30 350-22 150-60 250-66 380-14 120 48 220 40 320 4v244H0z" fill="#b98d7c" />
      <path d="M0 404c180-60 330-40 480-8 170 36 300 10 440-24 180-44 340-30 520 24v124H0z" fill="#8f9163" />
      <path d="M0 462c220-40 420-26 640-6 260 24 520-22 800-10v74H0z" fill="#a9a56f" />
    </svg>
  );
}

/** The first screen: choose dates, and see a car that is really free for them. */
export default function MorningHills({ dates, onDates, search }) {
  const { status, cars, error, reload } = search;
  const shown = cars?.at(-1); // the first car on the road below is the first in the list

  let action = <span className="button button-waiting">Looking…</span>;
  if (status === 'error') action = <button type="button" className="button" onClick={reload}>Try again</button>;
  else if (cars?.length) action = <a className="button" href="#cars">See {cars.length} free {cars.length === 1 ? 'car' : 'cars'}</a>;
  else if (cars) action = <span className="button button-waiting">No cars free</span>;

  return (
    <section className="morning" aria-labelledby="morning-title">
      <Hills />
      <div className="morning-sky">
        <h1 id="morning-title">Where to this weekend?</h1>
        <div className="datebar">
          <DateRange {...dates} onChange={onDates} />
          {action}
        </div>
        <p className="morning-note" role="status">
          {status === 'error' && error}
          {status === 'ready' && cars.length === 0 && 'Every car is out on those dates. Try others.'}
        </p>
      </div>
      <Tree className="morning-tree-1" tone="#7d7f4e" />
      <Tree className="morning-tree-2" tone="#6b7048" />
      <div className="level-road">
        {shown && (
          <div className="arriving" key={shown.id}>
            <CarDrawing car={shown} />
          </div>
        )}
      </div>
      {shown && (
        <p className="arriving-name">
          <Link to={`/book?car=${shown.id}&start=${dates.start}&end=${dates.end}`}>{shown.brand} {shown.model}</Link>, {showMoney(shown.dailyRate)} a day
        </p>
      )}
    </section>
  );
}
