// One formula draws the road and steers the car on it.
// "distance" counts bends: 0 is the top of the first bend, 1 the top of the second, and so on.
const SWING = 28;

/** The first car stands on the left, so the first bend swings right (1); then they alternate. */
export const sideOf = (bend) => (bend % 2 === 0 ? 1 : -1);

/** Where the road is across its box, in percent: a sine wave that starts and ends straight in the middle. */
export function roadX(distance, bends) {
  const fromEnd = Math.min(1, 2 * Math.min(distance, bends - distance)); // reaches 1 half a bend from either end
  const ease = fromEnd * fromEnd * (3 - 2 * fromEnd);
  return 50 + SWING * Math.sin(Math.PI * distance) * ease;
}

/** The whole road as an SVG path in a box 100 wide and 100 tall per bend, running on past both ends. */
export function roadPath(bends) {
  const points = Array.from({ length: bends * 100 + 1 }, (_, i) => `${roadX(i / 100, bends).toFixed(2)} ${i}`);
  return `M50 -60L${points.join('L')}L50 ${bends * 100 + 60}`;
}
