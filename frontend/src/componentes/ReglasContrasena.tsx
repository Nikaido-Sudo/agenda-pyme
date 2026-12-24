/** Las mismas reglas de ContrasenaSegura en el backend, que es quien las exige. Aquí solo guían. */
const REGLAS: [string, (c: string) => boolean][] = [
  ['12 caracteres o más', (c) => [...c].length >= 12],
  ['Una mayúscula', (c) => /\p{Lu}/u.test(c)],
  ['Una minúscula', (c) => /\p{Ll}/u.test(c)],
  ['Un símbolo, como - ! o #', (c) => /[^\p{L}\p{Nd}\s\p{Cc}]/u.test(c)],
];

export function contrasenaSegura(contrasena: string): boolean {
  return REGLAS.every(([, cumple]) => cumple(contrasena)) && new TextEncoder().encode(contrasena).length <= 72;
}

export function ReglasContrasena({ contrasena }: { contrasena: string }) {
  return (
    <ul className="reglas">
      {REGLAS.map(([texto, cumple]) => {
        const lista = cumple(contrasena);
        return (
          <li key={texto} className={lista ? 'cumple' : undefined}>
            <span aria-hidden="true">{lista ? '✓' : '○'}</span> {texto}
            {lista && <span className="solo-lector"> (cumple)</span>}
          </li>
        );
      })}
    </ul>
  );
}
