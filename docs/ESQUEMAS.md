# Esquemas de DSSShop

Diagramas del proyecto Android y su backend Spring Boot.

## 1. Arquitectura general

```mermaid
flowchart LR
    subgraph Emulador["Pixel 8 · Android 15 · API 35"]
        UI["MainActivity y actividades Java/XML"]
        Filas["RecyclerView y adaptadores"]
        Local["CartRepository / CheckoutRepository"]
        Prefs[("SharedPreferences: carrito y solicitud")]
        Retrofit["ApiClient · Retrofit + Gson"]
        SDK["MapsActivity · Maps SDK"]
        UI --> Filas
        UI --> Local --> Prefs
        UI --> Retrofit
        UI --> SDK
    end
    subgraph Backend["backend-p3 · Spring Boot"]
        Seguridad["SecurityConfig: API stateless / web con CSRF"]
        REST["api/: controladores REST y DTO"]
        MVC["controller/: MVC heredado y Thymeleaf"]
        Servicios["ProductService / OrderService / OrderTransactions"]
        Repos["Repositorios JPA"]
        H2[("H2 P3: dssshop-p3")]
        Seguridad --> REST --> Servicios --> Repos --> H2
        Seguridad --> MVC --> Servicios
    end
    Retrofit <-->|"HTTP / JSON · 10.0.2.2:8080"| Seguridad
    Navegador["Navegador web"] --> MVC
    SDK --> Google["Google Maps / ubicación"]
    SDK --> Navegacion["Intent de indicaciones"]
    classDef externo fill:#edf1f8,stroke:#52657a
    class Google,Navegacion externo
```

Android y Spring se ejecutan como procesos distintos. Retrofit/Gson intercambia JSON con la API; JPA persiste productos, pedidos y almacenes en H2. La web MVC heredada de P1 conserva sus formularios y CSRF.

## 2. Clases y responsabilidades

```mermaid
classDiagram
    class MainActivity
    class ProductAdapter
    class AndroidProduct {
        Long id
        String name
        BigDecimal price
        String imageUrl
    }
    class CartRepository
    class Cart
    class CheckoutRepository
    class ApiClient
    class ProductApi
    class OrderApi
    class ProductApiController
    class ProductService
    class ProductRepo
    class OrderApiController
    class OrderService
    class OrderTransactions
    class OrderRepo
    class CustomerOrder
    class OrderLine
    MainActivity --> ProductAdapter
    ProductAdapter --> AndroidProduct
    MainActivity --> ApiClient
    ApiClient --> ProductApi
    ApiClient --> OrderApi
    MainActivity --> CartRepository
    CartRepository --> Cart
    CheckoutRepository --> CartRepository
    CheckoutRepository --> OrderApi
    ProductApi ..> ProductApiController : HTTP JSON
    ProductApiController --> ProductService
    ProductService --> ProductRepo
    OrderApi ..> OrderApiController : HTTP JSON
    OrderApiController --> OrderService
    OrderService --> OrderTransactions
    OrderTransactions --> OrderRepo
    OrderRepo --> CustomerOrder
    CustomerOrder "1" *-- "1..*" OrderLine
```

Product del cliente y Product de JPA son clases distintas conectadas por el contrato JSON. Los adaptadores presentan filas; los repositorios Android mantienen el carrito y coordinan el checkout.

## 3. Consulta del catálogo

```mermaid
sequenceDiagram
    participant Pantalla as MainActivity / BaseActivity
    participant Cliente as ApiClient / Retrofit
    participant API as ProductApiController
    participant Servicio as ProductService
    participant Datos as ProductRepo / H2 P3
    participant Vista as ProductAdapter / RecyclerView
    Pantalla->>Cliente: getProducts() y request(...): enqueue
    Cliente->>API: GET /api/products, Accept JSON
    API->>Servicio: getAllProducts()
    Servicio->>Datos: findAll()
    Datos-->>API: entidades Product
    API-->>Cliente: 200 application/json, array de DTO
    Note over API,Cliente: Jackson serializa y Gson deserializa
    Cliente-->>Pantalla: onResponse(List de Product)
    Pantalla->>Vista: submit(lista)
    Vista->>Vista: crear / vincular filas XML
    alt HTTP 4xx
        Cliente-->>Pantalla: onResponse con status de error
    else transporte o conversión inválida
        Cliente-->>Pantalla: onFailure
    end
```

