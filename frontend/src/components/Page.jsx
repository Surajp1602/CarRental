import { useEffect, useRef } from 'react';
import NightFooter from '../sections/NightFooter.jsx';

let firstPage = true;

/** The frame of every working screen: sets the title, and moves focus to the heading after navigation. */
export default function Page({ title, intro, children }) {
  const heading = useRef(null);
  useEffect(() => {
    document.title = `${title} | Overhill`;
    if (!firstPage) {
      window.scrollTo(0, 0);
      heading.current.focus({ preventScroll: true });
    }
    firstPage = false;
    window.__ready = true; // tells the jury tool that the page has rendered
  }, [title]);
  return (
    <>
      <main id="main" className="page">
        <h1 ref={heading} tabIndex={-1}>{title}</h1>
        {intro && <p className="page-intro">{intro}</p>}
        {children}
      </main>
      <NightFooter />
    </>
  );
}
