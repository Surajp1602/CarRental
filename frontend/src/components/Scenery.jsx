// Small drawings used along the road. All are decorative.
export function Tree({ className = '', tone = '#6f7f4f' }) {
  return (
    <svg className={`tree ${className}`} viewBox="0 0 90 130" aria-hidden="true">
      <ellipse cx="45" cy="124" rx="30" ry="5" fill="#2b2430" opacity="0.18" />
      <path d="M41 74h8l3 50H38z" fill="#6b4a3a" />
      <path d="M45 4c18 0 24 15 22 26 13 5 17 19 9 31-7 11-21 14-31 12-11 3-26-1-32-12-6-11-2-26 10-31C21 18 28 4 45 4z" fill={tone} />
      <path d="M45 4c18 0 24 15 22 26 13 5 17 19 9 31-6 9-16 13-25 13 14-12 14-28 5-37 5-13 0-26-11-33z" fill="#2b2430" opacity="0.14" />
    </svg>
  );
}

/** The small car that follows the road, seen from above and facing down the page. */
export function CarFromAbove() {
  return (
    <svg viewBox="0 0 44 84" aria-hidden="true">
      <rect x="4" y="5" width="40" height="78" rx="12" fill="#2b2430" opacity="0.25" />
      <path d="M0 16h5v14H0zM37 16h5v14h-5zM0 55h5v14H0zM37 55h5v14h-5z" fill="#2b2a2e" />
      <rect x="2" y="1" width="38" height="78" rx="12" fill="#c4513a" />
      <path d="M8 17c8-4 18-4 26 0l-3 10H11z" fill="#33424d" />
      <path d="M7 58c9 5 19 5 28 0l-4-10H11z" fill="#33424d" />
      <rect x="11" y="27" width="20" height="21" rx="3" fill="#d8705b" />
      <path d="M6 72h7v5H9zM36 72h-7v5h4z" fill="#fff3cf" />
    </svg>
  );
}
