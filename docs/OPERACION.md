# Agenda Pyme — Operación

## Restablecer la contraseña de un ADMIN

Lo hace únicamente el responsable técnico, desde el servidor. No existe un endpoint ni un enlace por correo para esto.

1. **Confirma la identidad.** Llama al dueño a un teléfono que ya tenías registrado, nunca al que venga en el mensaje donde lo piden, o hazlo en persona. Si hay dudas, no continúes.
2. **Ejecuta el comando** desde `backend/`. No abre ningún puerto, así que la aplicación puede seguir en marcha:

   ```bash
   ./mvnw -q spring-boot:run -Dspring-boot.run.arguments=restablecer-admin
   ```
3. **Revisa el negocio y el nombre** que aparecen y escribe `SI` para continuar. Cualquier otra respuesta cancela.
4. **Entrega la contraseña temporal** en persona o por teléfono. Se muestra una sola vez; no la dejes escrita en un chat ni en un correo.

El ADMIN debe cambiarla al entrar. Sus sesiones abiertas se cierran, se levanta el bloqueo por intentos fallidos y queda un registro en el log, sin la contraseña.

## Restablecer la contraseña de un empleado

La restablece el ADMIN de su negocio desde la aplicación. El responsable técnico no interviene.
