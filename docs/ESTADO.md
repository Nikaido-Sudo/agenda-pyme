# Agenda Pyme — Estado del proyecto

Foto al **27-12-2026**, con `main` en `b3601a4` más el commit que actualiza este archivo. Los datos salen del repositorio y de ejecutar las pruebas el 24-12-2026; desde entonces solo cambió la documentación.

**En resumen:** el backend cubre las funciones de la v1 y el frontend también. La v1 **no está terminada**: faltan el despliegue con HTTPS, la demo, el pipeline de CI, los escaneos de seguridad y actualizar el README.

## 1. Commits

El 27-12-2026 se reescribió el historial para quitar de los commits el correo personal y la coautoría de Claude. Cambiaron los códigos de todos los commits, no los archivos, las fechas ni los títulos. Los de la tabla están en `origin/main`.

| Commit | Fecha | Qué hizo |
| --- | --- | --- |
| `5e6b1ea` | 21-12 | Proyecto base: Spring Boot y PostgreSQL 18 con Docker Compose |
| `303df33` | 22-12 | Manual de instalación del entorno |
| `a5a4faf` | 23-12 | Definición de la v1, manual de instalación y README |
| `7624042` | 23-12 | Esquema inicial de la base de datos (V1) |
| `fbb9d07` | 23-12 | Entidades y repositorios de Cliente y Servicio |
| `0387493` | 23-12 | Instrucciones y permisos para Claude Code |
| `dbd428a` | 23-12 | Modo manual por defecto en Claude Code |
| `9d71685` | 23-12 | Servicios de Cliente y Servicio con prueba de aislamiento |
| `f5ae7d2` | 23-12 | PostgreSQL 18 también en las pruebas |
| `3425ad9` | 23-12 | Nombre de servicio único sin distinguir mayúsculas (V2) |
| `61284ed` | 23-12 | RUT opcional de clientes y búsqueda por RUT (V3) |
| `fd07c83` | 23-12 | Estado del proyecto al cierre de la semana 2 |
| `5e6fe51` | 23-12 | Registro de negocio con su ADMIN (reemplazado después, ver sección 5) |
| `93b6e35` | 23-12 | Inicio de sesión con bloqueo por intentos fallidos |
| `9fd54f3` | 23-12 | Sesiones con JWT y endpoints de registro e ingreso |
| `111827a` | 23-12 | API REST de clientes y servicios con permisos por rol |
| `943f5a0` | 23-12 | La aplicación escucha solo en 127.0.0.1 en desarrollo |
| `16047b7` | 23-12 | Estado del proyecto al cierre de la semana 3 |
| `e8fb56c` | 23-12 | Empleados con contraseña inicial y cierre de sesiones (V4) |
| `6b2c23a` | 23-12 | Restablecer contraseñas de empleados y del ADMIN |
| `20f785e` | 23-12 | Actualización del estado del proyecto |
| `81d858c` | 23-12 | Horario de atención con varios tramos por día (V5) |
| `1140c7f` | 24-12 | Reservas con bitácora de auditoría (V6) |
| `71c2a2c` | 24-12 | Actualización del estado del proyecto |
| `a4e84e0` | 24-12 | Frontend con ingreso, registro y cambio de contraseña |
| `9dd03eb` | 24-12 | Manual: Node y ejecución del frontend |
| `0cbb202` | 24-12 | Ocultar textos internos en los errores de la API |
| `69f59d2` | 24-12 | Agenda del día con creación y cambios de reservas |
| `15dfc45` | 24-12 | Pantalla de servicios y menú de secciones |
| `0e1d0d1` | 24-12 | Pantalla de clientes y eliminado lógico (V7) |
| `11a95cf` | 24-12 | Pantalla de horario de atención |
| `6efa8af` | 24-12 | Vista semanal y filtro por profesional |
| `3fd0e6d` | 24-12 | Pantalla de empleados |
| `dd35023` | 24-12 | Arreglo de la lista de profesionales y del botón «Nueva reserva» |
| `0b7e784` | 24-12 | Alta de empresas desde el servidor e ingreso con empresa y usuario (V8) |
| `cc14f58` | 24-12 | Este documento de estado |
| `b003943` | 24-12 | Bitácora en el detalle de la reserva |
| `bbee56e` | 24-12 | Estado del proyecto al completar las pantallas de la v1 |
| `8bf0797` | 24-12 | Reglas para el cierre de la v1 |
| `382501e` | 24-12 | Commits sin la coautoría de Claude |
| `0e0aaaf` | 24-12 | Comentarios en controladores, servicios y entidades |
| `b0caab9` | 24-12 | Guía para levantar el sistema |
| `38bd1bf` | 25-12 | Propuesta de usuarios de base de datos con permisos mínimos |
| `216c702` | 27-12 | Este documento al día |
| `b3601a4` | 27-12 | Commit vacío para comprobar el correo privado |

