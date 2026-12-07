# BexAI Inventario — Manual de Uso y Guía del Proyecto

**BexAI Inventario** es una aplicación móvil Android diseñada para que cualquier trabajador de tienda, bodega o gerencia pueda **controlar el stock de múltiples sucursales desde su celular**, escanear códigos de barras con la cámara, registrar entradas o salidas de productos, recibir avisos cuando falta mercadería y exportar reportes a Excel.

> Funciona tanto **sin internet** (guardando los datos en el propio teléfono) como **conectada en tiempo real** a los servidores del sistema.

---

## Integrantes del Equipo

- **Andrés Savaria**
- **Adán Valdebenito**
- **Vicente Mitchell**

---

## 1. Cómo empezar a usar la aplicación

### Opción A: Instalar directamente en un celular Android
1. Descarga el archivo firmado [`app/release/app-release.apk`](app/release/app-release.apk) en tu teléfono Android (Android 8.0 o superior).
2. Ábrelo y acepta instalar aplicaciones de fuentes confiables si Android lo solicita.
3. Abre **BexAI Inventario**.

### Opción B: Probar sin servidor (Modo Offline listo para usar)
Si quieres probar la app inmediatamente sin levantar servidores:
1. En la pantalla de inicio de sesión, toca el banner superior de conexión y selecciona **Solo Local (Offline Room)**.
2. Toca el botón **"Cargar Catálogo Local de Prueba (Offline)"** al final de la pantalla de inicio de sesión.
3. ¡Listo! Se cargarán **4 sucursales** (*Tienda Central Santiago, Sucursal Providencia, Bodega Maipú y Sucursal Viña del Mar*) y productos de ejemplo para probar todas las funciones.

---

## 2. Perfiles de usuario y acceso

Al abrir la app verás 4 perfiles de trabajo. Cada uno muestra solo las herramientas que necesita según su labor:

| Perfil | Para quién es | ID de prueba | PIN | Qué puede hacer |
|---|---|---|---|---|
| **Operador / Reponedor** | Personal en pasillo o terreno | `OP-01` | *(Opcional)* `1234` | Escanear códigos, ver catálogo, registrar entradas/salidas/conteos y ver alertas. |
| **Jefe de Bodega** | Encargado de bodega | `BOD-01` | `1234` | Todo lo del operador + realizar **ajustes directos de stock** y gestionar alertas. |
| **Personal de Tienda (Ventas)** | Vendedores en piso | `VEN-01` | *(Opcional)* `1234` | Consultar stock en todas las tiendas para clientes, escanear precios y ver el mapa. |
| **Gerencia / Administrador** | Supervisores y gerentes | `GER-01` | `1234` | Ver tablero de KPIs, valorización en CLP/USD, auditoría completa, alertas, mapa y exportar CSV/Excel. |

### Gestión de cuenta disponible desde la app
- **Registrar una cuenta nueva:** en el login toca **"Registrar cuenta"**, elige tu perfil, escribe un ID con el prefijo correspondiente (`OP-`, `BOD-`, `VEN-` o `GER-`), tu nombre, correo y un PIN de 4 dígitos.
- **Recuperar tu PIN:** si olvidaste tu PIN, toca **"¿Olvidaste tu PIN?"**, ingresa tu ID + correo registrado y define un PIN nuevo.
- **Editar perfil o cerrar sesión:** dentro de cualquier panel toca el ícono de persona arriba a la derecha (**Mi Perfil**) para actualizar tu nombre, correo, tienda asignada, cambiar tu PIN o cerrar sesión.

---

## 3. Qué puedes hacer en la aplicación (Guía paso a paso)

### 1. Elegir tu sucursal o bodega
- **Para qué sirve:** indicarle a la app en qué tienda o bodega estás trabajando en ese momento para que los conteos y movimientos queden registrados en el lugar correcto.
- **Cómo se usa:** al entrar como **Operador** o **Jefe de Bodega**, toca la sucursal correspondiente de la lista. Desde arriba también puedes sincronizar tiendas o abrir el mapa.

