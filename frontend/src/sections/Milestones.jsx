// These mirror the rules in the Java service layer (Validation, RentalService and Rental).
const RULES = [
  ['365', 'days, at most', 'That is the longest rental, and also how far ahead you can book.'],
  ['1.5×', 'if you’re late', 'Each day past the due date costs one and a half times the daily rate.'],
  ['1', 'day’s notice', 'Cancel up to the day before pick-up and pay nothing.'],
  ['0', 'back for early returns', 'Bring a car back early if you like. The price stays the same.'],
];

export default function Milestones() {
  return (
    <section className="milestones" aria-labelledby="milestones-title">
      <h2 id="milestones-title">Before you set off</h2>
      <ul role="list">
        {RULES.map(([figure, title, text]) => (
          <li key={title}>
            <h3><span>{figure}</span> {title}</h3>
            <p>{text}</p>
          </li>
        ))}
      </ul>
    </section>
  );
}