La guía para encender y apagar el sistema está en [LEVANTAR.md](LEVANTAR.md).

## 2. Migraciones

Las 8 están aplicadas en la base local, así que **ninguna se puede editar**, tampoco la V8.

| Migración | Tablas que crea | Qué más hace |
| --- | --- | --- |
| V1 `esquema_inicial` | `negocio`, `usuario`, `cliente`, `servicio`, `horario_atencion`, `reserva` | Extensión `btree_gist`, FK compuestas `(negocio_id, id)`, `CHECK` y `EXCLUDE` contra reservas traslapadas |
| V2 `nombre_servicio_unico_sin_mayusculas` | Ninguna | Índice único por negocio y nombre en minúsculas |
| V3 `rut_cliente` | Ninguna | `cliente.rut`, con formato y único por negocio |
| V4 `empleados` | Ninguna | `usuario.debe_cambiar_contrasena` y `version_sesion`; un solo ADMIN por negocio |
| V5 `horario_sin_traslapes` | Ninguna | `EXCLUDE` contra tramos cruzados en un mismo día |
| V6 `bitacora_reservas` | `reserva_bitacora` | Triggers que rechazan `UPDATE`, `DELETE` y `TRUNCATE` |
| V7 `cliente_eliminado` | Ninguna | `cliente.eliminado_en` y `eliminado_por`: ambos o ninguno |
| V8 `ingreso_por_empresa` | Ninguna | `negocio.codigo` y `usuario.nombre_usuario`, completados en las cuentas existentes; correo opcional y ya no único |

## 3. Clases por paquete

En `cl.agendapyme`. Antes de `dbd428a` solo existían las marcadas con \*.

| Paquete | Clases |
| --- | --- |
| (raíz) | `AgendaPymeApplication`\* |
| `cliente` | `Cliente`\*, `ClienteRepository`\*, `ClienteService`, `ClienteController`, `ClienteDatos`, `ClienteRespuesta`, `ClienteEliminadoRespuesta` |
| `servicio` | `Servicio`\*, `ServicioRepository`\*, `ServicioService`, `ServicioController`, `ServicioDatos`, `ServicioRespuesta` |
| `horario` | `HorarioAtencion`, `HorarioRepository`, `HorarioService`, `HorarioController`, `HorarioDatos`, `TramoDatos` |
| `reserva` | `Reserva`, `ReservaRepository`, `ReservaService`, `ReservaController`, `ReservaDatos`, `ReservaRespuesta`, `EstadoReserva`, `AccionReserva`, `ReservaBitacora`, `BitacoraRepository`, `BitacoraRespuesta` |
| `usuario` | `Usuario`, `UsuarioRepository`, `Rol`, `EmpleadoService`, `EmpleadoController`, `EmpleadoDatos`, `EmpleadoRespuesta`, `ContrasenaInicialDatos`, `ProfesionalService`, `ProfesionalController`, `ProfesionalRespuesta` |
| `negocio` | `Negocio`, `NegocioRepository`, `AdministracionNegocios`, `NegocioDatos`, `NegociosComando` |
| `seguridad` | `SeguridadConfig`, `AuthController`, `AutenticacionService`, `LoginDatos`, `CambioContrasenaDatos`, `Sesion`, `TokenService`, `JwtPropiedades`, `UsuarioActual`, `VerificadorSesion`, `CredencialesInvalidasException`, `RestablecerAdminService`, `RestablecerAdminComando` |
| `comun` | `ManejadorErrores`, `RecursoNoEncontradoException`, `RecursoDuplicadoException`, `ConflictoException`, `ReglaNegocioException`, `ContrasenaSegura`, `Rut`, `RutValido`, `Consola`, `ContrasenaTemporal` |

`RegistroService` y `RegistroDatos` se eliminaron en `0b7e784`.

El frontend está en `frontend/src/`, con 7 páginas: ingresar, cambiar contraseña, agenda, clientes, servicios, horario y empleados.

## 4. Endpoints

Solo `POST /api/auth/login` y `GET /actuator/health` son públicos.