### 2. Escanear códigos de barras (Cámara o Simulador)
- **Para qué sirve:** identificar un producto en segundos sin escribir códigos a mano ni cometer errores de tipeo.
- **Cómo se usa:**
  1. Entra a **Escanear Código de Barras**.
  2. Toca **"Abrir lector de cámara"** para escanear códigos EAN-13, EAN-8, Code 128 o QR reales con la cámara del celular.
  3. *(Si estás probando en un computador/emulador sin cámara)*, puedes tocar cualquiera de los **Códigos de Prueba** en la parte inferior o escribir el código manualmente y tocar buscar.
  4. Al encontrar el producto, toca **"Registrar Entrada / Salida / Conteo Físico"** para actualizar su stock de inmediato.

### 3. Consultar y administrar el catálogo de productos
- **Para qué sirve:** revisar qué productos hay en tu tienda, cuánto cuesta cada uno y cuántas unidades quedan.
- **Cómo se usa:** entra a **Consultar Catálogo e Inventario**, busca por nombre, categoría o código de barras, toca el botón **`+`** para crear un producto nuevo, o edita/elimina los existentes.

### 4. Registrar movimientos de inventario
- **Para qué sirve:** mantener actualizado el stock real cada vez que entra mercadería, sale una venta o se hace un inventario físico.
- **Tipos de movimiento:**
  - **Entrada:** suma unidades que llegan a la tienda/bodega.
  - **Salida:** descuenta unidades vendidas o despachadas.
  - **Conteo Físico:** reemplaza el stock por la cantidad real contada en estantería.
  - **Ajuste:** corrección administrativa *(habilitada solo para Jefe de Bodega y Gerencia)*.
- Cada movimiento guarda automáticamente quién lo hizo, la tienda, la fecha/hora UTC y observaciones. Si el stock queda igual o menor al mínimo, se genera una **alerta de quiebre**.

### 5. Atender consultas de clientes (*Perfil Ventas*)
- **Para qué sirve:** cuando un cliente pregunta por un producto agotado en una tienda, revisar al instante si hay stock disponible en otra sucursal cercana.
- **Cómo se usa:** entra a **Consulta de Stock para Clientes** y escribe el nombre, código o categoría; la app muestra la disponibilidad y precio en todas las sucursales.

### 6. Ver el mapa GPS de tiendas y bodegas
- **Para qué sirve:** ubicar todas las sucursales de la red y saber cuál está más cerca de ti para derivar clientes o traslados.
- **Cómo se usa:** entra a **Mapa de Sucursales y Bodegas** y concede el permiso de ubicación. La app mostrará tu posición GPS en el mapa interactivo y ordenará la lista desde la sucursal **Más cercana** (con distancia en metros o kilómetros) hasta la más lejana.

### 7. Revisar y resolver alertas de quiebre de stock
- **Para qué sirve:** enterarse rápido qué productos están por agotarse y evitar perder ventas.
- **Cómo se usa:** entra a **Alertas de Quiebre de Stock** para ver productos críticos, crear alertas manuales de reposición o marcar una alerta como resuelta cuando llegue mercadería.

### 8. Revisar el historial y auditoría de movimientos
- **Para qué sirve:** saber exactamente qué ocurrió con el stock (qué operador movió qué producto, cuándo y por qué).
- **Cómo se usa:** entra a **Historial de Movimientos / Trazabilidad y Auditoría**; puedes consultar todos los registros, editar observaciones o eliminar registros de prueba.

### 9. Tablero Gerencial e indicadores económicos en vivo (*Perfil Gerencia*)
- **Para qué sirve:** entregar una vista ejecutiva rápida del negocio sin revisar planillas manuales.
- **Qué muestra:**
  - Resumen en tarjetas con el total de **Productos en catálogo**, **Quiebres en alerta** y **Movimientos auditados**.
  - Valor del **Dólar (USD)**, **UF** y **Euro (EUR)** del día consultados en vivo desde `mindicador.cl`, junto con la **valorización total del inventario en CLP y USD**.

### 10. Exportar reportes a Excel (CSV)
- **Para qué sirve:** descargar una planilla lista para abrir en Microsoft Excel, Google Sheets o compartir por correo.
- **Cómo se usa:** entra a **Exportación de Reportes** (desde el Tablero Gerencial) y presiona el botón para generar el archivo. Se guardará automáticamente en la carpeta **Descargas (`Downloads`)** de tu celular en formato CSV UTF-8.

---

