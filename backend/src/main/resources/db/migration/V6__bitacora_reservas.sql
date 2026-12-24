-- Necesaria para la FK compuesta de la bitácora.
ALTER TABLE reserva ADD CONSTRAINT ux_reserva_negocio_id UNIQUE (negocio_id, id);

-- Quién hizo cada acción sobre una reserva y cómo quedó. Solo identificadores, sin datos personales.
CREATE TABLE reserva_bitacora (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    negocio_id        UUID         NOT NULL REFERENCES negocio (id),
    reserva_id        UUID         NOT NULL,
    usuario_id        UUID         NOT NULL,
    accion            VARCHAR(20)  NOT NULL
                      CHECK (accion IN ('CREAR', 'MODIFICAR', 'CANCELAR', 'COMPLETAR', 'NO_ASISTIO')),
    motivo            VARCHAR(500),
    fuera_de_horario  BOOLEAN      NOT NULL,
    cliente_id        UUID         NOT NULL,
    servicio_id       UUID         NOT NULL,
    profesional_id    UUID         NOT NULL,
    inicio            TIMESTAMPTZ  NOT NULL,
    fin               TIMESTAMPTZ  NOT NULL,
    precio_clp        INTEGER      NOT NULL,
    estado            VARCHAR(20)  NOT NULL,
    creado_en         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    FOREIGN KEY (negocio_id, reserva_id)     REFERENCES reserva  (negocio_id, id),
    FOREIGN KEY (negocio_id, usuario_id)     REFERENCES usuario  (negocio_id, id),
    FOREIGN KEY (negocio_id, cliente_id)     REFERENCES cliente  (negocio_id, id),
    FOREIGN KEY (negocio_id, servicio_id)    REFERENCES servicio (negocio_id, id),
    FOREIGN KEY (negocio_id, profesional_id) REFERENCES usuario  (negocio_id, id)
);
CREATE INDEX ix_bitacora_negocio_reserva ON reserva_bitacora (negocio_id, reserva_id, creado_en);

-- La bitácora solo crece: no se puede corregir ni borrar.
CREATE FUNCTION impedir_cambios_bitacora() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'La bitácora no se puede modificar ni borrar';
END
$$;

CREATE TRIGGER tg_bitacora_inmutable BEFORE UPDATE OR DELETE ON reserva_bitacora
    FOR EACH ROW EXECUTE FUNCTION impedir_cambios_bitacora();
CREATE TRIGGER tg_bitacora_sin_truncate BEFORE TRUNCATE ON reserva_bitacora
    FOR EACH STATEMENT EXECUTE FUNCTION impedir_cambios_bitacora();
