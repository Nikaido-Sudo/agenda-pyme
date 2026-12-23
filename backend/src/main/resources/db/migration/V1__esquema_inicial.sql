-- Agenda Pyme: esquema inicial (v1)

CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE negocio (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nombre        VARCHAR(120) NOT NULL,
    zona_horaria  VARCHAR(60)  NOT NULL DEFAULT 'America/Santiago',
    activo        BOOLEAN      NOT NULL DEFAULT TRUE,
    creado_en     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE usuario (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    negocio_id         UUID         NOT NULL REFERENCES negocio (id),
    nombre             VARCHAR(120) NOT NULL,
    email              VARCHAR(254) NOT NULL,
    password_hash      VARCHAR(255) NOT NULL,
    rol                VARCHAR(20)  NOT NULL CHECK (rol IN ('ADMIN', 'EMPLEADO')),
    activo             BOOLEAN      NOT NULL DEFAULT TRUE,
    intentos_fallidos  INTEGER      NOT NULL DEFAULT 0,
    bloqueado_hasta    TIMESTAMPTZ,
    creado_en          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (negocio_id, id)
);
CREATE UNIQUE INDEX ux_usuario_email ON usuario (lower(email));

CREATE TABLE cliente (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    negocio_id      UUID         NOT NULL REFERENCES negocio (id),
    nombre          VARCHAR(120) NOT NULL,
    telefono        VARCHAR(20),
    email           VARCHAR(254),
    notas           VARCHAR(500),
    creado_en       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    actualizado_en  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (negocio_id, id)
);
CREATE INDEX ix_cliente_negocio_nombre ON cliente (negocio_id, lower(nombre));
CREATE INDEX ix_cliente_negocio_telefono ON cliente (negocio_id, telefono);

CREATE TABLE servicio (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    negocio_id        UUID         NOT NULL REFERENCES negocio (id),
    nombre            VARCHAR(120) NOT NULL,
    duracion_minutos  INTEGER      NOT NULL CHECK (duracion_minutos BETWEEN 5 AND 480),
    precio_clp        INTEGER      NOT NULL CHECK (precio_clp >= 0),
    activo            BOOLEAN      NOT NULL DEFAULT TRUE,
    creado_en         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (negocio_id, id),
    UNIQUE (negocio_id, nombre)
);

CREATE TABLE horario_atencion (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    negocio_id     UUID     NOT NULL REFERENCES negocio (id),
    dia_semana     SMALLINT NOT NULL CHECK (dia_semana BETWEEN 1 AND 7),
    hora_apertura  TIME     NOT NULL,
    hora_cierre    TIME     NOT NULL,
    CHECK (hora_apertura < hora_cierre)
);
CREATE INDEX ix_horario_negocio_dia ON horario_atencion (negocio_id, dia_semana);

CREATE TABLE reserva (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    negocio_id      UUID         NOT NULL REFERENCES negocio (id),
    cliente_id      UUID         NOT NULL,
    servicio_id     UUID         NOT NULL,
    profesional_id  UUID         NOT NULL,
    inicio          TIMESTAMPTZ  NOT NULL,
    fin             TIMESTAMPTZ  NOT NULL,
    precio_clp      INTEGER      NOT NULL CHECK (precio_clp >= 0),
    estado          VARCHAR(20)  NOT NULL DEFAULT 'AGENDADA'
                    CHECK (estado IN ('AGENDADA', 'COMPLETADA', 'CANCELADA', 'NO_ASISTIO')),
    notas           VARCHAR(500),
    creado_por      UUID         NOT NULL,
    version         BIGINT       NOT NULL DEFAULT 0,
    creado_en       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    actualizado_en  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CHECK (fin > inicio),
    FOREIGN KEY (negocio_id, cliente_id)     REFERENCES cliente  (negocio_id, id),
    FOREIGN KEY (negocio_id, servicio_id)    REFERENCES servicio (negocio_id, id),
    FOREIGN KEY (negocio_id, profesional_id) REFERENCES usuario  (negocio_id, id),
    FOREIGN KEY (negocio_id, creado_por)     REFERENCES usuario  (negocio_id, id),
    CONSTRAINT ex_reserva_sin_traslape EXCLUDE USING gist (
        profesional_id WITH =,
        tstzrange(inicio, fin) WITH &&
    ) WHERE (estado <> 'CANCELADA')
);
CREATE INDEX ix_reserva_negocio_inicio ON reserva (negocio_id, inicio);
CREATE INDEX ix_reserva_negocio_cliente ON reserva (negocio_id, cliente_id);
