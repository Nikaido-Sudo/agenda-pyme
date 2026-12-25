# Manual de instalación del entorno de desarrollo — Agenda Pyme

**Versión:** 1.1 · **Fecha:** diciembre de 2026 · **Tiempo estimado:** 2 a 3 horas

Este manual deja un notebook listo para desarrollar en el proyecto **Agenda Pyme**, desde la instalación de Ubuntu hasta ver la aplicación corriendo conectada a su base de datos. Está pensado para que un desarrollador nuevo lo siga de principio a fin sin ayuda.

Cada sección termina con una **verificación**. No avances a la siguiente sección si la verificación falla: revisa primero la sección [Solución de problemas](#13-solución-de-problemas).

**Convenciones**

- Los bloques de código se copian y pegan en la terminal (abre una con **Ctrl + Alt + T**).
- Reemplaza todo lo que esté `<ENTRE_SIGNOS>` con tus datos.
- Cuando escribes una contraseña en la terminal no se ve nada en pantalla. Es normal.

---

## Índice

1. [Stack y versiones](#1-stack-y-versiones)
2. [Requisitos del equipo](#2-requisitos-del-equipo)
3. [Instalar Ubuntu 26.04 LTS](#3-instalar-ubuntu-2604-lts)
4. [Ajustes del sistema después de instalar](#4-ajustes-del-sistema-después-de-instalar)
5. [Java 25 y Maven con SDKMAN](#5-java-25-y-maven-con-sdkman)
6. [Git, llave SSH y GitHub](#6-git-llave-ssh-y-github)
7. [Docker Engine](#7-docker-engine)
8. [IntelliJ IDEA](#8-intellij-idea)
9. [Descargar y levantar el proyecto](#9-descargar-y-levantar-el-proyecto)
10. [Rutina diaria](#10-rutina-diaria)
11. [Mantenimiento mensual](#11-mantenimiento-mensual)
12. [Reglas de seguridad del equipo](#12-reglas-de-seguridad-del-equipo)
13. [Solución de problemas](#13-solución-de-problemas)
14. [Lista de verificación final](#14-lista-de-verificación-final)

---

## 1. Stack y versiones

Todos los desarrolladores usan las mismas versiones. No cambies una versión sin acordarlo con el equipo.

| Componente | Versión | Cómo se instala |
| --- | --- | --- |
| Sistema operativo | Ubuntu 26.04 LTS | USB booteable |
| Java (JDK) | Temurin 25, última actualización disponible (25.0.x) | SDKMAN |
| Maven | 3.10.x | SDKMAN |
| Spring Boot | La indicada en `backend/pom.xml` | Maven (automático) |
| Node.js | 26 LTS, última actualización disponible (26.x) | nvm |
| React, Vite y TypeScript | Las indicadas en `frontend/package.json` | npm (automático) |
| Base de datos | PostgreSQL 18 (imagen `postgres:18-alpine`) | Docker Compose |
| Contenedores | Docker Engine + plugin Compose | Repositorio oficial de Docker |
| IDE | IntelliJ IDEA (versión gratuita) | JetBrains Toolbox |
| Control de versiones | Git + GitHub con llave SSH | apt |

---

## 2. Requisitos del equipo

| Recurso | Mínimo | Recomendado |
| --- | --- | --- |
| RAM | 8 GB | 16 GB o más |
| Disco | SSD de 256 GB | SSD de 512 GB |
| Procesador | x86_64 (Intel o AMD) de 4 núcleos | 6 núcleos o más |
| Virtualización | Activada en la BIOS (VT-x o AMD-V/SVM) | — |

**Equipos con 8 GB de RAM y gráfica integrada:** la gráfica integrada reserva parte de la RAM como memoria de video. En el equipo de referencia (Lenovo IdeaPad Slim 3 15ABR8) Linux veía solo 5,1 GiB de 8 GB. Bajar esa reserva en la BIOS subió la RAM disponible a 6,6 GiB.

Para hacerlo:

1. Reinicia y presiona **F2** repetidamente al encender (en Lenovo también sirve el botón Novo).
2. Busca una opción llamada **UMA Frame Buffer Size**, **iGPU Memory** o similar, normalmente en *Configuration* o *Advanced*.
3. Déjala en el valor más bajo disponible (512 MB o 1 GB).
4. En la misma BIOS, confirma que la virtualización (**SVM Mode** en AMD, **Intel Virtualization Technology** en Intel) esté en *Enabled*.
5. Guarda y sal (normalmente **F10**).

Si la opción no aparece, el fabricante la ocultó en ese modelo. No intentes forzarla.

---

## 3. Instalar Ubuntu 26.04 LTS

> **Atención:** esta instalación borra todo el disco. Respalda tus archivos antes de empezar.

### 3.1 Preparar el USB

1. Descarga la imagen de **Ubuntu 26.04 LTS Desktop** desde https://ubuntu.com/download.
2. Graba la imagen en un USB de 8 GB o más con **balenaEtcher**, **Rufus** (Windows) o **Ventoy**.

### 3.2 Probar antes de instalar

1. Arranca el equipo desde el USB (menú de arranque: **F12** en Lenovo; varía según la marca).
2. Elige **Probar Ubuntu**.
3. Comprueba que funcionen el Wi-Fi, el touchpad, el sonido y la suspensión.

### 3.3 Instalar con el disco cifrado

1. Elige **Instalar Ubuntu**.
2. En el tipo de instalación, elige **Borrar disco e instalar Ubuntu**.
3. Entra a las opciones avanzadas y activa el **cifrado del disco** (por ejemplo, *Usar LVM y cifrado*).
4. Define la clave de cifrado. Es la clave que vas a escribir cada vez que enciendas el equipo. Guárdala en un gestor de contraseñas: **si la pierdes, pierdes todos los datos del disco**.
5. Crea tu usuario con una contraseña robusta y termina la instalación.

**Verificación**

```bash
lsblk -f | grep -i crypt
```

Debe aparecer una línea con `crypto_LUKS`.

---

## 4. Ajustes del sistema después de instalar

### 4.1 Actualizar e instalar paquetes base

```bash
sudo apt update && sudo apt full-upgrade -y
sudo apt install -y git curl zip unzip build-essential ca-certificates
```

### 4.2 Activar el firewall

```bash
sudo ufw enable
sudo ufw status
```

Debe decir `Status: active`.

### 4.3 Ampliar la swap a 8 GB

Con poca RAM, la swap evita que el equipo se congele cuando la memoria se llena.

```bash
sudo swapoff /swap.img
sudo fallocate -l 8G /swap.img
sudo chmod 600 /swap.img
sudo mkswap /swap.img
sudo swapon /swap.img
```

Confirma que la swap se active al arrancar:

```bash
grep swap.img /etc/fstab
```

Si ese comando no muestra nada, agrégala:

```bash
echo '/swap.img none swap sw 0 0' | sudo tee -a /etc/fstab
```

**Verificación**

```bash
free -h
```

La fila `Swap:` debe mostrar **8,0Gi**. Reinicia el equipo y vuelve a comprobarlo.

---

## 5. Java 25 y Maven con SDKMAN

SDKMAN instala y cambia versiones de Java sin tocar el sistema.

> **Seguridad:** el comando `curl | bash` ejecuta un script descargado de internet. Este es el instalador oficial de SDKMAN. Si quieres revisarlo antes, abre https://get.sdkman.io en el navegador.

```bash
curl -s "https://get.sdkman.io" | bash
source "$HOME/.sdkman/bin/sdkman-init.sh"
```

Lista las versiones de Java 25 de Temurin disponibles:

```bash
sdk list java | grep "25.*tem"
```

**Instala siempre la más reciente de la lista.** No copies una versión de un ejemplo o de un tutorial: una versión antigua puede tener vulnerabilidades conocidas. Copia el identificador exacto (termina en `-tem`) y úsalo así:

```bash
sdk install java <IDENTIFICADOR_MAS_RECIENTE>
sdk install maven
```

Responde **Y** cuando pregunte si quieres dejarla como versión por defecto.

**Verificación**

```bash
java -version
mvn -version
```

`java -version` debe mostrar **Temurin 25.0.x**, con la última actualización disponible. `mvn -version` debe mostrar Maven 3.10.x usando Java 25.

### 5.1 Node.js 26 con nvm

Node.js ejecuta las herramientas del frontend (Vite, TypeScript y las pruebas). nvm es a Node lo que SDKMAN es a Java: lo instala en tu carpeta personal, sin permisos de administrador, y permite cambiar de versión.

> **Seguridad:** igual que con SDKMAN, aquí se ejecuta un script descargado de internet. Es el instalador oficial de nvm. Descárgalo primero, revísalo (sal con la tecla **q**) y después ejecútalo.

```bash
curl -fsSL -o /tmp/instalar-nvm.sh https://raw.githubusercontent.com/nvm-sh/nvm/v0.42.0/install.sh
less /tmp/instalar-nvm.sh
bash /tmp/instalar-nvm.sh
```

La versión vigente de nvm aparece en https://github.com/nvm-sh/nvm/releases. Si hay una más nueva, reemplaza `v0.42.0`. El instalador agrega unas líneas al final de `~/.bashrc`.

**Cierra la terminal y abre otra**, para que reconozca el comando `nvm`. Después instala Node:

```bash
nvm install 26
nvm alias default 26
```

**Verificación**

```bash
node --version
npm --version
```

`node --version` debe mostrar **v26.x** y `npm --version`, una versión 11 o superior.

---

## 6. Git, llave SSH y GitHub

### 6.1 Configurar Git

Usa el mismo correo de tu cuenta de GitHub.

```bash
git config --global user.name "<TU_NOMBRE>"
git config --global user.email "<TU_CORREO_DE_GITHUB>"
git config --global init.defaultBranch main
```

### 6.2 Crear la llave SSH

```bash
ssh-keygen -t ed25519 -C "<TU_CORREO_DE_GITHUB>"
```

- Presiona **Enter** para aceptar la ubicación por defecto.
- **Ponle una passphrase.** Si alguien copia tu llave, no podrá usarla sin ella. Usa una frase de tres o cuatro palabras al azar y guárdala en un gestor de contraseñas.

Muestra la llave **pública**:

```bash
cat ~/.ssh/id_ed25519.pub
```

> **Nunca compartas** el archivo `~/.ssh/id_ed25519` (sin `.pub`). Es tu llave privada.

### 6.3 Registrar la llave en GitHub

1. En GitHub: tu foto → **Settings → SSH and GPG keys → New SSH key**.
2. Pega la línea completa que empieza con `ssh-ed25519`.
3. Ponle un nombre que identifique el equipo (por ejemplo, *Notebook Ubuntu*) y guárdala.

**Verificación**

```bash
ssh -T git@github.com
```

Escribe `yes` la primera vez. Debe responder: *Hi `<tu-usuario>`! You've successfully authenticated...*

---

## 7. Docker Engine

Se instala desde el repositorio oficial de Docker. No uses la versión *snap* ni Docker Desktop.

### 7.1 Agregar el repositorio

```bash
sudo apt update
sudo apt install -y ca-certificates curl
sudo install -m 0755 -d /etc/apt/keyrings
sudo curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
sudo chmod a+r /etc/apt/keyrings/docker.asc

sudo tee /etc/apt/sources.list.d/docker.sources <<EOF
Types: deb
URIs: https://download.docker.com/linux/ubuntu
Suites: $(. /etc/os-release && echo "${UBUNTU_CODENAME:-$VERSION_CODENAME}")
Components: stable
Architectures: $(dpkg --print-architecture)
Signed-By: /etc/apt/keyrings/docker.asc
EOF

sudo apt update
```

### 7.2 Instalar

```bash
sudo apt install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
```

### 7.3 Usar Docker sin `sudo`

```bash
sudo usermod -aG docker $USER
newgrp docker
```

Si `newgrp` no hace efecto, cierra sesión y vuelve a entrar.

> **Seguridad:** pertenecer al grupo `docker` equivale a tener permisos de root. En tu notebook personal es aceptable. En un servidor, solo se agregan usuarios de total confianza.

**Verificación**

```bash
docker run hello-world
```

Debe mostrar **Hello from Docker!**

### 7.4 Advertencia importante: Docker se salta el firewall

Cuando un contenedor publica un puerto con `-p 5432:5432`, Docker crea sus propias reglas de red y **ese puerto queda abierto a toda la red, aunque `ufw` lo bloquee**. En un Wi-Fi público, tu base de datos quedaría expuesta.

**Regla del equipo:** en desarrollo, todo puerto se publica atado a `127.0.0.1`, por ejemplo `"127.0.0.1:5432:5432"`. Así solo se puede acceder desde el propio equipo. El `docker-compose.yml` del proyecto ya viene configurado así.

---

## 8. IntelliJ IDEA

### 8.1 Instalar JetBrains Toolbox

Toolbox instala IntelliJ y lo mantiene actualizado.

1. Descarga Toolbox para Linux (archivo `.tar.gz`) desde https://www.jetbrains.com/toolbox-app/.
2. Extráelo y ubica el ejecutable:

```bash
tar -xzf ~/Downloads/jetbrains-toolbox-*.tar.gz -C ~/
find ~/jetbrains-toolbox-* -name jetbrains-toolbox -type f
```

3. Ejecuta la ruta que mostró el comando anterior, agregando `&` al final. Por ejemplo:

```bash
~/jetbrains-toolbox-<VERSION>/bin/jetbrains-toolbox &
```

4. Cuando Toolbox abra, borra los archivos de instalación (Toolbox ya quedó instalado en tu carpeta personal):

```bash
rm -rf ~/jetbrains-toolbox-<VERSION> ~/Downloads/jetbrains-toolbox-*.tar.gz
```

Si aparece un error que menciona **FUSE**, instala `sudo apt install libfuse2t64` y vuelve a intentarlo.

### 8.2 Instalar IntelliJ IDEA

En Toolbox, instala **IntelliJ IDEA**. Desde la versión 2025.3 existe un solo producto: las funciones básicas son gratuitas y sirven para el proyecto. Al abrirlo por primera vez ofrece una prueba de 30 días de las funciones Ultimate; puedes aceptarla o saltarla.

> **Licencias:** la versión gratuita de IntelliJ se puede usar para trabajo comercial. La **licencia de estudiante** de JetBrains **no** se puede usar en proyectos de clientes ni en trabajo comercial. Si la tienes, úsala solo para tus estudios.

### 8.3 Configuración inicial

1. **Memoria del IDE:** *Help → Change Memory Settings →* **2048** → *Save and Restart*.
2. **Asistentes de IA (por ejemplo, Junie):** no los instales ni los actives sin la aprobación del equipo. El código de clientes no se comparte con servicios externos sin autorización.

---

## 9. Descargar y levantar el proyecto

### 9.1 Clonar el repositorio

```bash
mkdir -p ~/proyectos && cd ~/proyectos
git clone git@github.com:Nikaido-Sudo/agenda-pyme.git
cd agenda-pyme
```

### 9.2 Crear el archivo `.env`

El archivo `.env` guarda las credenciales locales de la base de datos y la clave que firma las sesiones (JWT). **Nunca se sube a GitHub.**

```bash
cp .env.example .env
sed -i "s/^DB_PASSWORD=.*/DB_PASSWORD=$(openssl rand -base64 24 | tr -d '/+=')/" .env
sed -i "s|^JWT_SECRET=.*|JWT_SECRET=$(openssl rand -base64 48)|" .env
chmod 600 .env
```

**Verificación**

```bash
git check-ignore .env
```

Debe responder `.env`, lo que confirma que Git lo ignora.

### 9.3 Levantar PostgreSQL

```bash
docker compose up -d
sleep 15
docker compose ps
```

**Verificación**

```bash
docker compose exec db psql -U agenda_app -d agenda_pyme -c "select version();"
ss -tlnp | grep 5432
```

- `docker compose ps` debe mostrar el contenedor `agenda-pyme-db` como **healthy**.
- `psql` debe mostrar **PostgreSQL 18.x**.
- `ss` debe mostrar **127.0.0.1:5432** (nunca `0.0.0.0:5432`).

### 9.4 Ejecutar la aplicación desde la terminal

```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.jvmArguments="-Xmx512m"
```

La primera vez tarda varios minutos, porque Maven descarga las dependencias. La aplicación está lista cuando aparece:

```
Started AgendaPymeApplication in X seconds
```

La terminal **se queda así a propósito**: el servidor queda encendido esperando peticiones. Para detenerlo, presiona **Ctrl + C**.

**Verificación** (en otra terminal, mientras la aplicación corre)

```bash
curl -i http://localhost:8080/actuator/health
curl -i http://localhost:8080/
```

- `/actuator/health` responde **200** con `{"status":"UP"}`. Este endpoint es público a propósito, para que las herramientas de monitoreo puedan revisar la aplicación, y no expone detalles internos.
- `/` responde **401 Unauthorized**: el resto de la aplicación está protegido.

### 9.5 Abrir y ejecutar el proyecto en IntelliJ

1. *Open →* `~/proyectos/agenda-pyme/backend` → *Trust Project*. Espera a que termine la barra de progreso inferior.
2. **Java del proyecto:** *File → Project Structure → Project*:
   - **SDK:** elige el que apunta a `~/.sdkman/candidates/java/current`. Así IntelliJ sigue automáticamente a la versión por defecto de SDKMAN cuando actualizas Java.
   - **Language level:** *SDK default*.
   - *Apply → OK*.
3. **Configuración de ejecución:**
   - Abre `AgendaPymeApplication.java` (presiona **Shift dos veces** y escribe el nombre).
   - Haz clic en el **▶ verde** del margen, junto a `public class AgendaPymeApplication`, y elige **Modify Run Configuration...**
   - *Modify options → Add VM options* → escribe `-Xmx512m` → **OK**.
4. Ejecuta con el **▶ verde** de la barra superior (debe decir *AgendaPymeApplication*, no *Current File*).

**Verificación:** la consola de IntelliJ muestra `Started AgendaPymeApplication`.

### 9.6 Ejecutar el frontend

El frontend necesita el backend en marcha (sección 9.4 o 9.5). En **otra terminal**:

```bash
cd ~/proyectos/agenda-pyme/frontend
npm ci
npm run dev
```

- `npm ci` instala exactamente las versiones de `package-lock.json`. Se ejecuta la primera vez y cuando ese archivo cambia.
- `npm run dev` deja el frontend encendido. Los cambios en el código se ven al instante. Para detenerlo, presiona **Ctrl + C**.

**Verificación:** abre http://127.0.0.1:5173 en el navegador. Debe aparecer la pantalla **Ingresa a tu agenda**.

La primera vez no hay ninguna empresa para ingresar. No existe un registro público: créala con este comando, en otra terminal y con la base de datos encendida:

```bash
cd ~/proyectos/agenda-pyme/backend
./mvnw -q spring-boot:run -Dspring-boot.run.arguments=crear-negocio
```

Responde las preguntas y escribe `SI` para confirmar. Anota la contraseña temporal, porque se muestra una sola vez. Después abre `http://127.0.0.1:5173/ingresar/<CÓDIGO>` con el código que elegiste, ingresa y cambia la contraseña. El detalle está en [OPERACION.md](OPERACION.md).

Para ver cómo queda en un celular, en Firefox presiona **Ctrl + Shift + M**.

Las pruebas del frontend no necesitan el backend:

```bash
npm test
```

---

## 10. Rutina diaria

**Al empezar**

```bash
cd ~/proyectos/agenda-pyme
git pull
docker compose start
docker compose ps
```

Espera a que la base de datos esté **healthy** y ejecuta la aplicación desde IntelliJ. Después, en una terminal, enciende el frontend:

```bash
cd ~/proyectos/agenda-pyme/frontend
npm run dev
```

**Al terminar**

1. Detén el frontend con **Ctrl + C** y la aplicación con el cuadrado rojo en IntelliJ (o **Ctrl + C** en su terminal).
2. Detén la base de datos:

```bash
docker compose stop
```

`stop` conserva los datos. **No uses `docker compose down -v`**: la opción `-v` borra la base de datos.

3. **Apaga el equipo en vez de suspenderlo**, sobre todo si lo vas a sacar de tu casa. El cifrado del disco protege los datos solo cuando el equipo está apagado.

---

## 11. Mantenimiento mensual

Java, Ubuntu y Docker publican parches de seguridad con frecuencia. Una vez al mes:

```bash
sudo apt update && sudo apt upgrade -y
sdk selfupdate
sdk upgrade
docker compose pull
```

- `sdk upgrade` actualiza Java y Maven. Si cambia la versión de Java, IntelliJ la toma automáticamente.
- `docker compose pull` descarga la última actualización de PostgreSQL 18. Aplícala con `docker compose up -d`.
- IntelliJ se actualiza desde Toolbox.

Para Node y las dependencias del frontend:

```bash
nvm install 26
cd ~/proyectos/agenda-pyme/frontend
npm audit
```

- `nvm install 26` instala la última actualización de Node 26.
- `npm audit` avisa si una dependencia tiene una vulnerabilidad conocida. Actualízala en un commit aparte y ejecuta `npm test`.

---

## 12. Reglas de seguridad del equipo

- [ ] El disco del equipo está cifrado y el firewall está activo.
- [ ] Nunca se suben contraseñas, llaves ni el archivo `.env` a GitHub. Antes de cada commit, revisa `git status`.
- [ ] La llave SSH tiene passphrase y la llave privada nunca sale del equipo.
- [ ] Los puertos de Docker se publican siempre atados a `127.0.0.1`.
- [ ] Java, Ubuntu, Docker e IntelliJ se mantienen actualizados (sección 11).
- [ ] No se agregan paquetes de npm sin acordarlo con el equipo. `frontend/.npmrc` exige versiones exactas, impide que los paquetes ejecuten scripts al instalarse y rechaza los publicados hace menos de 7 días: no se desactiva.
- [ ] No se instalan extensiones ni asistentes de IA que lean código de clientes sin aprobación.
- [ ] Las licencias de estudiante no se usan en trabajo comercial.
- [ ] El equipo se apaga (no se suspende) cuando sale de la casa o la oficina.

---

## 13. Solución de problemas

| Síntoma | Causa | Solución |
| --- | --- | --- |
| Linux muestra mucha menos RAM que la instalada | La gráfica integrada reserva memoria de video | Baja la reserva en la BIOS (sección 2) |
| `unknown key type` al crear la llave SSH | Error de tipeo en el tipo de llave | El tipo correcto es `ed25519` |
| `error: unknown command` en SDKMAN | Error de tipeo | Revisa el comando, por ejemplo `uninstall` (no `unistall`) |
| `java -version` muestra una versión de hace meses | Se instaló una versión de un ejemplo | Instala la más reciente de `sdk list java`, déjala por defecto y desinstala la antigua con `sdk uninstall java <VERSION>` |
| `docker: unknown shorthand flag` | Error de tipeo en `docker compose` | Revisa que diga `compose` y no `compos` |
| `permission denied` al usar `docker` | El usuario aún no toma el grupo `docker` | Cierra sesión y vuelve a entrar |
| `ss` muestra `0.0.0.0:5432` | El puerto no está atado a `127.0.0.1` | Corrige `ports:` en `docker-compose.yml` y ejecuta `docker compose up -d` |
| `port is already allocated` en el puerto 5432 | Otro PostgreSQL está usando el puerto | Revisa con `sudo ss -tlnp \| grep 5432` y detén el otro servicio |
| `Could not resolve placeholder 'DB_NAME'` | La aplicación no encontró el `.env` | Ejecuta la aplicación desde la carpeta `backend/` y confirma que `.env` existe en la carpeta raíz del proyecto |
| `Could not resolve placeholder 'JWT_SECRET'` | El `.env` es anterior a la clave de las sesiones | Desde la raíz del proyecto: `printf '\nJWT_SECRET=%s\n' "$(openssl rand -base64 48)" >> .env` |
| `nvm: command not found` o `node: command not found` | La terminal se abrió antes de instalar nvm | Cierra la terminal y abre otra |
| El frontend dice *El servidor no está disponible* | El backend está detenido | Ejecuta la aplicación (sección 9.4 o 9.5) |
| `Port 5173 is already in use` | El frontend ya corre en otra terminal | Usa esa, o detenla con **Ctrl + C** |
| La aplicación no se conecta a la base de datos | PostgreSQL está detenido | `docker compose start` y espera a que esté *healthy* |
| Flyway dice `No migrations found` | Todavía no hay migraciones | Es normal mientras no existan archivos en `db/migration` |
| La terminal se queda quieta después de `Started AgendaPymeApplication` | La aplicación está corriendo | Es normal; se detiene con **Ctrl + C** |
| `/actuator/health` responde 200 sin credenciales | Spring Boot lo deja público a propósito | Es normal; `/` debe responder 401 |
| IntelliJ marca errores con *release version 27 not supported* | El *Language level* es mayor que el JDK | *Project Structure → Language level → SDK default* |
| *Edit Configurations* aparece vacío | La aplicación se ejecutó como *Current File* | Crea la configuración desde el ▶ del margen → *Modify Run Configuration* (sección 9.5) |
| Error que menciona FUSE al abrir Toolbox | Falta una librería | `sudo apt install libfuse2t64` |

---

## 14. Lista de verificación final

- [ ] `lsblk -f | grep -i crypt` muestra `crypto_LUKS`
- [ ] `sudo ufw status` muestra `Status: active`
- [ ] `free -h` muestra 8,0Gi de swap
- [ ] `java -version` muestra la última versión de Temurin 25
- [ ] `mvn -version` muestra Maven 3.10.x
- [ ] `node --version` muestra v26.x
- [ ] `ssh -T git@github.com` saluda con tu usuario
- [ ] `docker run hello-world` funciona sin `sudo`
- [ ] `docker compose ps` muestra la base de datos *healthy*
- [ ] `ss -tlnp | grep 5432` muestra `127.0.0.1:5432`
- [ ] `git check-ignore .env` responde `.env`
- [ ] La aplicación arranca en IntelliJ y `/actuator/health` responde `UP`
- [ ] http://127.0.0.1:5173 muestra la pantalla de ingreso

Si todas las casillas están marcadas, el entorno está listo.

---

## Historial de cambios

| Versión | Fecha | Cambio |
| --- | --- | --- |
| 1.0 | Diciembre de 2026 | Primera versión: Ubuntu 26.04, Java 25, Maven, Git/SSH, Docker, PostgreSQL 18 e IntelliJ IDEA |
| 1.1 | Diciembre de 2026 | Frontend: Node.js 26 con nvm, ejecución, rutina y mantenimiento. Clave `JWT_SECRET` en `.env` |
