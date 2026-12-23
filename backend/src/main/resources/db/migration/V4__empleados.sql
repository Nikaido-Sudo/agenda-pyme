ALTER TABLE usuario
    -- El ADMIN asigna la contraseña inicial y el empleado debe reemplazarla.
    ADD COLUMN debe_cambiar_contrasena BOOLEAN NOT NULL DEFAULT FALSE,
    -- Va dentro del JWT: al aumentarla, los tokens anteriores dejan de servir.
    ADD COLUMN version_sesion INTEGER NOT NULL DEFAULT 0;

-- Un solo ADMIN por negocio.
CREATE UNIQUE INDEX ux_usuario_admin_por_negocio ON usuario (negocio_id) WHERE rol = 'ADMIN';
