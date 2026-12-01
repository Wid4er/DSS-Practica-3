# DSSShop · Práctica 3

Aplicación Android en **Java/XML** conectada a un backend **Spring Boot**. Permite buscar productos, gestionar un carrito local, registrar pedidos, consultar puntos de venta en Google Maps y administrar el catálogo con permisos de servidor.

<p>
  <img src="docs/capturas/catalogo.png" width="300" alt="Catálogo de DSSShop en el emulador Pixel 8">
  <img src="docs/capturas/mapa.png" width="300" alt="Mapa con los puntos de venta de demostración recibidos de la API">
</p>

Capturas reales del emulador. Los productos, ilustraciones y almacenes semilla son de demostración; el checkout registra pedidos en H2 y no realiza cobros bancarios.

## Funcionalidades

- Catálogo REST con imágenes, precios y búsqueda por nombre.
- Carrito con cantidades, subtotales decimales y conservación local.
- Pedidos persistentes, confirmación y recuperación de solicitudes pendientes.
- Mapa con puntos de la API, ubicación con permiso e indicaciones.
- Acceso y roles; alta y baja de productos autorizadas para ADMIN.
- Estados de carga, catálogo vacío, errores de red y reintento.

## Ejecutar

Entorno verificado: **JDK 21**, Android SDK **35**, Pixel 8 con Android 15/API 35 y Google APIs. El backend compila para Java 17. Gradle y Maven incluyen sus wrappers; la primera compilación necesita descargar dependencias.

En Linux, con Java, SDK y el AVD configurados:

```bash
git clone https://github.com/Wid4er/DSS-Practica-3.git
cd DSS-Practica-3
./probar-app.sh
```

El lanzador arranca o reutiliza Spring, abre el emulador `DSS_Pixel_8_API_35` e instala la app conservando sus datos. Compila sin ejecutar suites de pruebas. Si arranca Spring, mantén la terminal abierta; `Ctrl+C` detiene ese servidor. Consulta `./probar-app.sh --help` para cambiar JDK, SDK, AVD o puerto.

También puedes abrir la raíz en **Android Studio** y arrancar el backend por separado:

```bash
cd backend-p3
./run-local.sh
```

El host usa `http://localhost:8080/`; Android accede mediante `http://10.0.2.2:8080/`. Accesos de demostración local: **`user` / `user` (USER)** y **`admin` / `admin` (ADMIN)**. El script prepara la configuración local en `.env`; la app no incorpora esas contraseñas.

Para Maps, copia `secrets.properties.example` a `secrets.properties`, configura tu clave de **Maps SDK for Android** restringida al paquete y firma, y recompila. Sin clave, se conserva la lista de puntos recibida de la API. La configuración de Google Cloud y sus requisitos corresponden al titular del proyecto.

Pasos de Android Studio, importación Maven en Spring Tools, permisos y diagnóstico: [ENTORNO_LOCAL.md](ENTORNO_LOCAL.md).

## Arquitectura

```mermaid
flowchart LR
    UI["Android · actividades Java/XML"] --> Cliente["Retrofit + Gson"]
    UI --> Carrito["Carrito local · SharedPreferences"]
    Cliente -->|"HTTP/JSON · 10.0.2.2:8080"| API["Spring Boot · API REST"]
    API --> Seguridad["Autenticación y autorización"]
    Seguridad --> Servicios["Servicios y JPA"]
    Servicios --> H2[("H2 · productos, pedidos, almacenes")]
    UI --> Maps["Google Maps y ubicación"]
    Maps --> Ruta["Indicaciones nativas o web"]
```

El backend amplía la base MVC de la Práctica 1 con una API JSON para Android. Usa una base H2 propia y conserva la web con formularios y CSRF. El carrito móvil es independiente del carrito web.

```mermaid
sequenceDiagram
    participant Persona
    participant Android
    participant Spring
    participant H2
    Persona->>Android: Añadir productos y confirmar compra
    Android->>Spring: POST /api/orders con IDs, cantidades y UUID
    Spring->>H2: Consultar precios y guardar pedido
    H2-->>Spring: Pedido persistido
    Spring-->>Android: Confirmación con ID y total
    Android-->>Persona: Mostrar pedido y vaciar carrito
    Note over Android,Spring: Ante respuesta incierta, recuperar por UUID
```

Los seis esquemas de arquitectura, clases, catálogo, checkout, administración y Maps están en [docs/ESQUEMAS.md](docs/ESQUEMAS.md).

## Organización del trabajo

El desarrollo se ha orquestado con un **TODO por fases**: requisitos, integración, interfaz, carrito, pedidos, Maps, administración y comprobación funcional. El [TODO.md](TODO.md) publicado resume esos hitos y sus criterios de cierre.

## Código y comprobaciones

| Ruta | Contenido |
|---|---|
| `app/` | Actividades, layouts, cliente Retrofit, modelos y repositorios Android |
| `backend-p3/` | API REST, web MVC, seguridad, servicios, persistencia y recursos |
| `assets/productos/` | Ilustraciones SVG propias de demostración, CC0 |
| `scripts/` | Utilidades para la instrumentación opcional |
| `docs/` | Esquemas y capturas |

Se han verificado el catálogo, carrito, pedidos, acceso, administración y Maps en Pixel 8/API 35. El backend también se compiló y arrancó desde fuentes extraídas, con H2 nueva y comprobación de persistencia tras reiniciar. No se ha comprobado la importación gráfica en un workspace nuevo de Spring Tools.

Las suites incluidas cubren backend y lógica Android. Para ejecutarlas de forma opcional:

```bash
./gradlew :app:testDebugUnitTest
(cd backend-p3 && ./mvnw test)
```

HTTP y la cuenta de demostración están destinados al entorno local de la práctica. La configuración release exige HTTPS.
