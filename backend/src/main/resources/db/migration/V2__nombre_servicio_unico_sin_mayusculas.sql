-- El nombre de un servicio es único por negocio sin distinguir mayúsculas,
-- aunque dos solicitudes simultáneas pasen la comprobación de la aplicación.
CREATE UNIQUE INDEX ux_servicio_negocio_nombre ON servicio (negocio_id, lower(nombre));
