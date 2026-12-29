// Drawings, not photographs: one saloon and one off-roader, in side view and facing right.
// Both use a 480 x 190 canvas with the ground at y = 176.

function Wheel({ x, y, r, chunky }) {
  const spokes = [0, 72, 144, 216, 288];
  return (
    <g className="wheel">
      <circle cx={x} cy={y} r={r} fill="#2b2a2e" />
      {chunky && <circle cx={x} cy={y} r={r - 1.5} fill="none" stroke="#46444a" strokeWidth="3" strokeDasharray="5 4" />}
      <circle cx={x} cy={y} r={r * 0.64} fill="#d9d4c8" />
      <circle cx={x} cy={y} r={r * 0.56} fill="#8d8a86" />
      {spokes.map((angle) => (
        <path key={angle} d={`M${x - r * 0.09} ${y}L${x - r * 0.13} ${y - r * 0.57}h${r * 0.26}L${x + r * 0.09} ${y}z`}
          fill="#e9e4d8" transform={`rotate(${angle} ${x} ${y})`} />
      ))}
      <circle cx={x} cy={y} r={r * 0.15} fill="#e9e4d8" />
    </g>
  );
}

function Saloon() {
  return (
    <>
      <ellipse cx="240" cy="177" rx="212" ry="7" fill="#2b2430" opacity="0.28" />
      <path d="M40 150h400v10H48z" fill="#2b2a2e" />
      {/* body */}
      <path d="M24 118c0-15 3-26 10-31 13-7 38-10 66-13 26-20 62-41 98-45 34-3 66-1 88 9 22 10 42 25 60 38 38 3 76 11 92 22 11 8 16 20 16 36 0 11-3 18-11 20H36c-9-2-12-14-12-36z" fill="var(--paint)" />
      {/* light on the roof and shoulder, shade along the sill */}
      <path d="M100 74c26-20 62-41 98-45 34-3 66-1 88 9 22 10 42 25 60 38l-9-1c-18-13-36-25-56-33-22-8-52-9-80-7-34 4-66 21-92 40z" fill="#fff" opacity="0.3" />
      <path d="M30 98c70-12 300-14 404 4l6 6c-110-15-330-14-412-2z" fill="#fff" opacity="0.2" />
      <path d="M25 128c120 8 300 8 429 2 0 14-3 22-11 24H36c-7-2-10-12-11-26z" fill="#1d1520" opacity="0.2" />
      {/* windows */}
      <path d="M118 76c22-17 50-32 80-36l14-1v36z" fill="#33424d" />
      <path d="M221 38c24-1 44 1 60 8 17 8 32 18 45 29l-105 1z" fill="#33424d" />
      <path d="M150 57l-17 19h22l34-34c-14 3-27 9-39 15zM250 39l-29 33v4h16l33-34c-6-2-13-3-20-3z" fill="#fff" opacity="0.18" />
      {/* doors and handles */}
      <path d="M216 39v112M326 76c3 20 2 45-7 70M122 77c-4 18 2 34 14 46" fill="none" stroke="#1d1520" strokeOpacity="0.35" strokeWidth="2" />
      <path d="M182 92h18M288 92h18" stroke="#1d1520" strokeOpacity="0.5" strokeWidth="4" strokeLinecap="round" />
      <path d="M322 74c2-8 8-11 18-10 5 1 7 5 6 11z" fill="var(--paint)" stroke="#1d1520" strokeOpacity="0.3" strokeWidth="1.5" />
      {/* lights and bumpers */}
      <path d="M398 88c18 3 32 8 40 13-12 5-30 3-44-3z" fill="#fff3cf" />
      <path d="M27 92c8-5 20-8 34-9-1 10-10 17-35 20z" fill="#b3261e" />
      <path d="M418 124h34v12h-30z" fill="#2b2a2e" />
      {/* wheel arches */}
      <path d="M69 154a40 40 0 0 1 80 0zM329 154a40 40 0 0 1 80 0z" fill="#221d26" />
      <Wheel x={109} y={145} r={31} />
      <Wheel x={369} y={145} r={31} />
    </>
  );
}

