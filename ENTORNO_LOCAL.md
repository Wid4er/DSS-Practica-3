# Entorno local

## Requisitos

JDK 21, Android SDK 35, Build Tools 35.0.0 y un AVD Pixel 8 con Android 15/API 35 y Google APIs. El proyecto fija AGP 8.9.2, Gradle 8.11.1 y Spring Boot 4.1.1; el backend compila para Java 17. La descarga inicial de dependencias necesita conexión a los repositorios.

Configura tus rutas:

```bash
export JAVA_HOME=/ruta/al/jdk-21
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_HOME="$HOME/Android/Sdk"
```

En Linux, el lanzador de la raíz arranca Spring y el emulador e instala la app:

```bash
./probar-app.sh
```

Usa `P3_AVD=NombreDelAVD ./probar-app.sh` si tu emulador tiene otro nombre. El lanzador necesita Bash, curl, Python 3 y setsid, además del SDK y JDK. No ejecuta suites de pruebas ni borra datos.

## Backend y Spring Tools

Para arrancar solo Spring, desde la raíz:

```bash
cd backend-p3
./run-local.sh
```

El script prepara `backend-p3/.env` con permisos 600. Los accesos de demostración son `user` / `user` (USER) y `admin` / `admin` (ADMIN). Al actualizar, sustituye la antigua contraseña aleatoria de usuario por `user`, salvo que se indique una clave explícita en el entorno. Puedes configurar otras claves con `P3_ADMIN_PASSWORD` y `P3_USER_PASSWORD`: mínimo 12 caracteres, salvo las claves concretas de demo. No copies el `.env` a Git.

La base nueva se crea en `backend-p3/data/dssshop-p3`. Al primer arranque se cargan cinco productos y tres almacenes ficticios; no se necesita una base anterior. No borres esta carpeta para resolver problemas de conexión.

En Spring Tools, el proyecto Maven a importar es **`backend-p3`**:

1. `File → Import → Maven → Existing Maven Projects` y selecciona esa carpeta.
2. Usa JDK 21 en la configuración de Java y en la ejecución.
3. En `Run Configurations → Spring Boot App`, selecciona `com.ejemplo.practica1.Practica1Application`.
4. En `Environment`, configura `P3_ADMIN_PASSWORD=admin` y `P3_USER_PASSWORD=user`; el IDE no carga automáticamente el `.env` del script.
5. En `Arguments → Working directory`, selecciona la carpeta `backend-p3` para conservar la misma ubicación de H2. Ejecuta un solo servidor sobre esa base.

Estos son los pasos de importación; la comprobación ejecutada fue mediante Maven/JAR desde una extracción nueva, no mediante la interfaz de un workspace nuevo de Spring Tools.

En Windows/PowerShell, con Java configurado:

```powershell
cd backend-p3
$env:P3_ADMIN_PASSWORD="admin"
$env:P3_USER_PASSWORD="user"
.\mvnw.cmd spring-boot:run
```

El servidor escucha en `127.0.0.1:8080`. `P3_PORT` permite cambiar el puerto. Comprueba:

```bash
curl -i http://localhost:8080/api/products
curl -i http://localhost:8080/api/stores
```

Ambas rutas deben devolver arrays JSON. `/products` y `/login` son las rutas HTML de la web MVC.

## Android Studio

1. Abre la **raíz de este repositorio**, sincroniza Gradle y selecciona JDK 21 como Gradle JDK.
2. Crea o selecciona Pixel 8/API 35 en Device Manager, con imagen Google APIs.
3. Arranca Spring y ejecuta la configuración `app` en el emulador.

Android utiliza `http://10.0.2.2:8080/`: `10.0.2.2` apunta al host y `localhost` al propio Android. Si cambias el puerto:

```bash
./gradlew -PapiBaseUrl=http://10.0.2.2:8081/ :app:assembleDebug
```

La URL debe acabar en `/`. HTTP está limitado a depuración y destinos locales; release exige HTTPS. Android Studio puede generar `local.properties` con tu SDK, pero no se publica.

## Google Maps

1. Habilita Maps SDK for Android en tu proyecto Google Cloud y cumple los requisitos de cuenta de ese servicio.
2. Restringe la clave a esa API, al paquete `es.ugr.dss.dssshop` y al SHA-1 de tu firma, visible con `./gradlew :app:signingReport`.
3. Copia `secrets.properties.example` como `secrets.properties` y configura allí `MAPS_API_KEY` localmente.
4. Recompila y abre Puntos de venta. Para comprobar ubicación puedes simular una posición desde los controles extendidos del emulador.

El archivo real de la clave se ignora en Git. Sin clave válida se mantiene la lista de almacenes de la API; esa lista no sustituye al mapa. La ubicación se solicita al utilizarla; la denegación, el servicio desactivado o una posición nula no impiden consultar los puntos.

## Pruebas opcionales

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug
(cd backend-p3 && ./mvnw test)
```

Las pruebas backend usan H2 en memoria y credenciales generadas para los tests. Las unitarias Android verifican cálculo, estado y contrato.

La instrumentación requiere un emulador dedicado y un backend de pruebas con los cinco productos y tres almacenes semilla; modifica el carrito y realiza operaciones reales. Con el backend y sus credenciales locales configurados:

```bash
python3 scripts/probar-interfaz.py
```

El script toma las credenciales del `.env` local o del entorno, prepara una entrada temporal protegida y la elimina al terminar. Las capturas y logs se escriben en `artifacts/`, ignorado por Git. `--help` muestra opciones para un caso concreto y otra URL de pruebas. No es necesario ejecutar esta suite para probar manualmente la app.

## Problemas habituales

| Síntoma | Comprobación |
|---|---|
| Conexión rechazada | Spring activo, puerto correcto y URL `10.0.2.2` en Android |
| API devuelve HTML | Usar `/api/products`, no `/products`, y comprobar el backend arrancado |
| 401 o 403 | Credenciales y rol en el servidor |
| Pedido pendiente | Utilizar Comprobar/reintentar; conservar el carrito y sus preferencias |
| Maps sin teselas | Clave, API habilitada, restricciones, firma y conectividad |
| No se puede escribir | Activar teclado físico del AVD y enfocar el campo; revisar también el teclado virtual |
| Java incompatible | Configurar JDK 21 en la terminal, Gradle y ejecución de Spring |