| Método y ruta | Quién |
| --- | --- |
| `POST /api/auth/login` | Público |
| `POST /api/auth/cambiar-contrasena` | Con sesión, incluso con el cambio pendiente |
| `GET /api/clientes`, `GET /api/clientes/{id}` | ADMIN y EMPLEADO |
| `POST /api/clientes`, `PUT /api/clientes/{id}`, `POST /api/clientes/buscar-por-rut` | ADMIN y EMPLEADO |
| `GET /api/clientes/eliminados`, `POST /api/clientes/{id}/eliminar`, `POST /api/clientes/{id}/restaurar` | ADMIN |
| `GET /api/servicios`, `GET /api/servicios/{id}` | ADMIN y EMPLEADO |
| `POST /api/servicios`, `PUT /api/servicios/{id}`, `POST /api/servicios/{id}/activar`, `POST /api/servicios/{id}/desactivar` | ADMIN |
| `GET /api/horario` | ADMIN y EMPLEADO |
| `PUT /api/horario` | ADMIN |
| `GET /api/reservas`, `GET /api/reservas/{id}`, `POST /api/reservas`, `PUT /api/reservas/{id}` | ADMIN y EMPLEADO |
| `POST /api/reservas/{id}/cancelar`, `.../completar`, `.../no-asistio` | ADMIN y EMPLEADO |
| `GET /api/reservas/{id}/bitacora` | ADMIN |
| `GET /api/profesionales` | ADMIN y EMPLEADO |
| `GET /api/empleados`, `POST /api/empleados` | ADMIN |
| `POST /api/empleados/{id}/activar`, `.../desactivar`, `.../restablecer-contrasena` | ADMIN |

Los comandos del servidor no son endpoints: `crear-negocio`, `listar-negocios`, `suspender-negocio`, `reactivar-negocio` y `restablecer-admin` (ver `OPERACION.md`).

## 5. Pruebas

**`./mvnw test`, 24-12-2026: 116 ejecutadas, 0 fallos, 0 errores, 0 omitidas. `BUILD SUCCESS` en cerca de 1 minuto y medio.** Es posterior al último cambio del backend, que solo agregó comentarios a los controladores, sus servicios y las entidades. Usa PostgreSQL 18 real con Testcontainers.

| Clase | Ejecutadas | Qué comprueba |
| --- | --- | --- |
| `AislamientoNegociosTest` | 17 | Clientes y servicios de otro negocio, en los servicios y en la base |
| `AislamientoApiTest` | 9 | Lo mismo por HTTP, permisos por rol, clientes eliminados y errores sin datos internos |
| `ReservasApiTest` | 18 | Reglas de reservas, excepciones, bitácora, concurrencia y aislamiento |
| `HorarioApiTest` | 8 | Tramos, cruces, permisos, aislamiento y cambios simultáneos |
| `EmpleadosApiTest` | 10 | Empleados, contraseña inicial, cierre de sesiones y aislamiento |
| `AutenticacionTest` | 9 | Bloqueo, cuentas inactivas y mensajes que no revelan cuentas |
| `AuthApiTest` | 6 | JWT, tokens alterados o vencidos y ausencia de registro público |
| `RestablecerContrasenaTest` | 4 | Restablecer a un empleado y al ADMIN |
| `AdministracionNegociosTest` | 5 | Crear, listar, suspender y reactivar empresas |
| `MigracionV8Test` | 1 | V8 sobre cuentas antiguas inventadas |
| `RutTest` | 19 | Formato y dígito verificador (cuenta cada caso) |
| `ContrasenaSeguraTest` | 9 | Reglas de contraseña (cuenta cada caso) |
| `AgendaPymeApplicationTests` | 1 | La aplicación arranca |

**`npm test`, mismo día: 52 pruebas en 8 archivos, sin fallos.** Usan un backend simulado: no prueban la integración.

La integración se revisó con recorridos automáticos en Brave, contra el backend y bases desechables. Los guiones **no están en el repositorio** y no se repiten solos.

### Lo que no está probado
- Celulares reales, Firefox y Safari: solo Brave, con tamaños de pantalla simulados.
- El arreglo de la lista de profesionales en el celular. El problema original no se pudo reproducir.
- `reactivar-negocio` y `restablecer-admin` ejecutados desde la terminal: solo se probó su lógica. `crear-negocio`, `suspender-negocio` y `listar-negocios` sí se ejecutaron, a mano y una vez.
- Uso con muchos datos o muchos usuarios a la vez.
- Lectores de pantalla.
- Restaurar un respaldo: no existe un procedimiento.

