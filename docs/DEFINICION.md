# Agenda Pyme — Definición de la versión 1

Agenda Pyme es un sistema web para que negocios de servicios administren su agenda de reservas y su cartera de clientes. En la versión 1 lo usa solo el personal del negocio, y cada negocio ve únicamente sus propios datos.

## Problema

Muchas pymes de servicios agendan en cuadernos, WhatsApp o planillas. Eso provoca choques de horario, reservas olvidadas y ningún historial de clientes. *Supuesto por validar en las conversaciones con pymes de marzo de 2027.*

## Usuarios y roles

| Rol | Quién es | Qué puede hacer |
| --- | --- | --- |
| ADMIN | Dueño o encargado del negocio | Todo lo del empleado, más eliminar y restaurar clientes, y administrar servicios, empleados y horario de atención |
| EMPLEADO | Profesional que atiende | Ver la agenda, crear, modificar y cancelar reservas, y registrar clientes |

## Funcionalidades de la v1

1. **Alta de la empresa:** la hace el responsable técnico desde el servidor: crea la empresa, su código y su ADMIN con una contraseña temporal. No hay registro público. También puede suspenderla y reactivarla (ver `OPERACION.md`).
2. **Inicio de sesión:** con el código de la empresa, nombre de usuario y contraseña; la sesión usa JWT. Cada empresa tiene su enlace, `/ingresar/<código>`, y ninguna pantalla muestra ni confirma otras empresas.
3. **Empleados:** el ADMIN los crea con un nombre de usuario, único en su empresa, correo opcional y una contraseña inicial, que cada empleado debe cambiar al entrar por primera vez, y los activa o desactiva. Hay un solo ADMIN por negocio.
   - Si un empleado olvida su contraseña, el ADMIN le asigna otra inicial.
   - Si la olvida el ADMIN, la restablece en persona el responsable técnico, desde el servidor (ver `OPERACION.md`). No hay recuperación por correo.
4. **Servicios:** nombre, duración en minutos, precio en pesos chilenos y estado activo o inactivo.
5. **Horario de atención:** días y horas en que el negocio atiende, con uno o más tramos por día. Lo define el ADMIN.
6. **Clientes:** nombre, RUT (opcional y único dentro del negocio), teléfono, correo y notas, con búsqueda por RUT o nombre.
   - Solo el ADMIN los elimina. Es un eliminado lógico: se conserva su historial y el ADMIN puede restaurarlos.
   - No se puede eliminar a un cliente con reservas agendadas.
   - El RUT de un cliente eliminado sigue reservado, para no duplicarlo.
7. **Reservas:** cliente, servicio, profesional, fecha y hora de inicio; la hora de término se calcula con la duración del servicio. Estados: AGENDADA, COMPLETADA, CANCELADA y NO_ASISTIO.
8. **Agenda:** vista diaria y semanal, filtrable por profesional.

## Reglas de negocio

- Un profesional no puede tener dos reservas que se traslapen.
- Un empleado solo reserva dentro del horario de atención. El ADMIN puede confirmar una excepción. Si el negocio no ha configurado su horario, no hay límite.
- Un empleado puede crear, modificar y cancelar cualquier reserva de su negocio.
- Nadie reserva en el pasado, salvo el ADMIN en casos especiales y escribiendo el motivo, que queda guardado. Hay una tolerancia de 15 minutos desde la hora de inicio, para anotar a quien llega sin hora o atrasado.
- Toda acción sobre una reserva queda en una bitácora con el usuario responsable, la fecha y la hora, para poder auditarla. Solo la ve el ADMIN y nadie puede modificarla ni borrarla.
- Una reserva cancelada libera su horario.
- La reserva guarda el precio del servicio al momento de crearse, para que el historial no cambie si después se modifica el precio.

## Requisitos de seguridad

La seguridad es el diferenciador del proyecto, así que estos requisitos son parte de la v1, no un extra.

- **Aislamiento entre negocios:** toda consulta se filtra por el negocio del usuario que inició sesión. Pedir un recurso de otro negocio responde 404, sin revelar que existe. Pruebas automatizadas lo verifican.
- **Autorización por rol** en cada endpoint.
- **Contraseñas** guardadas con BCrypt y **JWT** de corta duración.
- **Bloqueo temporal** después de varios intentos fallidos de inicio de sesión.
- **Validación** de todas las entradas y mensajes de error sin datos internos.
- **Registro de eventos de seguridad:** inicios de sesión exitosos y fallidos.
- **Datos personales mínimos:** solo se piden los datos de clientes necesarios para agendar. El diseño sigue los principios de la Ley 21.719 de protección de datos personales (revisar su fecha de entrada en vigencia, porque hay un proyecto para postergarla).

## Fuera del alcance de la v1

| Funcionalidad | Cuándo |
| --- | --- |
| Reservas online hechas por el cliente final | v2 |
| Notificaciones por correo o WhatsApp | v2 |
| Pagos online | Por definir |
| Boleta o factura electrónica | Por definir |
| App móvil nativa (la web sí será adaptable al celular) | Por definir |
| Reportes y estadísticas | v2 |
| Varias sucursales por negocio | Por definir |
| Inventario de productos | Fuera del producto |

## Modelo de datos inicial

`Negocio`, `Usuario` (con rol), `Cliente`, `Servicio`, `HorarioAtencion` y `Reserva`. Todas las tablas, salvo `Negocio`, llevan la referencia al negocio al que pertenecen.

## La v1 está terminada cuando

- La aplicación está desplegada con HTTPS.
- La demo tiene dos negocios ficticios con datos de ejemplo, y se puede mostrar que ninguno ve los datos del otro.
- El pipeline de CI corre las pruebas y los escaneos de seguridad sin vulnerabilidades altas ni críticas.
- El README explica el proyecto, cómo ejecutarlo y las decisiones de seguridad.
