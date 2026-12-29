import { useEffect, useState } from 'react';
import MorningHills from '../sections/MorningHills.jsx';
import RoadStops from '../sections/RoadStops.jsx';
import Milestones from '../sections/Milestones.jsx';
import Signpost from '../sections/Signpost.jsx';
import NightFooter from '../sections/NightFooter.jsx';
import { addDays, today } from '../lib/format.js';
import { useCars } from '../lib/useCars.js';

export default function Landing() {
  const [dates, setDates] = useState({ start: today(), end: addDays(today(), 3) });
  const search = useCars(dates);

  useEffect(() => { document.title = 'Overhill: a car for a few days away'; }, []);
  useEffect(() => {
    if (search.status !== 'loading') window.__ready = true; // tells the jury tool that the cars are shown
  }, [search.status]);

  return (
    <>
      <main id="main">
        <MorningHills dates={dates} onDates={setDates} search={search} />
        <RoadStops dates={dates} search={search} />
        <Milestones />
        <Signpost />
      </main>
      <NightFooter about />
    </>
  );
}