## 4. Configurar la conexión (Offline vs. Servidor en vivo)

En la pantalla de inicio de sesión o en los paneles puedes tocar el banner de estado del servidor para elegir cómo trabajará la app:

- **Local (Emulador Android):** conecta automáticamente al servidor local en `http://10.0.2.2:8080/api/`.
- **Local (Celular en Wi-Fi):** permite ingresar la IP local de tu computador (ej. `http://192.168.1.100:8080/api/`).
- **Nube (Railway / Render / Supabase):** conecta vía HTTPS a un servidor desplegado en la nube.
- **Solo Local (Offline Room):** funciona 100% en el teléfono sin requerir servidor encendido.

---

<details>
<summary><strong>5. Información Técnica y Guía para Desarrolladores / Evaluación (DSY1105)</strong></summary>

### Arquitectura y Estructura del Repositorio
- **App Móvil (`app/`):** Kotlin + Jetpack Compose (Material 3) + MVVM + Room v2 + Retrofit + POO (`PersonaSistema`, `BaseRepository`, interfaces de repositorio).
- **Backend (`backend/`):** 4 microservicios Spring Boot con base de datos operativa (H2 local persistente, Docker PostgreSQL 16 o Supabase):
  - `api-gateway` (`:8080`) — enrutamiento `/api/**` y `/api/health`
  - `catalogo-service` (`:8081`) — `/api/tiendas`, `/api/productos`
  - `movimientos-service` (`:8082`) — `/api/movimientos`
  - `alertas-service` (`:8083`) — `/api/alertas`

### Endpoints Utilizados
- **Microservicios propios (vía API Gateway `:8080/api/`):**
  - Salud: `GET /api/health`
  - Tiendas: `GET /api/tiendas`, `POST /api/tiendas`, `PUT /api/tiendas/{id}`, `DELETE /api/tiendas/{id}`
  - Productos: `GET /api/productos`, `GET /api/productos/tienda/{tiendaId}`, `GET /api/productos/buscar`, `GET /api/productos/quiebres`, `POST /api/productos`, `PUT /api/productos/{id}`, `PATCH /api/productos/{id}/stock`, `DELETE /api/productos/{id}`
  - Movimientos: `GET /api/movimientos`, `GET /api/movimientos/auditoria/{tiendaId}`, `POST /api/movimientos/registrar`, `PATCH /api/movimientos/{id}/observaciones`, `DELETE /api/movimientos/{id}`
  - Alertas: `GET /api/alertas`, `GET /api/alertas/quiebres`, `POST /api/alertas`, `PUT /api/alertas/{id}`, `PATCH /api/alertas/{id}/resolver`, `DELETE /api/alertas/{id}`
- **API Externa Pública (vía Retrofit independiente):**
  - `GET https://mindicador.cl/api` (USD Observado, UF y EUR en vivo).

### Cómo ejecutar el proyecto desde el código fuente
1. **Levantar el Backend local (opcional, requiere Java/Maven):**
   ```powershell
   cd backend
   .\start-local.ps1
   ```
   *(También disponible con Docker mediante `backend/docker-compose.yml`).*
2. **Compilar la app Android:**
   ```powershell
   .\gradlew.bat assembleDebug
   ```
3. **Ejecutar pruebas unitarias y reporte JaCoCo (23 tests con JUnit 4 + MockK + Coroutines Test, cobertura >= 80%):**
   ```powershell
   .\gradlew.bat testDebugUnitTest jacocoTestReport
   ```
   El reporte HTML se genera en `app/build/reports/jacoco/jacocoTestReport/html/index.html`.

### APK Firmado y Keystore
- **Archivo Keystore (`.jks`):** `app/bexai-release.jks`
- **APK Release firmado:** `app/release/app-release.apk`
- **Configuración Gradle:** bloque `signingConfigs.release` en `app/build.gradle.kts` (comando `.\gradlew.bat assembleRelease`).

### Evidencia de Trabajo Colaborativo
- Repositorio público en GitHub con ramas y Pull Requests integrados (`feature/capa-datos`, `feature/autenticacion-operaciones`, `feature/reportes-mapa-ui` y commits distribuidos entre **Andrés Savaria**, **Adán Valdebenito** y **Vicente Mitchell**).

</details>
