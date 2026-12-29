import { useCallback, useEffect, useState } from 'react';
import Page from '../components/Page.jsx';
import { EmptyNotice, ErrorNotice, Loading } from '../components/Notice.jsx';
import { addCar, checkSession, getFleet, getHistory, logIn, logOut, removeCar } from '../lib/api.js';
import { showDate, showMoney, today } from '../lib/format.js';

function Login({ onLogin }) {
  const [error, setError] = useState('');
  const [sending, setSending] = useState(false);
  const submit = async (event) => {
    event.preventDefault();
    const { username, password } = Object.fromEntries(new FormData(event.currentTarget));
    setSending(true);
    setError('');
    try {
      await logIn(username, password);
      onLogin();
    } catch (problem) {
      setError(problem.message);
      setSending(false);
    }
  };
  return (
    <form className="login" onSubmit={submit}>
      <ErrorNotice message={error} />
      <label className="field"><span>Username</span><input name="username" required autoComplete="username" defaultValue="admin" /></label>
      <label className="field"><span>Password</span><input name="password" type="password" required autoComplete="current-password" /></label>
      <button className="button" disabled={sending}>{sending ? 'Logging in…' : 'Log in'}</button>
    </form>
  );
}

function AddCar({ onAdded, onProblem }) {
  const [state, setState] = useState({ sending: false, error: '', added: '' });
  const submit = async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    setState({ sending: true, error: '', added: '' });
    try {
      const car = await addCar(Object.fromEntries(new FormData(form)));
      form.reset();
      form.elements.id.focus();
      setState({ sending: false, error: '', added: `${car.id} was added.` });
      onAdded();
    } catch (problem) {
      setState({ sending: false, error: onProblem(problem), added: '' });
    }
  };
  return (
    <form className="add-car" onSubmit={submit} aria-label="Add a car">
      <label className="field"><span>Car ID</span><input name="id" required maxLength={100} autoComplete="off" /></label>
      <label className="field"><span>Brand</span><input name="brand" required maxLength={100} /></label>
      <label className="field"><span>Model</span><input name="model" required maxLength={100} /></label>
      <label className="field"><span>Rate per day ($)</span><input name="dailyRate" type="number" required min="0.01" max="100000" step="0.01" /></label>
      <button className="button" disabled={state.sending}>{state.sending ? 'Adding…' : 'Add car'}</button>
      <ErrorNotice message={state.error} />
      <p className="count" role="status">{state.added}</p>
    </form>
  );
}

function RemoveButton({ car, onRemove }) {
  const [asking, setAsking] = useState(false);
  const name = `${car.brand} ${car.model}`;
  if (!asking) {
    return <button type="button" className="button button-small button-plain" onClick={() => setAsking(true)}>Remove<span className="sr-only"> {name}</span></button>;
  }
  return (
    <span className="actions">
      <button type="button" autoFocus className="button button-small" onClick={() => { setAsking(false); onRemove(car); }}>Remove for good<span className="sr-only"> {name}</span></button>
      <button type="button" className="button button-small button-plain" onClick={() => setAsking(false)}>Keep</button>
    </span>
  );
}

function status(rental) {
  if (rental.cancelledOn) return `Cancelled ${showDate(rental.cancelledOn)}`;
  if (rental.returnedOn) return `Returned ${showDate(rental.returnedOn)}`;
  if (rental.startDate > today()) return 'Booked';
  return rental.dueDate < today() ? 'Overdue' : 'Out now';
}

