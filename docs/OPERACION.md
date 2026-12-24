# Agenda Pyme — Operación

Estos comandos los usa únicamente el responsable técnico, desde `backend/` en el servidor. No existe un endpoint ni una pantalla para ellos. No abren ningún puerto, así que la aplicación puede seguir en marcha.

| Comando | Para qué |
|---|---|
| `crear-negocio` | Crear una empresa y su ADMIN |
| `listar-negocios` | Ver código, estado y usuario ADMIN de cada empresa |
| `suspender-negocio` | Cortar el acceso de una empresa |
| `reactivar-negocio` | Devolverle el acceso |
| `restablecer-admin` | Dar otra contraseña a un ADMIN que la olvidó |

Se ejecutan así, cambiando el nombre del final:

```bash
./mvnw -q spring-boot:run -Dspring-boot.run.arguments=crear-negocio
```

## Crear una empresa

1. **Ejecuta `crear-negocio`** y responde: nombre, código, nombre y usuario del administrador, y su correo si lo tiene.
2. **Elige bien el código,** por ejemplo `estudio-ana`: va en el enlace de la empresa y no se puede cambiar.
3. **Escribe `SI`** para crearla. Cualquier otra respuesta cancela.
4. **Entrega al administrador** su enlace (`https://<tu-sitio>/ingresar/<código>`), su usuario y la contraseña temporal, que se muestra una sola vez. Dásela en persona o por teléfono, no por chat ni correo.

Deberá cambiar la contraseña al entrar. Después crea a sus empleados desde la aplicación.

## Suspender o reactivar una empresa

Ejecuta `suspender-negocio`, escribe el código, revisa el nombre y confirma con `SI`. Nadie de esa empresa puede entrar y las sesiones abiertas dejan de servir de inmediato. No se borra ningún dato. `reactivar-negocio` lo revierte.

## Restablecer la contraseña de un ADMIN

Lo hace únicamente el responsable técnico, desde el servidor. No existe un endpoint ni un enlace por correo para esto.

1. **Confirma la identidad.** Llama al dueño a un teléfono que ya tenías registrado, nunca al que venga en el mensaje donde lo piden, o hazlo en persona. Si hay dudas, no continúes.
2. **Ejecuta el comando** desde `backend/`. No abre ningún puerto, así que la aplicación puede seguir en marcha:

   ```bash
   ./mvnw -q spring-boot:run -Dspring-boot.run.arguments=restablecer-admin
   ```
3. **Escribe el código de la empresa,** revisa el nombre y el ADMIN que aparecen y escribe `SI` para continuar. Cualquier otra respuesta cancela.
4. **Entrega la contraseña temporal** en persona o por teléfono. Se muestra una sola vez; no la dejes escrita en un chat ni en un correo.

El ADMIN debe cambiarla al entrar. Sus sesiones abiertas se cierran, se levanta el bloqueo por intentos fallidos y queda un registro en el log, sin la contraseña.

## Restablecer la contraseña de un empleado

La restablece el ADMIN de su negocio desde la aplicación. El responsable técnico no interviene.
