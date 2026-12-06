# BexAI — Gestión de Inventario Multi-Tienda y Control Operativo

Aplicación móvil Android (**Kotlin + Jetpack Compose + MVVM + Room + Retrofit**) integrada con una arquitectura de **4 microservicios Spring Boot**, consumo de **API externa pública (`mindicador.cl`)**, **recursos nativos seguros en runtime**, **suite de pruebas unitarias con MockK + Coroutines Test + JaCoCo (>= 80%)** y **APK Release firmado**.

---

## 1. Integrantes y Roles (DSY1105)

- **Integrante 1**: Arquitectura MVVM, Capa de Datos (Room / Retrofit), Microservicios Spring Boot y Pruebas Unitarias + JaCoCo.
- **Integrante 2**: Interfaz Jetpack Compose, Recursos Nativos (Cámara MLKit, GPS FusedLocation + OSMDroid, Exportación MediaStore) y Documentación.
- **Tablero Trello y Repositorio GitHub**: Trabajo colaborativo por ramas (`feature/capa-datos`, `autenticacion-operaciones`, `reportes-mapa-ui`, etc.) y seguimiento de tarjetas en Trello.

---

## 2. Arquitectura General del Sistema

### 2.1. App Móvil (`app/`) — MVVM + POO + Persistencia Local
- **Modelos y POO (`data/model/`)**:
  - Jerarquía explícita con herencia y polimorfismo: `Identificable`, `abstract class PersonaSistema`, `OperadorSistema`, `SupervisorSistema`, `RolUsuario`, `SesionUsuario`, `IndicadoresEconomicos`.
- **Persistencia Local Room (`data/local/`)**:
  - `AppDatabase` (v2) con entidades `TiendaEntity`, `ProductoEntity`, `MovimientoEntity`, `AlertaEntity` y `UsuarioEntity` (para autenticación, registro, recuperación de PIN y edición de perfil).
  - `MediaStoreReporteExporter` (`IReporteExporter`) para exportación segura de CSV en `Downloads`.
- **Capa Remota (`data/remote/`)**:
  - `BexAiApiService` + `RetrofitClient` + `BackendRealtimeHub` (conectado al API Gateway Spring Boot en tiempo real o modo offline Room).
  - `IndicadoresApiService` + `IndicadoresRetrofitClient` (`https://mindicador.cl/`) completamente desacoplado de los microservicios propios.
- **Repositorios (`data/repository/`)**:
  - `BaseRepository` (clase abstracta base) e interfaces explícitas (`IAuthRepository`, `IInventarioRepository`, `IMovimientosRepository`, `IAlertasRepository`, `IIndicadoresRepository`) implementadas por `AuthRepository`, `InventarioRepository`, `MovimientosRepository`, `AlertasRepository` e `IndicadoresRepository`.
- **Dominio y Validaciones (`domain/`)**:
  - `AuthValidator` (login, registro, recuperación de PIN y perfil), `ProductoValidator`, `MovimientoValidator` (reglas RBAC y límites de stock), `AlertaValidator`, `ServerConfigValidator`, y `LocationUtils` (cálculo Haversine de cercanía GPS).
- **ViewModels (`viewmodel/`)**:
  - `AuthViewModel`, `InventarioViewModel`, `MovimientoViewModel`, `AlertasViewModel`, `GerencialViewModel`, `ScannerViewModel`, `ServerConfigViewModel` con inyección de dependencias por constructor para facilitar pruebas con `MockK`.
- **UI Jetpack Compose + Material 3 + Animaciones (`ui/screens/`, `ui/components/`)**:
  - Transiciones y animaciones funcionales con `AnimatedVisibility`, `Crossfade` y `animateContentSize`.

### 2.2. Backend Microservicios (`backend/`) — Spring Boot
| Servicio | Puerto | Responsabilidad |
|---|---:|---|
| `api-gateway` | `8080` | Enrutamiento unificado `/api/**` y endpoint agregado `/api/health` |
| `catalogo-service` | `8081` | CRUD de tiendas y productos (`/api/tiendas`, `/api/productos`) |
| `movimientos-service` | `8082` | Entradas, salidas, ajustes, conteos y auditoría (`/api/movimientos`) |
| `alertas-service` | `8083` | Alertas automáticas y manuales de quiebre de stock (`/api/alertas`) |

---

## 3. Roles RBAC y Flujos de Autenticación

| Rol | Prefijo ID | PIN Demo | Privilegios |
|---|---|---|---|
| `OPERADOR` (Operador / Reponedor) | `OP-` (ej. `OP-01`) | `1234` (opcional en acceso rápido) | Escaneo, inventario, entradas/salidas/conteo |
| `BODEGA` (Jefe de Bodega) | `BOD-` (ej. `BOD-01`) | `1234` (obligatorio) | Todo lo operativo + ajustes directos y alertas |
| `VENTAS` (Personal de Tienda) | `VEN-` (ej. `VEN-01`) | `1234` (opcional en acceso rápido) | Consulta de stock multi-tienda, escaneo y mapa |
| `GERENTE` (Gerencia / Admin) | `GER-` (ej. `GER-01`) | `1234` (obligatorio) | Tablero KPI, indicadores externos, auditoría, exportación CSV y mapa |