## 6. Lo que se hizo fuera de la definición original

Comparado con `DEFINICION.md` en `a5a4faf` y `CLAUDE.md` en `0387493`. La definición se fue actualizando con las reglas acordadas.

### Pedido o decidido por el responsable del proyecto

| Cambio | Motivo |
| --- | --- |
| RUT opcional; la búsqueda por teléfono se quitó | Identificar al cliente con un dato único |
| Bloqueo tras 3 intentos por 30 minutos, JWT de 1 hora y contraseñas de 12 o más caracteres | La definición no fijaba valores |
| Contraseña inicial de cambio obligatorio y un solo ADMIN por negocio | El ADMIN entrega las cuentas a su equipo |
| Restablecer al ADMIN en persona y desde el servidor | Evitar la recuperación por correo |
| Varios tramos de horario por día | Permitir la pausa de almuerzo |
| Excepciones del ADMIN fuera de horario y en el pasado. **La definición lo prohibía** | Casos especiales, con confirmación o motivo |
| Bitácora de reservas | Auditar quién hizo cada cambio |
| Eliminado lógico de clientes, solo ADMIN | No perder el historial |
| Sin registro público; ingreso con empresa y usuario. **Reemplaza lo definido** | Vender el sistema a cada pyme y no mostrar otras empresas |
| Modo claro y oscuro, y foto en el acceso | Estilo pedido para la interfaz |

### Propuesto por Claude

«No consta» significa que no hay registro de haberlo preguntado antes de hacerlo: conviene revisarlo.

| Cambio | Motivo | ¿Se consultó? |
| --- | --- | --- |
| Tolerancia de 15 minutos | Anotar a quien llega sin hora | Sí |
| Nombre de servicio único sin distinguir mayúsculas | Evitar «Corte» y «corte» | Sí |
| Suspender, reactivar y listar empresas | Cortar el acceso, por ejemplo si no pagan | Sí |
| Versión de sesión en el JWT | Cerrar sesiones de inmediato, sin esperar que venzan | No consta |
| `GET /api/profesionales` | Elegir quién atiende sin mostrar datos de contacto | No consta |
| Error 409 si dos personas editan la misma reserva | No pisar cambios ajenos | No consta |
| Rango máximo de 31 días al listar reservas | Evitar consultas enormes | No consta |
| Completar o marcar inasistencia solo cuando la reserva ya comenzó | Evitar cierres por error | No consta |
| Recordar en el equipo el código de la empresa | No escribirlo cada vez | Sí |
| Escuchar solo en 127.0.0.1 | No exponer el desarrollo en la red | No consta |
| `docs/OPERACION.md` | Documentar los comandos del servidor | No consta |

Fuera del repositorio se instalaron nvm y Node 26, que agregaron 4 líneas a `~/.bashrc`.

## 7. Decisiones de diseño

- **Aislamiento en dos capas:** el negocio sale del JWT y toda consulta lo exige; además, las FK compuestas impiden mezclar negocios en la base.
- **Lo ajeno responde 404,** igual que lo inexistente.
- **El rol no va en el JWT.** Cada solicitud consulta usuario, negocio y versión de sesión. Cuesta consultas extra, pero un cambio rige de inmediato.
- **Las reglas críticas también están en la base:** traslapes, unicidad, formatos y bitácora inmutable resisten solicitudes simultáneas.
- **La bitácora guarda identificadores,** no nombres ni RUT.
- **El RUT no va en la URL,** porque las URL quedan en registros.
- **El horario se guarda por semana completa:** queda todo lo nuevo o todo lo anterior.
- **Al agendar se bloquea la fila del cliente,** para que no lo eliminen al mismo tiempo.
- **Comandos en vez de un panel web** para administrar empresas: un panel con acceso a todas sería el punto más delicado.
- **Un solo mensaje de error al ingresar,** y siempre se calcula un hash, para no revelar qué cuentas existen.
- **La sesión del navegador vive en `sessionStorage`:** se borra al cerrar la pestaña, pero un script malicioso en la página podría leerla.
- **Lista desplegable propia** en vez de `<select>`, para controlar dónde aparece.

## 8. Pendientes y riesgos

### Falta para terminar la v1
- Despliegue con HTTPS.
- Demo con dos negocios ficticios.
- CI con pruebas y escaneos de seguridad. El README menciona GitHub Actions, pero **no hay ningún pipeline**.
- README: todavía dice que el frontend está en construcción y no explica cómo crear la primera empresa.

