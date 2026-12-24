/** Las líneas de una agenda y un punto que marca la hora. */
export function Logo() {
  return (
    <p className="logo">
      <svg viewBox="0 0 32 32" aria-hidden="true">
        <rect width="32" height="32" rx="9" />
        <path d="M9 11h14M9 16h8M9 21h11" />
        <circle cx="22.5" cy="16" r="2.3" />
      </svg>
      Agenda Pyme
    </p>
  );
}
