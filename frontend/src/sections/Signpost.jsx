import { Link } from 'react-router';

export default function Signpost() {
  return (
    <section className="signpost" aria-labelledby="signpost-title">
      <h2 id="signpost-title">Already booked?</h2>
      <div className="post">
        <Link className="arm arm-right" to="/return">
          <b>Return a car</b>
          <span>You see any late fee straight away</span>
        </Link>
        <Link className="arm arm-left" to="/return#cancel">
          <b>Cancel a booking</b>
          <span>Free until the day before</span>
        </Link>
      </div>
    </section>
  );
}