La consulta se ejecuta de forma asíncrona. El servidor obtiene los productos de H2 y Android representa la respuesta con RecyclerView.

## 4. Carrito y pedido

```mermaid
sequenceDiagram
    participant UI as Activity / ProductAdapter
    participant Carrito as CartRepository
    participant Compra as CheckoutRepository
    participant API as OrderApiController / OrderService
    participant Tx as OrderTransactions
    participant BD as H2 P3
    UI->>Carrito: añadir producto o incrementar cantidad
    Carrito->>Carrito: BigDecimal y preferencias locales
    UI->>Compra: confirmar()
    Compra->>Compra: guardar UUID e IDs/cantidades antes del envío
    Compra->>API: POST /api/orders, credencial local
    API->>API: validar identidad, huella y bloqueo
    API->>Tx: crear o recuperar por propietario y UUID
    Tx->>BD: consultar precios vigentes
    Tx->>BD: guardar pedido y líneas, commit
    Tx-->>API: ID y total confirmado
    API-->>Compra: 201 nuevo o 200 replay idéntico
    Compra->>Carrito: vaciar carrito y clave en una escritura
    Compra-->>UI: LiveData: pedido registrado e ID
    opt respuesta incierta
        Compra->>API: GET /api/orders/by-request/UUID
        API-->>Compra: pedido existente o 404
        Note over Compra,API: Si no existe, reenviar el mismo UUID
    end
```

El carrito se guarda localmente. El servidor vuelve a consultar los precios, valida cantidades y registra un pedido; Android vacía el carrito tras confirmar la operación. La clave de solicitud permite recuperar una respuesta incierta.

## 5. Acceso y administración

```mermaid
sequenceDiagram
    participant Persona as Usuario
    participant Android as LoginActivity / SessionManager
    participant Seguridad as SecurityConfig
    participant Identidad as AuthApiController
    participant Admin as AdminActivity
    participant Productos as ProductApiController / H2
    Persona->>Android: introducir credencial local
    Android->>Seguridad: GET /api/auth/me, Basic local
    Seguridad->>Identidad: autenticación válida
    Identidad-->>Android: identidad y roles de negocio
    Android->>Android: sesión solo en memoria
    Android-->>Admin: mostrar gestión solo si ADMIN
    Admin->>Seguridad: POST o DELETE /api/products
    alt rol ADMIN
        Seguridad->>Productos: operación autorizada
        Productos-->>Admin: 201 con ID / 204
        Admin->>Productos: refrescar catálogo
    else sin credencial o sin rol
        Seguridad-->>Admin: 401 o 403 JSON
    end
```

La identidad y los roles proceden del servidor. Las operaciones de alta y baja requieren ADMIN; ocultar un botón en Android no sustituye la autorización.

## 6. Maps, permisos e indicaciones

```mermaid
flowchart TD
    Abrir["Abrir MapsActivity"] --> API["GET /api/stores: puntos de demostración"]
    API --> Lista["Lista recibida de API"]
    Abrir --> Clave{"¿Clave y Play Services disponibles?"}
    Clave -->|No| Limite["Explicar limitación; conservar lista"]
    Clave -->|Sí| Fragmento["SupportMapFragment / getMapAsync"]
    Fragmento --> Ready["onMapReady"] --> Marcadores["Marcadores con coordenadas de API"]
    Marcadores --> Teselas["Carga efectiva de teselas"]
    Ready --> Ubicacion["Usuario pulsa Mi ubicación"]
    Ubicacion --> Permiso{"¿Permiso runtime?"}
    Permiso -->|Denegado| Mensaje["Mensaje; lista y puntos siguen disponibles"]
    Permiso -->|Preciso o aproximado| Fused["FusedLocationProviderClient"]
    Fused --> Resultado{"¿Servicio y posición válidos?"}
    Resultado -->|No| Mensaje
    Resultado -->|Sí| Usuario["Centrar cámara en ubicación"]
    Lista --> Destino["Seleccionar punto"]
    Marcadores --> Destino
    Destino --> Intent["Intent Google Maps; alternativa web"]
    Intent --> Ruta["Abrir destino externo"]
    classDef externo fill:#edf1f8,stroke:#52657a
    class Teselas,Usuario,Ruta externo
```

Los puntos se descargan de la API. Maps solicita ubicación al utilizar esa función y mantiene los puntos ante denegación o posición nula. Las indicaciones abren Google Maps con alternativa web.
