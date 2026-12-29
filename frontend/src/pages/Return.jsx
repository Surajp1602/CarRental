import { useEffect, useRef, useState } from 'react';
import { useLocation } from 'react-router';
import CarDrawing from '../components/CarDrawing.jsx';
import Page from '../components/Page.jsx';
import { ErrorNotice } from '../components/Notice.jsx';
import { cancelBooking, returnCar } from '../lib/api.js';
import { showDate, showMoney, today, addDays } from '../lib/format.js';

/** A small form that sends its fields as one object, then shows the error or the result. */
function ActionForm({ id, title, intro, button, action, renderResult, children }) {
  const [state, setState] = useState({ sending: false, error: '', result: null });
  const resultHeading = useRef(null);
  useEffect(() => { if (state.result) resultHeading.current.focus(); }, [state.result]);

  const submit = async (event) => {
    event.preventDefault();
    const values = Object.fromEntries(new FormData(event.currentTarget));
    setState({ sending: true, error: '', result: null });
    try {
      setState({ sending: false, error: '', result: await action(values) });
    } catch (error) {
      setState({ sending: false, error: error.message, result: null });
    }
  };

  return (
    <section className="action" id={id}>
      {state.result ? (
        <div className="done">{renderResult(state.result, resultHeading)}</div>
      ) : (
        <form onSubmit={submit}>
          <h2>{title}</h2>
          <p>{intro}</p>
          <ErrorNotice message={state.error} />
          <label className="field">
            <span>Car ID</span>
            <input name="carId" required maxLength={100} autoCapitalize="characters" autoComplete="off" placeholder="C001" />
          </label>
          <label className="field">
            <span>Phone number</span>
            <input name="phone" type="tel" required autoComplete="tel" />
          </label>
          {children}
          <button className="button" disabled={state.sending}>{state.sending ? 'Sending…' : button}</button>
        </form>
      )}
    </section>
  );
}

export default function Return() {
  const { hash } = useLocation();
  useEffect(() => { if (hash) document.querySelector(hash)?.scrollIntoView(); }, [hash]);

  return (
    <Page title="Return or cancel" intro="Use the car ID and the phone number from the booking.">
      <div className="actions-grid">
        <ActionForm id="return" title="Return a car" button="Return the car" action={returnCar}
          intro="For a car you have now."
          renderResult={(result, heading) => (
            <>
              <CarDrawing car={result.car} />
              <h2 ref={heading} tabIndex={-1}>Car returned</h2>
              <p>{result.car.brand} {result.car.model} was returned on {showDate(result.returnedOn)}.</p>
              <p className="price-total"><span>Late fee</span> {showMoney(result.lateFee)}</p>
              {result.lateFee > 0 && <p>It was due on {showDate(result.dueDate)}.</p>}
            </>
          )} />
        <ActionForm id="cancel" title="Cancel a booking" button="Cancel the booking" action={cancelBooking}
          intro="For a booking that hasn’t started yet."
          renderResult={(result, heading) => (
            <>
              <h2 ref={heading} tabIndex={-1}>Booking cancelled</h2>
              <p>{result.car.brand} {result.car.model}, {showDate(result.startDate)} to {showDate(result.dueDate)}. There is nothing to pay.</p>
            </>
          )}>
          <label className="field">
            <span>Pick-up date</span>
            <input name="startDate" type="date" required min={addDays(today(), 1)} />
          </label>
        </ActionForm>
      </div>
    </Page>
  );
}
