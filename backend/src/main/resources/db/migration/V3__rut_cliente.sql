-- RUT opcional del cliente, guardado sin puntos y con guion: 12345678-5
ALTER TABLE cliente ADD COLUMN rut VARCHAR(10);

ALTER TABLE cliente ADD CONSTRAINT ck_cliente_rut_formato
    CHECK (rut ~ '^[1-9][0-9]{0,7}-[0-9K]$');

-- Único por negocio: la misma persona puede ser cliente de varios negocios.
ALTER TABLE cliente ADD CONSTRAINT ux_cliente_negocio_rut UNIQUE (negocio_id, rut);
