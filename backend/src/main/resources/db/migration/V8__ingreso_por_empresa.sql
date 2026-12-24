-- Se ingresa con el código de la empresa y un nombre de usuario. El correo queda como dato de contacto.
ALTER TABLE negocio ADD COLUMN codigo VARCHAR(40);
ALTER TABLE usuario ADD COLUMN nombre_usuario VARCHAR(40);

-- Empresas existentes: el código sale del nombre ("Peluquería Ana" queda "peluqueria-ana").
UPDATE negocio SET codigo = coalesce(nullif(trim(BOTH '-' FROM left(regexp_replace(
    translate(lower(nombre), 'áéíóúüñ', 'aeiouun'), '[^a-z0-9]+', '-', 'g'), 30)), ''), 'empresa');
UPDATE negocio n SET codigo = n.codigo || '-' || left(md5(n.id::text), 8)
FROM (SELECT id, row_number() OVER (PARTITION BY codigo ORDER BY creado_en, id) AS orden FROM negocio) r
WHERE r.id = n.id AND r.orden > 1;

-- Usuarios existentes: lo que va antes de la @ del correo.
UPDATE usuario SET nombre_usuario = coalesce(nullif(trim(BOTH '.' FROM left(regexp_replace(
    translate(lower(split_part(email, '@', 1)), 'áéíóúüñ', 'aeiouun'), '[^a-z0-9]+', '.', 'g'), 30)), ''), 'usuario');
UPDATE usuario u SET nombre_usuario = u.nombre_usuario || '.' || left(md5(u.id::text), 8)
FROM (SELECT id, row_number() OVER (PARTITION BY negocio_id, nombre_usuario ORDER BY creado_en, id) AS orden FROM usuario) r
WHERE r.id = u.id AND r.orden > 1;

ALTER TABLE negocio
    ALTER COLUMN codigo SET NOT NULL,
    ADD CONSTRAINT ux_negocio_codigo UNIQUE (codigo),
    ADD CONSTRAINT ck_negocio_codigo CHECK (codigo ~ '^[a-z0-9]+(-[a-z0-9]+)*$');

-- Único dentro de la empresa: dos empresas pueden tener su propio "luis".
ALTER TABLE usuario
    ALTER COLUMN nombre_usuario SET NOT NULL,
    ALTER COLUMN email DROP NOT NULL,
    ADD CONSTRAINT ux_usuario_nombre_usuario UNIQUE (negocio_id, nombre_usuario),
    ADD CONSTRAINT ck_usuario_nombre_usuario CHECK (nombre_usuario ~ '^[a-z0-9]+([._-][a-z0-9]+)*$');

-- Ya no identifica a nadie, y exigirlo único revelaría que existe en otra empresa.
DROP INDEX ux_usuario_email;
