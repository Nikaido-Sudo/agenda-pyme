# Agenda Pyme — instrucciones para Claude Code

Sistema web de reservas y clientes para pymes de servicios, con varios negocios en la misma aplicación. El diferenciador del proyecto es la **seguridad desde el diseño**. El alcance de la v1 está en `docs/DEFINICION.md` y la instalación del entorno en `docs/INSTALACION.md`.

## Forma de trabajo
- Responde siempre en español.
- El desarrollador está aprendiendo: antes de cada cambio explica qué vas a hacer y por qué, y al terminar resume qué cambió.
- Trabaja en pasos pequeños. Después de cada paso, compila y ejecuta las pruebas.
- Commits pequeños con mensajes en español y prefijo convencional (`feat:`, `fix:`, `docs:`, `test:`, `refactor:`).
- **Nunca hagas `git push` sin confirmación explícita.**
- Si una decisión es de producto o de negocio (alcance, reglas, nombres visibles para el usuario), pregunta en vez de decidir.

## Stack
- Java 25 (Temurin, instalado con SDKMAN), Maven Wrapper (`./mvnw`)
- Spring Boot 4: Web, Security, Data JPA, Validation, Actuator
- PostgreSQL 18 en Docker Compose, migraciones con Flyway
- Pruebas: JUnit 5, AssertJ, Testcontainers (`TestcontainersConfiguration`)
- Frontend: React + TypeScript con Vite, pruebas con Vitest. Node 26 LTS instalado con nvm

## Comandos
```bash
docker compose start                 # levantar PostgreSQL (desde la raíz)
docker compose ps                    # debe mostrar "healthy"
cd backend && ./mvnw test            # ejecutar todas las pruebas
cd backend && ./mvnw spring-boot:run -Dspring-boot.run.jvmArguments="-Xmx512m"
cd frontend && npm test              # tipos y pruebas del frontend
cd frontend && npm run dev           # http://127.0.0.1:5173, necesita el backend
```

## Estructura
- `backend/src/main/java/cl/agendapyme/<modulo>/`: un paquete por módulo de negocio (`cliente`, `servicio`, `reserva`...), con entidad, repositorio, servicio y datos de entrada.
- `backend/src/main/java/cl/agendapyme/comun/`: excepciones y utilidades compartidas.
- `backend/src/main/resources/db/migration/`: migraciones Flyway (`V<n>__descripcion.sql`).
- `frontend/src/`: `api/` (único lugar que llama al backend), `sesion/`, `paginas/`, `componentes/` y `pruebas/`. `estilos.css` parte desde el celular.

## Reglas de seguridad (no negociables)
1. **Aislamiento entre negocios:** toda consulta se filtra por `negocioId`. Los repositorios extienden `org.springframework.data.repository.Repository`, **no** `JpaRepository`, y **no exponen `findById`**: solo métodos como `findByIdAndNegocioId`.
2. Un recurso de otro negocio se trata igual que uno inexistente: `RecursoNoEncontradoException` (HTTP 404). Nunca se revela que existe.
3. Toda funcionalidad nueva que lea o modifique datos de un negocio necesita una prueba de aislamiento en `AislamientoNegociosTest` o similar.
4. Nunca leas, muestres ni modifiques `.env`. Las credenciales solo existen ahí y nunca se versionan.
5. Las migraciones de Flyway ya aplicadas **nunca se editan**: todo cambio va en una migración nueva.
6. Los puertos de Docker se publican siempre como `127.0.0.1:<puerto>:<puerto>`.
7. Toda entrada se valida con Bean Validation (records con anotaciones `jakarta.validation`).
8. Los mensajes de error nunca exponen trazas, consultas SQL ni datos internos.
9. Las reglas críticas también se protegen en la base de datos (FK compuestas `(negocio_id, id)`, `CHECK`, `EXCLUDE`), no solo en Java.

## Convenciones de código
- Nombres de dominio en español (`Cliente`, `Reserva`, `negocioId`); términos técnicos estándar en inglés (`Repository`, `Service`, `Exception`).
- Inyección por constructor. Sin Lombok.
- Datos de entrada y salida como `record`. Las entidades no se exponen directamente en la API.
- Entidades con constructor `protected` vacío para JPA y métodos de negocio en vez de setters.
- IDs `UUID`, fechas y horas como `Instant` (`TIMESTAMPTZ`), precios en pesos chilenos como `int`.
- `spring.jpa.hibernate.ddl-auto=validate`: el esquema lo cambia solo Flyway.

## Restricciones del equipo
- El notebook tiene 8 GB de RAM: usa `-Xmx512m` para la aplicación y evita dejar procesos pesados corriendo en paralelo.