function OffRoader() {
  return (
    <>
      <ellipse cx="238" cy="177" rx="206" ry="7" fill="#2b2430" opacity="0.28" />
      <path d="M44 132h386v14H44z" fill="#2b2a2e" />
      {/* spare wheel on the back door */}
      <rect x="25" y="62" width="19" height="62" rx="7" fill="#2b2a2e" />
      {/* hard top */}
      <path d="M50 22c0-7 4-10 11-10h196c8 0 13 3 16 10l21 54H50z" fill="#33302f" />
      <path d="M53 18c2-4 5-6 9-6h195c6 0 10 2 13 6z" fill="#fff" opacity="0.16" />
      {/* body: flat sides, upright bonnet */}
      <path d="M44 76h252l118 7c9 1 14 6 15 14l3 40H44z" fill="var(--paint)" />
      <path d="M44 76h252l118 7c5 1 9 3 12 7L294 84H44z" fill="#fff" opacity="0.28" />
      <path d="M44 118h386l2 19H44z" fill="#1d1520" opacity="0.18" />
      {/* windows */}
      <path d="M64 27h82v45H64zM156 27h96l19 45H156z" fill="#3b4b56" />
      <path d="M98 27L70 72h18l28-45zM196 27l-28 45h20l28-45z" fill="#fff" opacity="0.16" />
      {/* door, hinges, handle, mirror */}
      <path d="M152 76v58h112c12-12 15-34 14-58" fill="none" stroke="#1d1520" strokeOpacity="0.4" strokeWidth="2.5" />
      <path d="M270 92h13M268 116h13M292 84v18" stroke="#1d1520" strokeOpacity="0.45" strokeWidth="4" />
      <path d="M164 92h20" stroke="#1d1520" strokeOpacity="0.55" strokeWidth="5" strokeLinecap="round" />
      <rect x="270" y="56" width="15" height="19" rx="4" fill="#2b2a2e" />
      {/* bonnet vent, lamp, grille edge, bumpers */}
      <path d="M322 100h44M322 107h44" stroke="#1d1520" strokeOpacity="0.35" strokeWidth="3" />
      <rect x="415" y="88" width="13" height="25" rx="6" fill="#fff3cf" />
      <rect x="404" y="78" width="10" height="9" rx="3" fill="#e8913a" />
      <rect x="44" y="88" width="9" height="24" rx="2" fill="#b3261e" />
      <path d="M420 122h36c5 0 7 3 7 7v8c0 4-2 6-7 6h-36zM30 126h26v16H30z" fill="#2b2a2e" />
      {/* square flared arches and side step */}
      <path d="M62 142l10-34c2-7 6-10 13-10h54c7 0 11 3 13 10l10 34zM312 142l10-34c2-7 6-10 13-10h54c7 0 11 3 13 10l10 34z" fill="#2b2a2e" />
      <path d="M170 142h134v8H170z" fill="#46444a" />
      <Wheel x={112} y={137} r={39} chunky />
      <Wheel x={362} y={137} r={39} chunky />
    </>
  );
}

// The API knows a car's make, model and price, not its shape. Known off-roaders get the off-roader
// drawing; every other car gets the saloon.
const OFF_ROADERS = /\b(thar|jimny|wrangler|gurkha|defender|bronco|scorpio)\b/i;
const PAINTS = ['#c4513a', '#d99a3d', '#ece5d6', '#5b6f9c', '#2f7376'];

/** The same car always gets the same paint, whatever else is in the list. */
const paintOf = (id) => PAINTS[[...id].reduce((sum, letter) => sum + letter.charCodeAt(0), 1) % PAINTS.length];

/** Decorative: the car's name is always written next to it, so screen readers skip the drawing. */
export default function CarDrawing({ car }) {
  return (
    <svg className="car-drawing" viewBox="0 0 480 190" style={{ '--paint': paintOf(car.id) }} aria-hidden="true">
      {OFF_ROADERS.test(car.model) ? <OffRoader /> : <Saloon />}
    </svg>
  );
}
