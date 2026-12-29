import { Link, NavLink } from 'react-router';

export default function SiteNav() {
  return (
    <header className="bar">
      <Link className="bar-brand" to="/">
        <svg viewBox="0 0 40 26" aria-hidden="true">
          <path d="M1 25C7 9 13 2 20 2s13 7 19 23z" fill="#8f9163" />
          <path d="M17 25c0-6 6-7 5-12-.6-3-3-4-2-8 3 3 6 5 6 9 0 5-3 6-3 11z" fill="#fff9ee" />
        </svg>
        Overhill
      </Link>
      <nav aria-label="Main">
        <NavLink to="/cars">Cars</NavLink>
        <NavLink to="/return">Return</NavLink>
        <NavLink className="button button-small" to="/book">Book</NavLink>
      </nav>
    </header>
  );
}
