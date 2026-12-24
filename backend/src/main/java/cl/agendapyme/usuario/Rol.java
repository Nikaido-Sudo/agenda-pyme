package cl.agendapyme.usuario;

/** Permisos de un usuario dentro de su negocio. Los endpoints los exigen con {@code @PreAuthorize}. */
public enum Rol {
    /** Administra el negocio: empleados, servicios, horario, excepciones de la agenda y bitácora. Hay uno solo por negocio. */
    ADMIN,
    /** Trabaja con la agenda y los clientes. */
    EMPLEADO
}
