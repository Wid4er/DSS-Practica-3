# TODO · DSSShop

El desarrollo se organizó por fases, siguiendo los bloques funcionales del guion. Este seguimiento resume los hitos y sus comprobaciones, sin configuración personal del entorno.

## 1. Preparación e integración

- [x] Revisar el guion, las plantillas y la aplicación previa.
- [x] Identificar las rutas MVC existentes y definir la API JSON para Android.
- [x] Preparar Android Java/XML y backend Spring Boot con wrappers.
- [x] Configurar la comunicación del emulador mediante `10.0.2.2`.

## 2. Catálogo

- [x] Consumir productos reales del backend con Retrofit/Gson y llamadas asíncronas.
- [x] Mostrar nombre, precio e imagen con RecyclerView.
- [x] Añadir búsqueda y estados de carga, vacío, error y reintento.
- [x] Conectar cada fila con la operación de añadir al carrito.

## 3. Carrito y pedidos

- [x] Añadir, incrementar, reducir y eliminar productos.
- [x] Calcular subtotales y total con aritmética decimal.
- [x] Conservar el carrito local al navegar y reabrir la app.
- [x] Registrar pedidos en el servidor con sus líneas y precios vigentes.
- [x] Confirmar antes de vaciar el carrito y recuperar solicitudes pendientes por UUID.

## 4. Maps y ubicación

- [x] Integrar Maps SDK y configuración local de la clave.
- [x] Descargar los puntos de venta desde la API y mostrar marcadores.
- [x] Gestionar permisos, ubicación desactivada y posición nula.
- [x] Comprobar el mapa real y una posición simulada en el emulador.
- [x] Abrir indicaciones con alternativa web y adaptar la pantalla horizontal.

## 5. Acceso y administración

- [x] Configurar `user` / `user` y `admin` / `admin` como accesos locales de demostración.
- [x] Obtener identidad y roles del backend.
- [x] Autorizar en servidor las operaciones de administración.
- [x] Crear, consultar y eliminar productos desde Android.
- [x] Comprobar el rechazo de operaciones sin autenticación o permisos.

## 6. Comprobación y presentación

- [x] Compilar Android y backend y comprobar los recorridos funcionales.
- [x] Verificar pedidos persistentes tras reiniciar Spring con una base nueva.
- [x] Incorporar pruebas de cálculo, contrato y operaciones del backend.
- [x] Preparar instrucciones de ejecución, capturas y esquemas.
- [x] Mantener claves, credenciales locales, bases y archivos generados fuera de Git.

Las pruebas de volumen y las auditorías exhaustivas de dispositivos o accesibilidad quedan como mejoras opcionales. La comprobación de arranque desde fuentes extraídas se realizó en el mismo equipo, reutilizando la caché Maven; la importación gráfica en un workspace nuevo de Spring Tools no se ha verificado.
