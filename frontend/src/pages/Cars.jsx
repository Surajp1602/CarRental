import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router';
import DateRange from '../components/DateRange.jsx';
import Page from '../components/Page.jsx';
import { EmptyNotice, ErrorNotice, Loading } from '../components/Notice.jsx';
import CarDrawing from '../components/CarDrawing.jsx';
import { daysBetween, readDates, showDays, showMoney } from '../lib/format.js';
import { useCars } from '../lib/useCars.js';

/** The search lives in the page address, so it survives a reload and can be shared. */
export default function Cars() {
  const [params, setParams] = useSearchParams();
  const dates = readDates(params);
  const [brand, setBrand] = useState(params.get('brand') || '');
  const [maxPrice, setMaxPrice] = useState(params.get('max') || '');
  const search = useCars({ ...dates, brand: params.get('brand') || '', maxPrice: params.get('max') || '' });

  const update = (changes) => {
    const next = { ...dates, brand, max: maxPrice, ...changes };
    setParams(Object.fromEntries(Object.entries(next).filter(([, value]) => value)), { replace: true });
  };
  // Waits for a pause in typing before searching.
  useEffect(() => {
    if (brand === (params.get('brand') || '') && maxPrice === (params.get('max') || '')) return undefined;
    const timer = setTimeout(() => update({}), 350);
    return () => clearTimeout(timer);
  }, [brand, maxPrice]);

  const clear = () => {
    setBrand('');
    setMaxPrice('');
    update({ brand: '', max: '' });
  };
  const { status, cars, error, reload } = search;
  const days = daysBetween(dates.start, dates.end);

  return (
    <Page title="Cars" intro="Everything here is free for all of your dates.">
      <form className="filters" role="search" onSubmit={(event) => { event.preventDefault(); update({}); }}>
        <DateRange {...dates} onChange={(next) => update(next)} />
        <label className="field">
          <span>Brand</span>
          <input type="search" value={brand} maxLength={100} placeholder="Any" onChange={(e) => setBrand(e.target.value)} />
        </label>
        <label className="field">
          <span>Most per day ($)</span>
          <input type="number" value={maxPrice} min="0.01" step="0.01" inputMode="decimal" placeholder="Any"
            onChange={(e) => setMaxPrice(e.target.value)} />
        </label>
      </form>

      <p className="count" role="status">
        {status === 'loading' && 'Checking…'}
        {status === 'ready' && `${cars.length} ${cars.length === 1 ? 'car' : 'cars'} free for ${showDays(days)}`}
      </p>
      {status === 'error' && <ErrorNotice message={error} onRetry={reload} />}
      {status === 'loading' && !cars && <Loading>Loading cars…</Loading>}
      {cars?.length === 0 && status === 'ready' && (
        <EmptyNotice>
          <p>No cars match. Try other dates{(brand || maxPrice) && ', or search every brand and price'}.</p>
          {(brand || maxPrice) && <button type="button" className="button button-small" onClick={clear}>Clear brand and price</button>}
        </EmptyNotice>
      )}
      {cars?.length > 0 && (
        <ul className="car-list" role="list" aria-busy={status === 'loading'}>
          {cars.map((car) => (
            <li key={car.id}>
              <CarDrawing car={car} />
              <h2>{car.brand} {car.model} <small>{car.id}</small></h2>
              <p className="car-rate"><b>{showMoney(car.dailyRate)}</b> a day</p>
              <Link className="button" to={`/book?car=${car.id}&start=${dates.start}&end=${dates.end}`}>
                Book<span className="sr-only"> {car.brand} {car.model}</span>
              </Link>
            </li>
          ))}
        </ul>
      )}
    </Page>
  );
}
