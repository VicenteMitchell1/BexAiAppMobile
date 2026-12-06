# BexAI Backend Microservicios — Guía Local y Nube

## Arquitectura
- `api-gateway` (`:8080`): Enrutamiento único (`/api/tiendas`, `/api/productos`, `/api/movimientos`, `/api/alertas`, `/api/health`)
- `catalogo-service` (`:8081`): CRUD de tiendas, productos y quiebres (esquema `catalogo`)
- `movimientos-service` (`:8082`): Registro y auditoría de entradas, salidas, ajustes y conteos; actualiza stock en `catalogo-service` y dispara/resuelve alertas en `alertas-service` (esquema `movimientos`)
- `alertas-service` (`:8083`): CRUD y resolución de alertas de quiebre (esquema `alertas`)

## Opción 1: Ejecución Local en Windows (Sin Docker, base de datos activa H2 persistente)
```powershell
cd C:\BexAI\backend
.\start-local.ps1
```
Para detener los procesos:
```powershell
.\stop-local.ps1
```

## Opción 2: Ejecución Local con Docker Compose + PostgreSQL 16
```bash
cd C:\BexAI\backend
docker compose up --build
```

## Opción 3: Despliegue en la Nube (Supabase + Render o Railway)
1. En **Supabase**, abre **SQL Editor** y ejecuta [`supabase/init-supabase.sql`](supabase/init-supabase.sql).
2. Copia el JDBC del **Session Pooler** de Supabase (puerto `5432` o `6543`, IPv4 compatible):
   - `CATALOGO_DB_URL`: `jdbc:postgresql://<HOST>:5432/postgres?currentSchema=catalogo&sslmode=require`
   - `MOVIMIENTOS_DB_URL`: `jdbc:postgresql://<HOST>:5432/postgres?currentSchema=movimientos&sslmode=require`
   - `ALERTAS_DB_URL`: `jdbc:postgresql://<HOST>:5432/postgres?currentSchema=alertas&sslmode=require`
3. En **Render** (usando [`render.yaml`](render.yaml)) o **Railway**, despliega los 4 servicios (`catalogo-service`, `alertas-service`, `movimientos-service`, `api-gateway`).
4. En la app móvil BexAI (pantalla **Configurar Servidor**), selecciona **Nube (Railway / Render)** e ingresa la URL pública de tu `api-gateway` (ejemplo: `https://bexai-api-gateway.onrender.com/api/`).