## Reglas de la etapa actual: cierre de la v1
- **Alcance congelado:** solo se trabaja en lo listado en "Falta para terminar la v1" y en los riesgos de seguridad altos de `docs/ESTADO.md`. No agregues funcionalidades nuevas ni cambies reglas de negocio.
- Toda decisión que no te haya pedido explícitamente se consulta antes de implementarla, aunque sea una buena práctica.
- El pipeline de CI y la configuración de despliegue (servidor, Nginx, HTTPS, encabezados de seguridad) los escribe el desarrollador. Tú solo revisas y explicas cuando te lo pida.
- Correcciones de seguridad (bloqueo malicioso y usuario de base de datos con permisos mínimos): primero propones la solución en plan mode y esperas mi aprobación.
- Al terminar cada tarea, actualiza `docs/ESTADO.md`.

## Estado actual
- Hecho (semana 1): entorno, esquema V1 (negocio, usuario, cliente, servicio, horario_atencion, reserva), entidades y repositorios de `Cliente` y `Servicio`.
- Hecho (semana 2): `ClienteService` y `ServicioService` con sus records de entrada, excepciones en `comun/`, nombre de servicio único sin distinguir mayúsculas (V2), RUT opcional y único por negocio (V3) y la prueba `AislamientoNegociosTest`.
- Hecho (semana 3): inicio de sesión con bloqueo (3 intentos, 30 minutos), JWT de 1 hora, `ManejadorErrores` y API REST de clientes y servicios con permisos por rol (`AuthApiTest`, `AislamientoApiTest`).
- Hecho: gestión de empleados con contraseña inicial de cambio obligatorio, un solo ADMIN por negocio (V4), cierre inmediato de sesiones y restablecimiento de contraseñas (`EmpleadosApiTest`, `RestablecerContrasenaTest`).
- Hecho: horario de atención con varios tramos por día, sin cruces (V5), que se guarda por semana completa (`HorarioApiTest`).
- Hecho: reservas con bitácora de auditoría inmutable (V6), excepciones del ADMIN y tolerancia de 15 minutos (`ReservasApiTest`). Con esto el backend cubre las funciones de la v1.
- Hecho: alta de empresas por comando e ingreso con empresa y usuario (V8, `AdministracionNegociosTest`, `MigracionV8Test`).
- Hecho: frontend en `frontend/`, cómodo tanto en celular como en computador: ingreso por empresa y usuario (`acceso.test.tsx`), cambio de contraseña, agenda por día y semana con filtro por profesional (crear, modificar y cerrar reservas; `agenda.test.tsx`), servicios (`servicios.test.tsx`) y clientes con eliminado lógico (V7, `clientes.test.tsx`), horario de atención (`horario.test.tsx`), empleados (`empleados.test.tsx`) y bitácora en el detalle de la reserva (`bitacora.test.tsx`). Con esto el frontend cubre las funciones de la v1.
- Siguiente: cerrar la v1 según `docs/ESTADO.md`.

Reglas de la API:
- `negocioId` sale siempre de `UsuarioActual` (el JWT), nunca de la URL ni del cuerpo de la solicitud.
- Todo endpoint exige sesión salvo los permitidos en `SeguridadConfig`, y declara sus roles con `@PreAuthorize`.
- `ManejadorErrores` traduce las excepciones: 400 datos inválidos, 401 credenciales, 404 no encontrado o ajeno, 409 duplicado, hora ocupada o edición simultánea (también si lo detecta la base), 422 regla de negocio, con un `codigo` para la pantalla.
- Un cliente eliminado se trata como inexistente, salvo para el historial y para que el ADMIN lo restaure. No se elimina con reservas agendadas, y `ReservaService` usa `exigirParaReservar`, que bloquea la fila.
- No hay registro público: `AdministracionNegocios` crea, lista, suspende y reactiva empresas y, como `RestablecerAdminService`, se usa solo desde los comandos del servidor, nunca desde un controlador.
- Se ingresa con código de empresa, nombre de usuario (único por negocio) y contraseña. El correo es opcional y no identifica a nadie. Ninguna respuesta revela si otra empresa o usuario existe.
- El RUT es un dato personal: no va en la URL, porque las URL quedan en registros e historiales.
- `VerificadorSesion` comprueba en cada solicitud que el usuario y el negocio sigan activos y que la versión del token sea la vigente. Todo cambio que deba cerrar sesiones aumenta `versionSesion`.
- Con el cambio de contraseña pendiente, el usuario no recibe rol y solo puede cambiarla.
- `RestablecerAdminService` alcanza a cualquier negocio: se usa solo desde el comando del servidor (`docs/OPERACION.md`), nunca desde un controlador. No hay recuperación de contraseñas por correo.