Flujos implementados:
- **Inicio de sesión (`LoginScreen`)** con validación por rol/prefijo y PIN verificado contra Room.
- **Registro de operadores (`RegistroUsuarioScreen`)** con validación de formato, correo y duplicados.
- **Recuperación de PIN (`RecuperarPinScreen`)** validando identificador + correo registrado.
- **Edición de perfil (`PerfilUsuarioScreen`)** accesible desde los paneles operativos, de ventas y gerencial.

---

## 4. Recursos Nativos Seguros y API Externa Pública

1. **Cámara / Escáner de Códigos de Barras (`EscaneoScreen.kt`)**:
   - Integración de `Google Play Services Code Scanner` (MLKit `GmsBarcodeScanning`) para formatos EAN-13, EAN-8, Code 128 y QR, más simulador para emulador.
2. **GPS en Tiempo Real + Mapa Interactivo (`MapaTiendasScreen.kt`)**:
   - Solicitud de permisos en runtime (`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`) mediante `rememberLauncherForActivityResult`.
   - Obtención de coordenadas con `FusedLocationProviderClient`, marcador de ubicación en `OSMDroid`, cálculo de distancias y ordenamiento automático resaltando la sucursal más cercana.
3. **Almacenamiento Seguro con MediaStore (`ExportarReporteScreen.kt` / `MediaStoreReporteExporter.kt`)**:
   - Generación y descarga de reportes CSV UTF-8 en `Downloads` utilizando `MediaStore.Downloads` en Android 10+ (API 29+) con compatibilidad hacia API 26+.
4. **API Externa Pública vía Retrofit (`PanelGerencialScreen.kt`)**:
   - Consumo de `https://mindicador.cl/api` (`IndicadoresApiService`) para desplegar en vivo el valor de **USD Observado**, **UF**, **EUR** y la valorización estimada del inventario en **CLP y USD**.

---

## 5. Ejecución del Proyecto

### 5.1. Levantar Backend Local (Opcional — también funciona en modo Offline Room)
```powershell
cd backend
.\start-local.ps1
```
*(En emulador Android la app se conecta automáticamente a `http://10.0.2.2:8080/api/`; desde el ícono de servidor en Login/Paneles se puede cambiar a IP LAN, Nube o Solo Local Offline).*

### 5.2. Compilar App Android
```powershell
.\gradlew.bat assembleDebug
```

---

## 6. Pruebas Unitarias y Cobertura JaCoCo (>= 80%)

La suite de pruebas unitarias (`app/src/test/java/com/bexai/inventario/`) utiliza **JUnit 4**, **MockK** y **kotlinx-coroutines-test** (`UnconfinedTestDispatcher`, `Dispatchers.setMain`, `coEvery`, `coVerify`):

- `DomainValidationTest`: reglas de validación de auth, productos, movimientos, alertas, configuración de servidor, geolocalización (`LocationUtils`), polimorfismo (`PersonaSistema`) y mapeos DTO.
- `RepositoryTests`: pruebas unitarias de `AuthRepository`, `InventarioRepository`, `MovimientosRepository`, `AlertasRepository` e `IndicadoresRepository`.
- `AuthAndServerViewModelTests` & `ViewModelTests`: pruebas de `AuthViewModel`, `ServerConfigViewModel`, `InventarioViewModel`, `MovimientoViewModel`, `AlertasViewModel`, `GerencialViewModel` y `ScannerViewModel`.
- `RemoteLayerTests`: pruebas de `ServerConfig`, `RetrofitClient` y `BackendRealtimeHub`.

Ejecutar pruebas y generar reporte de cobertura JaCoCo:
```powershell
.\gradlew.bat testDebugUnitTest jacocoTestReport
```
El reporte HTML se genera en `app/build/reports/jacoco/jacocoTestReport/html/index.html` y el XML en `app/build/reports/jacoco/jacocoTestReport/jacocoTestReport.xml`.

---

## 7. Firma del APK Release (`.jks` + `signingConfigs`)

El proyecto incluye el keystore `app/bexai-release.jks` y el bloque `signingConfigs.release` configurado en `app/build.gradle.kts` (con soporte de variables de entorno `BEXAI_KEYSTORE_PASS`, `BEXAI_KEY_ALIAS`, `BEXAI_KEY_PASS`).

Generar APK Release firmado:
```powershell
.\gradlew.bat assembleRelease
```
El APK firmado resultante se encuentra en `app/release/app-release.apk` (y en `app/build/outputs/apk/release/app-release.apk`).
