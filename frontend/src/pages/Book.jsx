import { useEffect, useRef, useState } from 'react';
import { Link, useSearchParams } from 'react-router';
import DateRange from '../components/DateRange.jsx';
import Page from '../components/Page.jsx';
import { EmptyNotice, ErrorNotice, Loading } from '../components/Notice.jsx';
import CarDrawing from '../components/CarDrawing.jsx';
import { getQuote, rentCar } from '../lib/api.js';
import { daysBetween, readDates, showDate, showDays, showMoney } from '../lib/format.js';
import { useCars } from '../lib/useCars.js';

/** Asks the API for a price whenever the car or dates change. */
function useQuote(carId, start, end) {
  const [state, setState] = useState({ quote: null, error: '' });
  useEffect(() => {
    setState({ quote: null, error: '' });
    if (!carId) return undefined;
    const controller = new AbortController();
    getQuote(carId, start, daysBetween(start, end), controller.signal)
      .then((quote) => setState({ quote, error: '' }))
      .catch((error) => error.name !== 'AbortError' && setState({ quote: null, error: error.message }));
    return () => controller.abort();
  }, [carId, start, end]);
  return state;
}

/** Three stages: "edit" the details, "review" the price, then "done". */
export default function Book() {
  const [params, setParams] = useSearchParams();
  const dates = readDates(params);
  const carId = params.get('car') || '';
  const [name, setName] = useState('');
  const [phone, setPhone] = useState('');
  const [stage, setStage] = useState('edit');
  const [error, setError] = useState('');
  const [sending, setSending] = useState(false);
  const [rental, setRental] = useState(null);
  const search = useCars(dates);
  const { quote, error: quoteError } = useQuote(rental ? '' : carId, dates.start, dates.end);
  const stageHeading = useRef(null);

  useEffect(() => { if (stage !== 'edit') stageHeading.current?.focus(); }, [stage]);

  const update = (changes) => {
    setError('');
    setParams({ car: carId, ...dates, ...changes }, { replace: true });
  };

  const confirm = async () => {
    setSending(true);
    setError('');
    try {
      setRental(await rentCar({
        name, phone, carId, startDate: dates.start, days: daysBetween(dates.start, dates.end),
      }));
      setStage('done');
    } catch (problem) {
      setError(problem.message);
      setStage('edit');
      search.reload(); // someone else may have taken the car
    } finally {
      setSending(false);
    }
  };

  if (stage === 'done') {
    return (
      <Page title="Book a car">
        <section className="done">
          <CarDrawing car={rental.car} />
          <h2 ref={stageHeading} tabIndex={-1}>You’re booked</h2>
          <p>Keep the car ID. You need it, with your phone number, to return the car or cancel.</p>
          <dl className="facts">
            <div><dt>Car ID</dt><dd className="fact-big">{rental.car.id}</dd></div>
            <div><dt>Car</dt><dd>{rental.car.brand} {rental.car.model}</dd></div>
            <div><dt>Pick up</dt><dd>{showDate(rental.startDate)}</dd></div>
            <div><dt>Bring back by</dt><dd>{showDate(rental.dueDate)}</dd></div>
            <div><dt>Total price</dt><dd>{showMoney(rental.totalPrice)}</dd></div>
            <div><dt>Rental number</dt><dd>{rental.rentalId}</dd></div>
          </dl>
          <p className="actions">
            <Link className="button" to="/return">Return or cancel</Link>
            <Link className="button button-plain" to="/cars">See other cars</Link>
          </p>
        </section>
      </Page>
    );
  }

  const chosenIsFree = search.cars?.some((car) => car.id === carId);
  return (
    <Page title="Book a car" intro="You see the full price before you confirm.">
      <div className={`book book-${stage}`}>
        {stage === 'edit' && (
          <form className="book-form" onSubmit={(event) => { event.preventDefault(); setError(''); setStage('review'); }}>
            <ErrorNotice message={error} />
            <fieldset>
              <legend>Dates</legend>
              <DateRange {...dates} onChange={update} />
            </fieldset>
            <fieldset>
              <legend>Car</legend>
              {search.status === 'loading' && !search.cars && <Loading>Loading cars…</Loading>}
              {search.status === 'error' && <ErrorNotice message={search.error} onRetry={search.reload} />}
              {search.cars?.length === 0 && <EmptyNotice><p>No cars are free for those dates. Try others.</p></EmptyNotice>}
              {carId && search.status === 'ready' && !chosenIsFree && search.cars.length > 0 && (
                <EmptyNotice><p>Car {carId} isn’t free for those dates. Pick another, or change the dates.</p></EmptyNotice>
              )}
              <div className="choices" aria-busy={search.status === 'loading'}>
                {search.cars?.map((car) => (
                  <label className="choice" key={car.id}>
                    <input type="radio" name="car" value={car.id} required checked={car.id === carId}
                      onChange={() => update({ car: car.id })} />
                    <CarDrawing car={car} />
                    <span>{car.brand} {car.model}</span>
                    <span className="choice-rate">{showMoney(car.dailyRate)} a day</span>
                  </label>
                ))}
              </div>
            </fieldset>
            <fieldset>
              <legend>Your details</legend>
              <label className="field">
                <span>Name</span>
                <input required maxLength={100} autoComplete="name" value={name} onChange={(e) => setName(e.target.value)} />
              </label>
              <label className="field">
                <span>Phone number</span>
                <input required type="tel" autoComplete="tel" value={phone} aria-describedby="phone-help"
                  pattern="[+]?[\d\s\(\)\-]{7,25}" title="7 to 15 digits" onChange={(e) => setPhone(e.target.value)} />
                <small id="phone-help">7 to 15 digits. You’ll need it to return the car.</small>
              </label>
            </fieldset>
            <button className="button" disabled={!quote}>Review booking</button>
          </form>
        )}

        {stage === 'review' && (
          <section className="book-form">
            <h2 ref={stageHeading} tabIndex={-1}>Check and confirm</h2>
            <dl className="facts">
              <div><dt>Name</dt><dd>{name}</dd></div>
              <div><dt>Phone number</dt><dd>{phone}</dd></div>
            </dl>
            <p className="actions">
              <button type="button" className="button" disabled={sending || !quote} onClick={confirm}>
                {sending ? 'Booking…' : 'Confirm booking'}
              </button>
              <button type="button" className="button button-plain" disabled={sending} onClick={() => setStage('edit')}>
                Change something
              </button>
            </p>
          </section>
        )}

        <aside className="price" aria-label="Price" aria-live="polite">
          {quote ? (
            <>
              <CarDrawing car={quote.car} />
              <h2>{quote.car.brand} {quote.car.model}</h2>
              <dl className="facts">
                <div><dt>Pick up</dt><dd>{showDate(quote.startDate)}</dd></div>
                <div><dt>Bring back by</dt><dd>{showDate(quote.dueDate)}</dd></div>
                <div><dt>{showDays(quote.days)} at</dt><dd>{showMoney(quote.car.dailyRate)}</dd></div>
              </dl>
              <p className="price-total"><span>Total</span> {showMoney(quote.totalPrice)}</p>
            </>
          ) : (
            <p>{quoteError || (carId ? 'Working out the price…' : 'Choose a car to see the price.')}</p>
          )}
        </aside>
      </div>
    </Page>
  );
}
