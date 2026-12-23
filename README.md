# Agenda Pyme

Sistema web de reservas y clientes para negocios de servicios, construido con **seguridad desde el diseño**.

> **Estado:** en desarrollo (versión 1).

## Qué hace

- Agenda de reservas diaria y semanal por profesional, sin choques de horario.
- Registro de clientes, servicios (con duración y precio) y horario de atención.
- Varios negocios en la misma aplicación: cada negocio ve solo sus datos.
- Roles de usuario: administrador y empleado.

El alcance completo de la versión 1 está en [docs/DEFINICION.md](docs/DEFINICION.md).

## Seguridad

- Aislamiento de datos entre negocios, verificado con pruebas automatizadas.
- Autenticación con JWT, contraseñas con BCrypt y bloqueo ante intentos fallidos.
- Autorización por rol en cada endpoint y validación de todas las entradas.
- Credenciales fuera del código (archivo `.env`, nunca versionado).
- Base de datos expuesta solo en `127.0.0.1` durante el desarrollo.

## Stack

| Capa | Tecnología |
| --- | --- |
| Backend | Java 25, Spring Boot, Spring Security, Spring Data JPA |
| Base de datos | PostgreSQL 18, migraciones con Flyway |
| Pruebas | JUnit 5, Testcontainers |
| Frontend | React + TypeScript (en construcción) |
| Infraestructura | Docker, Docker Compose, GitHub Actions |

## Ejecutar en local

Requisitos: Java 25, Docker y Git. La instalación completa del entorno, paso a paso, está en [docs/INSTALACION.md](docs/INSTALACION.md).

```bash
git clone git@github.com:Nikaido-Sudo/agenda-pyme.git
cd agenda-pyme

cp .env.example .env
sed -i "s/^DB_PASSWORD=.*/DB_PASSWORD=$(openssl rand -base64 24 | tr -d '/+=')/" .env
chmod 600 .env

docker compose up -d
cd backend
./mvnw spring-boot:run -Dspring-boot.run.jvmArguments="-Xmx512m"
```

La aplicación queda en http://localhost:8080. Para comprobar que está arriba: `curl http://localhost:8080/actuator/health`.

## Estructura del repositorio

```
agenda-pyme/
├── backend/             API en Spring Boot
├── docs/
│   ├── DEFINICION.md    Alcance de la versión 1
│   └── INSTALACION.md   Manual de instalación del entorno
├── docker-compose.yml   PostgreSQL para desarrollo
└── .env.example         Variables de entorno necesarias
```

## Autor

Desarrollado por **Nikaido-Sudo**.