function Dashboard({ onLoggedOut }) {
  const [fleet, setFleet] = useState(null);
  const [history, setHistory] = useState(null);
  const [error, setError] = useState('');
  const [removeError, setRemoveError] = useState('');

  /** A session can end while the page is open; then the login form is the right answer. */
  const explain = useCallback((problem) => {
    if (problem.status === 401) onLoggedOut();
    return problem.message;
  }, [onLoggedOut]);

  const load = useCallback(async () => {
    setError('');
    try {
      const [cars, rentals] = await Promise.all([getFleet(), getHistory()]);
      setFleet(cars);
      setHistory(rentals.reverse()); // newest first
    } catch (problem) {
      setError(explain(problem));
    }
  }, [explain]);
  useEffect(() => { load(); }, [load]);

  const remove = async (car) => {
    setRemoveError('');
    try {
      await removeCar(car.id);
      load();
    } catch (problem) {
      setRemoveError(explain(problem));
    }
  };
  const leave = () => logOut().then(onLoggedOut, (problem) => setError(explain(problem)));

  return (
    <div className="admin">
      <p><button type="button" className="button button-small button-plain" onClick={leave}>Log out</button></p>
      <ErrorNotice message={error} onRetry={load} />

      <section>
        <h2>Add a car</h2>
        <AddCar onAdded={load} onProblem={explain} />
      </section>

      <section>
        <h2>Cars</h2>
        <ErrorNotice message={removeError} />
        {!fleet && !error && <Loading>Loading cars…</Loading>}
        {fleet?.length === 0 && <EmptyNotice><p>There are no cars yet. Add the first one above.</p></EmptyNotice>}
        {fleet?.length > 0 && (
          <table>
            <thead><tr><th>ID</th><th>Car</th><th>Per day</th><th>Today</th><th><span className="sr-only">Actions</span></th></tr></thead>
            <tbody>
              {fleet.map(({ car, availableToday }) => (
                <tr key={car.id}>
                  <td data-label="ID"><b>{car.id}</b></td>
                  <td data-label="Car">{car.brand} {car.model}</td>
                  <td data-label="Per day">{showMoney(car.dailyRate)}</td>
                  <td data-label="Today">{availableToday ? 'Free' : 'Out'}</td>
                  <td><RemoveButton car={car} onRemove={remove} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>

      <section>
        <h2>Rental history</h2>
        {!history && !error && <Loading>Loading history…</Loading>}
        {history?.length === 0 && <EmptyNotice><p>No rentals yet. They appear here after the first booking.</p></EmptyNotice>}
        {history?.length > 0 && (
          <table>
            <thead><tr><th>No.</th><th>Car</th><th>Customer</th><th>Dates</th><th>Price</th><th>Late fee</th><th>Status</th></tr></thead>
            <tbody>
              {history.map((rental) => (
                <tr key={rental.rentalId}>
                  <td data-label="No.">{rental.rentalId}</td>
                  <td data-label="Car"><b>{rental.car.id}</b> {rental.car.brand} {rental.car.model}</td>
                  <td data-label="Customer">{rental.customerName}<br />{rental.customerPhone}</td>
                  <td data-label="Dates">{showDate(rental.startDate)} to<br />{showDate(rental.dueDate)}</td>
                  <td data-label="Price">{showMoney(rental.basePrice)}</td>
                  <td data-label="Late fee">{rental.lateFee == null ? 'None yet' : showMoney(rental.lateFee)}</td>
                  <td data-label="Status">{status(rental)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>
    </div>
  );
}

export default function Admin() {
  const [session, setSession] = useState('checking');
  const [error, setError] = useState('');
  const check = useCallback(() => {
    setSession('checking');
    checkSession().then(
      () => setSession('in'),
      (problem) => {
        setError(problem.status === 401 ? '' : problem.message);
        setSession(problem.status === 401 ? 'out' : 'error');
      }
    );
  }, []);
  useEffect(check, [check]);
  const loggedOut = useCallback(() => setSession('out'), []);

  return (
    <Page title="Admin">
      {session === 'checking' && <Loading>Checking your login…</Loading>}
      {session === 'error' && <ErrorNotice message={error} onRetry={check} />}
      {session === 'out' && <Login onLogin={() => setSession('in')} />}
      {session === 'in' && <Dashboard onLoggedOut={loggedOut} />}
    </Page>
  );
}