### Riesgos de seguridad

Los marcados **[Alto]** se corrigen antes de cerrar la v1.

- **[Alto] Bloqueo malicioso:** quien conozca un código de empresa y un usuario puede bloquear esa cuenta con 3 intentos, y repetirlo. No hay límite de intentos por IP.
- **Sin escaneo de dependencias del backend.** En el frontend, `npm audit --omit=dev` no encontró vulnerabilidades el 24-12-2026; no cubre las herramientas de desarrollo.
- **Sin política de contenido (CSP)** para el frontend: hay que definirla al desplegar.
- **[Alto] La aplicación se conecta como superusuario de PostgreSQL.** `agenda_app` es el dueño de las tablas y además superusuario: podría quitar los triggers de la bitácora, borrar tablas o ejecutar programas en el contenedor de la base. Hay una propuesta en la sección 9, **sin implementar**.
- **Los eventos de ingreso van solo al log.** No hay retención ni alertas definidas.
- **Reactivar una empresa antes de una hora** puede revivir sesiones previas a la suspensión, porque no aumenta su versión. Se deduce del código; no hay una prueba.
- No se ha hecho una revisión de seguridad externa.

### Riesgos funcionales
- **Zona horaria:** la pantalla usa la del equipo y el backend, la del negocio. Si no coinciden, las horas pueden verse corridas.
- **Un cliente puede tener dos reservas a la misma hora** con profesionales distintos. Se mantiene permitido mientras el responsable no decida lo contrario.
- **Al desactivar a un empleado,** sus reservas agendadas siguen a su nombre. La pantalla lo advierte.
- **Sin paginación:** clientes y servicios se cargan completos.
- **La bitácora no registra las notas:** si solo cambian ellas, queda la acción, pero no el texto.
- Un tramo de horario no puede pasar de medianoche.

### Decisiones por tomar
- Borrar o anonimizar datos personales si un cliente lo pide (Ley 21.719). El eliminado lógico **no** cumple esa función.
- Cambiar al ADMIN de una empresa. No hay un comando.
- Corregir el nombre, el correo o el usuario de un empleado. Hoy no se puede.
- Respaldos de la base de datos.

## 9. Propuesta: usuarios de base de datos con permisos mínimos

**Estado: propuesta, sin implementar.** Nada de esta sección existe todavía en el código ni en la base. Se empieza cuando el responsable del proyecto lo pida.

Son usuarios de PostgreSQL, no cuentas para ingresar a Agenda Pyme.

| Usuario | Quién lo usa | Qué puede hacer |
| --- | --- | --- |
| `agenda_app` (el actual) | Solo Flyway, al aplicar migraciones | Todo |
| `agenda_web` (nuevo) | La aplicación y los comandos del servidor | Lo que muestra la tabla siguiente |
| `agenda_consulta` (nuevo) | El responsable técnico, para mirar los datos | Solo leer, sin los hashes de las contraseñas |

Permisos de `agenda_web`:

| Tabla | Leer | Agregar | Modificar | Borrar |
| --- | --- | --- | --- | --- |
| `negocio`, `usuario`, `cliente`, `servicio`, `reserva` | Sí | Sí | Sí | No |
| `horario_atencion` | Sí | Sí | No | Sí |
| `reserva_bitacora` | Sí | Sí | No | No |
| `flyway_schema_history` | No | No | No | No |

### Qué habría que hacer
1. Un script que cree `agenda_web` y `agenda_consulta`, con sus contraseñas en `.env` y nunca en una migración.
2. Una migración V9 con los permisos. Desde entonces, cada migración que cree una tabla debe dar los suyos.
3. Conectar la aplicación con `agenda_web` y dejar `agenda_app` solo para Flyway.
4. Ejecutar todas las pruebas con `agenda_web` y agregar una que compruebe los permisos de ambos usuarios nuevos.
5. Ensayarlo en una base desechable antes de aplicarlo en la local.
6. Actualizar la instalación, la operación y las demás guías.

### Límites
- Protege si alguien logra ejecutar SQL a través de la aplicación, **no** si toma control del servidor: Flyway corre al arrancar, así que la contraseña de `agenda_app` sigue en el `.env`. Separarla se puede decidir en el despliegue.
- `agenda_web` puede leer y modificar los datos de las empresas, porque la aplicación lo necesita.
- `agenda_consulta` vería los datos personales de todas las empresas: se usaría solo en el servidor y sin compartirlo.
