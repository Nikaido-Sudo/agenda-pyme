# Agenda Pyme — Cómo levantar el sistema

Guía para encender y apagar Agenda Pyme en tu equipo. Supone que el entorno ya está instalado; si no, empieza por [INSTALACION.md](INSTALACION.md).

El sistema tiene tres partes y **se encienden en este orden**, porque cada una necesita a la anterior:

| Orden | Parte | Qué hace | Dirección |
| --- | --- | --- | --- |
| 1 | Base de datos (PostgreSQL) | Guarda los datos | `127.0.0.1:5432` |
| 2 | Backend (Spring Boot) | Aplica las reglas y entrega la API | `127.0.0.1:8080` |
| 3 | Frontend (React) | Muestra las pantallas | http://127.0.0.1:5173 |

Necesitas **dos terminales**: el backend y el frontend dejan ocupada la suya mientras están encendidos. Pueden ser dos pestañas de la terminal de IntelliJ (**Alt + F12**).

## Paso 1. Base de datos

En la **terminal 1**:

```bash
cd ~/proyectos/agenda-pyme
docker compose start
docker compose ps
```

**Comprueba:** `agenda-pyme-db` debe decir **healthy**. Si dice *starting*, espera unos segundos y repite `docker compose ps`.

> Si responde que no existe el contenedor, créalo con `docker compose up -d`. Solo hace falta la primera vez.

## Paso 2. Backend

En la misma **terminal 1**:

```bash
cd ~/proyectos/agenda-pyme/backend
./mvnw spring-boot:run -Dspring-boot.run.jvmArguments="-Xmx512m"
```

**Comprueba:** está listo cuando aparece `Started AgendaPymeApplication`. La terminal se queda quieta ahí: es normal, no la cierres.

- `-Xmx512m` limita la memoria que usa Java, porque el equipo tiene 8 GB.
- Al arrancar, Flyway aplica solo las migraciones que falten en la base de datos.

## Paso 3. Frontend

En la **terminal 2**:

```bash
cd ~/proyectos/agenda-pyme/frontend
npm run dev
```

**Comprueba:** debe mostrar `http://127.0.0.1:5173/`. Tampoco cierres esta terminal.

> La primera vez, y cuando cambie `package-lock.json`, ejecuta antes `npm ci` para instalar las dependencias.

## Paso 4. Ingresar

Abre el enlace de tu empresa en el navegador, cambiando el código por el tuyo:

```text
http://127.0.0.1:5173/ingresar/<código>
```

Ingresa con tu usuario y contraseña. Tras 3 intentos fallidos, la cuenta se bloquea 30 minutos.

**¿No tienes una empresa o no recuerdas el código?** En otra terminal, con la base de datos encendida:

```bash
cd ~/proyectos/agenda-pyme/backend
./mvnw -q spring-boot:run -Dspring-boot.run.arguments=listar-negocios
```

Para crear una, cambia `listar-negocios` por `crear-negocio`. El detalle está en [OPERACION.md](OPERACION.md).

## Comprobar que todo está encendido

```bash
docker compose ps                                # healthy
curl http://127.0.0.1:8080/actuator/health       # debe incluir "status":"UP"
```

El primer comando se ejecuta desde la raíz del proyecto. Si abres http://127.0.0.1:8080 en el navegador verás un error **401**: es normal, ahí está la API y no las pantallas.

## Cuando cambias código

- **Frontend:** al guardar, la página se actualiza sola.
- **Backend:** detenlo con **Ctrl + C** y repite el paso 2.

## Apagar

Se apaga en el orden inverso:

1. **Frontend:** **Ctrl + C** en la terminal 2.
2. **Backend:** **Ctrl + C** en la terminal 1.
3. **Base de datos:**

   ```bash
   cd ~/proyectos/agenda-pyme
   docker compose stop
   ```

`stop` conserva los datos. **Nunca uses `docker compose down -v`:** la opción `-v` borra la base de datos.

## Si algo falla

| Qué ves | Causa | Solución |
| --- | --- | --- |
| La pantalla dice *El servidor no está disponible* | El backend está apagado o todavía está arrancando | Repite el paso 2 |
| El backend no se conecta a la base de datos (`Connection refused`) | PostgreSQL está apagado | Repite el paso 1 y después el 2 |
| `Could not resolve placeholder` | Falta el archivo `.env` o ejecutaste el comando fuera de `backend/` | Entra a `backend/` y revisa que `.env` exista en la raíz (sección 9.2 de [INSTALACION.md](INSTALACION.md)) |
| `Port 8080 was already in use` | El backend ya corre en otra terminal o en IntelliJ | Usa ese o detenlo antes |
| `Found another Vite dev process` o `Port 5173 is already in use` | El frontend ya corre en otra terminal | Usa ese o detenlo antes |
| `vite: not found` | No están instaladas las dependencias del frontend | Ejecuta `npm ci` en `frontend/` |
| `node: command not found` | La terminal no cargó nvm | Cierra la terminal y abre otra |
| El equipo se pone muy lento | Falta memoria | Cierra los programas que no uses |

Hay más casos en la sección 13 de [INSTALACION.md](INSTALACION.md).
