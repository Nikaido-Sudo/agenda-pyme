-- Eliminado lógico: la fila se conserva para no perder el historial de reservas, y el ADMIN puede restaurarla.
ALTER TABLE cliente ADD COLUMN eliminado_en  TIMESTAMPTZ;
ALTER TABLE cliente ADD COLUMN eliminado_por UUID;

-- Siempre se sabe quién lo eliminó, y es alguien del mismo negocio.
ALTER TABLE cliente ADD CONSTRAINT ck_cliente_eliminado_completo
    CHECK ((eliminado_en IS NULL) = (eliminado_por IS NULL));
ALTER TABLE cliente ADD CONSTRAINT fk_cliente_eliminado_por
    FOREIGN KEY (negocio_id, eliminado_por) REFERENCES usuario (negocio_id, id);
