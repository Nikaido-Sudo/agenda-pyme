-- Un día puede tener varios tramos, pero no cruzados. Que uno empiece justo
-- cuando termina el anterior sí es válido. Las horas se comparan en segundos.
ALTER TABLE horario_atencion ADD CONSTRAINT ex_horario_sin_traslape EXCLUDE USING gist (
    negocio_id WITH =,
    dia_semana WITH =,
    int4range(
        extract(epoch FROM hora_apertura)::integer,
        extract(epoch FROM hora_cierre)::integer
    ) WITH &&
);
