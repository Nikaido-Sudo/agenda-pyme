/** Las líneas de una agenda y un punto que marca la hora. Dentro de la aplicación lleva el nombre de la empresa. */
export function Logo({ nombre = 'Agenda Pyme' }: { nombre?: string | undefined }) {
  return (
    <p className="logo">
      <svg viewBox="0 0 32 32" aria-hidden="true">
        <rect width="32" height="32" rx="9" />
        <path d="M9 11h14M9 16h8M9 21h11" />
        <circle cx="22.5" cy="16" r="2.3" />
      </svg>
      <span>{nombre}</span>
    </p>
  );
}
