import { Link } from 'react-router';

const CODE = 'https://github.com/Surajp1602/CarRental';

/** On the landing page the footer also says how the project is built. */
export default function NightFooter({ about = false }) {
  return (
    <footer className={about ? 'night' : 'night night-small'}>
      {about && (
        <div className="night-about">
          <h2>Overhill isn’t a real company</h2>
          <div>
            <p>
              It’s a portfolio project. The cars, prices and dates on this page come from a Java and Spring Boot
              service, which keeps every rental in a SQLite database and refuses to book one car twice.
            </p>
            <p><a href={CODE}>Read the code on GitHub</a></p>
          </div>
        </div>
      )}
      <svg className="night-hills" viewBox="0 0 1440 170" preserveAspectRatio="xMidYMax slice" aria-hidden="true">
        <path d="M0 90c160-60 300-60 470-22 170 38 280 6 430-22 190-36 350-10 540 34v90H0z" fill="#232743" />
        <path d="M0 132c240-46 430-24 660-6 270 22 500-30 780-14v58H0z" fill="#1b1e36" />
        <path d="M700 134v-24l19-14 19 14v24z" fill="#1b1e36" />
        <path d="M712 112h14v13h-14z" fill="#f3c978" />
      </svg>
      <div className="night-row">
        <p>Unofficial concept. Overhill is a made-up brand for a portfolio project, and no real cars are for rent.</p>
        <nav aria-label="Footer">
          <Link to="/cars">Cars</Link>
          <Link to="/book">Book</Link>
          <Link to="/return">Return or cancel</Link>
          <Link to="/admin">Admin</Link>
          <a href={CODE}>Code</a>
        </nav>
      </div>
    </footer>
  );
}
