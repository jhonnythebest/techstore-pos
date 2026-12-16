# Manual de TechStore POS — `TechStore-POS_Spring+Angular`

Manual completo (desde cero) para instalar, ejecutar, usar, mantener y desplegar el sistema.
Marca visible: **TechStore POS** · Versión: **1.0.0**.

---

## Índice

1. [Qué es el sistema](#1-qué-es-el-sistema)
2. [Arquitectura y estructura](#2-arquitectura-y-estructura)
3. [Requisitos previos](#3-requisitos-previos)
4. [Puesta en marcha desde cero](#4-puesta-en-marcha-desde-cero)
5. [Uso del sistema](#5-uso-del-sistema)
6. [Reglas de negocio](#6-reglas-de-negocio)
7. [Base de datos y migraciones](#7-base-de-datos-y-migraciones)
8. [API REST](#8-api-rest)
9. [Pruebas y calidad](#9-pruebas-y-calidad)
10. [Despliegue y producción](#10-despliegue-y-producción)
11. [Solución de problemas](#11-solución-de-problemas)
12. [Glosario y referencias](#12-glosario-y-referencias)

---

## 1. Qué es el sistema

**TechStore POS** es una aplicación web full-stack de **punto de venta (POS)** para comercios peruanos: ventas con boleta/factura, caja diaria con arqueo, inventario, clientes con consulta RENIEC y usuarios con roles.

- **Backend**: Spring Boot 4.2.0 · Java 21 · Spring Data JPA (MySQL) · Spring Security + JWT · Flyway · Bean Validation.
- **Frontend**: Angular 22 (standalone, signals) · TypeScript · Vitest + ESLint.
- **Base de datos**: MySQL (8.4 en Docker, probada también contra 9.7 local), esquema versionado con Flyway.

Roles del sistema: **ADMINISTRADOR** y **VENDEDOR** (ver [5.1](#51-roles-y-matriz-de-permisos)).

**Alcance actual (v1.0.0)**: login con JWT, dashboard, POS, caja (apertura/cierre/arqueo/desglose), historial de ventas con comprobante imprimible, CRUD de productos (paginado + búsqueda), categorías, clientes (DNI/RUC + RENIEC), usuarios/roles, reportes básicos en dashboard.

**Fuera de alcance en esta versión**: anulación de ventas, kardex/ajustes de stock, y facturación electrónica SUNAT (planificados como fases siguientes).

---

## 2. Arquitectura y estructura

```
backend/    API REST Spring Boot (puerto 8080)
  src/main/java/com/sistemaventasweb/
    config/      SecurityConfig (matriz de roles, CORS, proveedor auth), RestClientConfig
    security/    JwtService, JwtAuthFilter, CustomUserDetailsService, handlers 401/403
    controller/api/  10 controladores REST (/api/**)
    service/     Lógica de negocio (IVentaService, ICierreCajaService, ...)
    repository/  Spring Data JPA
    model/       11 entidades JPA
    dto/         Request/Response (records)
    exception/   ApiExceptionHandler + excepciones de dominio
  src/main/resources/
    application.properties
    db/migration/   V1__baseline.sql, V2__unique_constraints.sql, V3__venta_cierre_caja.sql
    db/seed/        R__seed_demo_data.sql (datos demo, opt-in)
  src/test/java/    106 tests (JUnit 5, MockMvc + H2)
frontend/   SPA Angular 22 (puerto 4200)
  src/app/core/      servicios HTTP, modelos, guards, interceptor, environments
  src/app/pages/     login, layout, dashboard, ventas (POS), caja, productos, categorias, clientes, usuarios
  src/app/shared/    modales (confirmar, cliente rápido)
  eslint.config.js · Vitest (32 tests)
db_techstore.sql → ya no existe: reemplazado por Flyway (ver §7)
informe/    datos/ (CSV + resumen.md) · diagramas/ (ER en .svg, .pdf, .mmd)
docker-compose.yml · env.example · .github/workflows/ci.yml
```

Flujo de una petición: `Angular (HttpClient + JWT Bearer)` → `JwtAuthFilter` (valida token y usuario activo) → `SecurityConfig` (matriz de roles) → `RestController` → `IXxxService` (`@Transactional`) → `Repository` → MySQL.

CORS: permitido solo para `CORS_ALLOWED_ORIGINS` (por defecto `http://localhost:4200`).
Sesión: stateless (sin cookies); el JWT viaja en `Authorization: Bearer <token>`.

---

## 3. Requisitos previos

| Herramienta | Versión | Nota |
|---|---|---|
| Java JDK | 21 | `JAVA_HOME` configurado |
| Maven | Wrapper incluido (`./mvnw` / `mvnw.cmd`) | No requiere instalación |
| Node.js / npm | 22+ (probado con 24 y npm 11) | Para el frontend |
| MySQL | 8.4+ (probado 8.0, 8.4 Docker y 9.7 local) | Puerto 3306 |
| Docker + Compose | Opcional | Alternativa todo-en-uno |
| Git | Cualquiera reciente | Control de versiones |

---

## 4. Puesta en marcha desde cero

### 4.1 Base de datos MySQL

Opción A — **MySQL local** (recomendada si ya lo tenés instalado):

1. Asegurate de que el servicio MySQL esté corriendo en `localhost:3306` (Windows: servicio `MySQL97` u homólogo; Linux: `mysql`).
2. Creá la base (o dejá que la conexión la cree con `createDatabaseIfNotExist=true`):
   ```sql
   CREATE DATABASE IF NOT EXISTS db_techstore CHARACTER SET utf8mb4;
   CREATE USER IF NOT EXISTS 'techstore'@'%' IDENTIFIED BY 'una-clave-fuerte';
   GRANT ALL PRIVILEGES ON db_techstore.* TO 'techstore'@'%';
   ```
   El usuario necesita privilegios DDL: **Flyway crea/actualiza el esquema**.
3. Opcional (datos de demostración en instalación nueva): el seed se carga solo si `FLYWAY_LOCATIONS` incluye `classpath:db/seed` (ver §7).

> **Bases existentes**: si ya tenías una base `db_techstore` creada a mano, Flyway la registra como *baseline V1* (`baseline-on-migrate=true`) y aplica V2, V3 y siguientes — no re-ejecuta V1.

### 4.2 Variables de entorno

Todas tienen valor por defecto para desarrollo local; en producción **definí las tuyas** (los secretos van por entorno, nunca en el repo):

| Variable | Defecto | Descripción |
|---|---|---|
| `SERVER_PORT` | `8080` | Puerto del backend |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `3306` / `db_techstore` | Conexión MySQL |
| `DB_USER` / `DB_PASS` | `root` / `123456` | Credenciales MySQL (default de dev; cambiar en prod) |
| `JPA_DDL_AUTO` | `validate` | Hibernate solo valida contra el esquema Flyway. No usar `update` salvo experimento local |
| `JPA_SHOW_SQL` | `false` | Log de SQL |
| `FLYWAY_ENABLED` | `true` | Migraciones activas (los tests las apagan) |
| `FLYWAY_LOCATIONS` | `classpath:db/migration` | Agregar `,classpath:db/seed` para cargar demo |
| `FLYWAY_BASELINE_ON_MIGRATE` | `true` | Adopta bases preexistentes como baseline V1 |
| `JWT_SECRET` | valor de desarrollo | Secreto HMAC, **mínimo 32 caracteres** (generar con `openssl rand -base64 48`) |
| `JWT_EXPIRATION_MS` | `28800000` (8 h) | Vigencia del token |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:4200` | Orígenes permitidos (separados por coma) |
| `RENIEC_API_URL` | `https://api.decolecta.com/v1/reniec/dni` | Endpoint de consulta DNI |
| `RENIEC_API_TOKEN` | vacío | Token de decolecta (sin él, la consulta DNI responde 502) |
| `MANAGEMENT_ENDPOINTS` | `health` | Endpoints de Actuator expuestos |

`env.example` (raíz) es la plantilla para Docker Compose (copiar a `.env`).

### 4.3 Arrancar el backend

```bash
cd backend
export JAVA_HOME=/ruta/a/jdk-21            # Windows: set JAVA_HOME=C:\...\jdk-21
export DB_USER=root DB_PASS=tuclave        # según tu MySQL
export JWT_SECRET=una-frase-secreta-de-al-menos-32-caracteres
# opcional: export RENIEC_API_TOKEN=...   # habilita consulta DNI
# opcional: export FLYWAY_LOCATIONS=classpath:db/migration,classpath:db/seed  # datos demo
./mvnw spring-boot:run                     # Windows: mvnw.cmd spring-boot:run
```

Salida esperada en log:
- `Flyway ... Successfully applied N migrations` (o `Successfully baselined schema with version: 1`)
- `Tomcat started on port 8080`
- `Started SistemaVentasWebApplication` (app `techstore-pos`)

Verificación:
```bash
curl http://localhost:8080/actuator/health      # {"status":"UP"}
```

### 4.4 Arrancar el frontend

```bash
cd frontend
npm ci                 # o npm install
npm start              # ng serve -> http://localhost:4200
```

Abrí **http://localhost:4200**. El frontend de desarrollo usa `http://localhost:8080/api` (archivo `src/environments/environment.ts`).

### 4.5 Alternativa: Docker Compose (todo el stack)

```bash
cp env.example .env    # completá JWT_SECRET (>= 32 caracteres) y contraseñas
docker compose up --build
```

- Frontend → `http://localhost:4200` (nginx sirve la SPA y hace proxy de `/api` al backend).
- Backend → `http://localhost:8080` (healthcheck `/actuator/health`).
- MySQL 8.4 → `localhost:3306` (volumen `db_data`).
- El compose activa el **seed demo** (`FLYWAY_LOCATIONS=classpath:db/migration,classpath:db/seed`); en producción quitar ese override.

### 4.6 Usuarios semilla (solo si se cargó el seed demo)

| Correo | Clave | Rol |
|---|---|---|
| `admin@techstore.com` | `Admin123` | ADMINISTRADOR |
| `vendedor@techstore.com` | `Vendedor123` | VENDEDOR |

Si tu base ya tenía datos propios (sin seed), usá los usuarios existentes de la tabla `usuario`.
Para una instalación nueva sin seed, creá un usuario admin insertando en `usuario` un hash BCrypt
(`BCryptPasswordEncoder`) con rol `ADMINISTRADOR`.

Prueba rápida de la API:
```bash
curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"correo":"admin@techstore.com","clave":"Admin123"}'
# -> {"token":"eyJ...","tipo":"Bearer","idUsuario":1,"rol":"ADMINISTRADOR",...}
```

---

## 5. Uso del sistema

### 5.1 Roles y matriz de permisos

Definida en `SecurityConfig` (el backend es la autoridad; el frontend oculta botones/rutas para coincidir):

| Recurso / acción | ADMINISTRADOR | VENDEDOR |
|---|---|---|
| `GET` productos, categorías, clientes, métodos de pago, ventas, caja actual | ✅ | ✅ |
| `POST / PUT / DELETE` **productos** y **categorías** | ✅ | ❌ 403 |
| `POST / PUT /api/clientes` | ✅ | ✅ (alta/edición en POS) |
| `DELETE /api/clientes/{id}` | ✅ | ❌ 403 |
| Registrar venta, listar ventas, ver comprobante | ✅ | ✅ |
| Abrir caja / cerrar **su propia** caja | ✅ | ✅ |
| Cerrar caja **de otro usuario** | ✅ (administrativo) | ❌ 403 `No puede cerrar la caja de otro usuario` |
| `GET /api/caja` (historial de cierres) | todos los cierres | **solo los propios** |
| `/api/usuarios/**` (gestión de usuarios y roles) | ✅ | ❌ 403 |
| Dashboard | ✅ | ✅ |

En la UI: el VENDEDOR ve "Solo consulta" en Productos y Categorías, no ve "Eliminar" en Clientes, no ve el menú Usuarios y la ruta `/usuarios` está protegida con `roleGuard('ADMINISTRADOR')`.

### 5.2 Flujo de venta (POS)

1. **Entrar** con un usuario (`/login`). Al iniciar, el POS consulta el estado de caja (`GET /api/caja/actual`).
2. Si **no hay caja abierta**: el ticket de cobro muestra *"No hay una caja abierta. Abre tu turno para cobrar."*, un monto de apertura sugerido (100) y el botón **Abrir caja** (POST `/api/caja/abrir`). **Registrar venta** queda deshabilitado hasta abrir.
3. **Buscar producto** (F2) por código o nombre y hacer clic en la fila (o Enter) para agregar al carrito; ajustar cantidades con −/+ o quitar. Los productos agotados no se pueden agregar; si el stock está bajo mínimo se avisa con badge.
4. **Cliente** (opcional para BOLETA; **obligatorio con RUC para FACTURA**): buscador (F8), "-- Público general --", o botón **+ Nuevo** para alta rápida (DNI, nombre, teléfono).
5. **Comprobante** (BOLETA/FACTURA) y **método de pago** (Efectivo, Tarjeta, Yape, Plin, Transferencia).
6. Si es **Efectivo**, ingresar el **monto recibido** (botones rápidos: Exacto, 50, 100, 200, 500); el sistema muestra vuelto y **deshabilita el cobro si el monto no alcanza** ("faltan S/ X").
7. **Registrar venta (F9)** → `POST /api/ventas` → se genera el comprobante correlativo (B001-…/F001-…), se descuenta stock, se calcula IGV y se abre el **comprobante** en pantalla con botón **Imprimir / Guardar PDF**.
   - Impresión: formato ticket de 95 mm; con muchos ítems pagina automáticamente en A4, repite el encabezado de la tabla y mantiene las filas sin cortarse.
8. **Historial (N)**: tabla de ventas con filtro por comprobante/cliente/tipo; botón **Ver comprobante** → `GET /api/ventas/{id}` (detalle fresco) con vendedor, documento del cliente y estado. La columna **Estado** muestra Activa/Anulada (la anulación es una fase futura; el comprobante solo imprime la marca si estuviera anulada).

Atajos: **F2** buscar producto · **F8** cliente · **F9** cobrar.

### 5.3 Caja: apertura, cierre y arqueo

- **Abrir turno**: monto inicial (cambio en efectivo). Un usuario solo puede tener una caja `ABIERTO` a la vez (409 si intenta abrir otra).
- **Cobro**: el cierre suma **las ventas del turno** (`venta.id_cierre` del cierre), no por rango horario: dos cajeros con cajas abiertas a la vez no se mezclan.
- **Cerrar caja**: se ingresa el **monto real contado** y observaciones. El sistema calcula:
  - `montoEsperado = montoApertura + Σ total de las ventas del turno`
  - `diferencia = montoReal − montoEsperado` (positivo = sobrante; negativo = faltante)
  - **Desglose por método de pago** (`detalle_cierre_caja`: cantidad y monto).
- **Historial de cierres**: vendedor ve los suyos; administrador ve todos. Cada fila tiene **Ver detalle/Ocultar** con la tabla de métodos (esperado vs real) o "Sin detalle por método de pago".
- El cierre de una caja ajena responde 403 (solo su dueño o un administrador puede cerrarlo).
- Cerrar una caja ya cerrada → 409 `Esta caja ya fue cerrada`.

### 5.4 Productos

- Listado **paginado en el servidor** (`GET /api/productos/page?page=&size=&sort=&q=`), con controles Anterior/Siguiente, "Página X de Y (N productos)" y tamaño 5/10/20.
- **Buscador** (código, nombre o categoría) consulta al servidor y vuelve a la página 1.
- Formulario (solo ADMIN): código, nombre, descripción, categoría, precio de compra, precio de venta, stock, stock mínimo.
  - Validación cruzada: **precio de venta ≥ precio de compra** (mensaje en el campo).
  - El stock se fija al crear/editar; cuando existan ajustes/kardex (fase futura) las variaciones pasarán por movimientos auditados.
- Eliminar = **baja lógica** (activo=false); deja de listarse y `GET /{id}` devuelve 404. Si la página queda vacía retrocede una.

### 5.5 Categorías

CRUD clásico (admin escribe; vendedor consulta). Descripción obligatoria (máx 100). No se puede eliminar una categoría con productos activos (409). No admite descripciones duplicadas (409).

### 5.6 Clientes

- Campos: tipo (DNI/RUC/CE), número, nombre, dirección, teléfono, email.
- Validaciones: DNI 8 dígitos, RUC 11 dígitos, CE 6–12 alfanuméricos; documento único (409 si existe).
- Botón **Consultar RENIEC** (DNI): autocompleta nombre con el servicio externo (requiere `RENIEC_API_TOKEN`; si falla responde 502 con el motivo).
- Vendedor puede crear/editar (necesario en POS); **solo el admin elimina** (baja lógica).
- Alta rápida desde el POS: modal con DNI, nombre y teléfono.

### 5.7 Usuarios (solo ADMINISTRADOR)

CRUD de usuarios con rol (ADMINISTRADOR/VENDEDOR), activo/inactivo y clave (en edición es opcional; se re-cifra con BCrypt si se completa). La baja es lógica. Roles disponibles: `GET /api/usuarios/roles`.

### 5.8 Dashboard

Tarjetas: ventas hoy, ventas del mes, productos, clientes, categorías y **Valor inventario (precio venta)** (= Σ stock × precio de venta).
Gráfico de **ventas de los últimos 7 días**, **Top 5 productos vendidos**, **productos con stock bajo mínimo** y **últimas ventas**.
Los indicadores de calendario (hoy/mes/gráfico) se calculan por fecha de registro de la venta.

---

## 6. Reglas de negocio

| Regla | Comportamiento | Código / mensaje |
|---|---|---|
| Venta requiere caja abierta del usuario | Se valida en `VentaService.registrar` y la venta queda vinculada al turno (`venta.id_cierre`) | **409** `Debe abrir una caja antes de registrar una venta` |
| Importe recibido suficiente | Si `importeRecibido < total` → error (rollback: no descuenta stock ni consume correlativo) | **400** `El importe recibido es insuficiente para cubrir el total de la venta` |
| Pago no efectivo sin monto | Se asume pago exacto (`importeRecibido = total`, cambio 0) | — |
| Stock suficiente con bloqueo pesimista | `findByIdForUpdate` sobre producto; válida activo y stock | **400** `Stock insuficiente para '<nombre>'. Disponible: X, Solicitado: Y` |
| Correlativo por tipo de documento | `comprobante_numero` con PESSIMISTIC_WRITE (B001/F001) | — |
| Cálculo IGV 18% incluido | `subtotal = total / 1.18` (HALF_UP, 2 decimales); `igv = total − subtotal` | — |
| FACTURA exige cliente con RUC | Cliente con documento de 11 dígitos | **400** `Para emitir FACTURA debe seleccionar un cliente con RUC (11 dígitos)` |
| Concurrencia de producto | `@Version` (optimistic locking) → conflicto | **409** `Conflicto de concurrencia: ...` |
| Cierre de caja = ventas del turno | `montoEsperado = apertura + Σ total` de las ventas con `id_cierre = cierre` | — |
| Diferencia de arqueo | `diferencia = montoReal − montoEsperado` | — |
| Propiedad del cierre | Solo el dueño del turno o un ADMIN lo cierra | **403** `No puede cerrar la caja de otro usuario` |
| Historial de caja por rol | Vendedor: solo sus cierres · Admin: todos | — |
| Unicidad | `producto.codigo`, `cliente.numero_documento` (DB + servicio), `comprobante_numero.tipo_documento` | **409** `Ya existe ...` |
| Margen comercial (UI) | Precio de venta ≥ precio de compra en el formulario de producto | error en campo |
| Baja lógica | Productos, categorías, clientes y usuarios se desactivan (`activo=false`); no se borran | 204; `GET /{id}` luego **404** |
| Matriz de roles | Ver §5.1 (el backend responde **403** aunque la UI no se use) | **403** `No tiene permisos para acceder a este recurso` |

Formato uniforme de errores de la API (`ApiExceptionHandler`):
- 400: `{"mensaje":"Hay campos con datos inválidos","errores":{"campo":"detalle"}}`
- 401: `{"mensaje":"Sesión no válida..."}` / `Correo o clave incorrectos` / `El usuario está desactivado`
- 403: `{"mensaje":"No tiene permisos para acceder a este recurso"}` (o motivo específico)
- 404: `{"mensaje":"<recurso> no encontrado"}` / `La ruta solicitada no existe`
- 409: `{"mensaje":"<conflicto>"}`

---

## 7. Base de datos y migraciones

**El esquema lo gestiona Flyway** (`backend/src/main/resources/db/migration`); Hibernate corre con `ddl-auto=validate` y solo verifica que las entidades coincidan.

| Migración | Contenido |
|---|---|
| `V1__baseline.sql` | 11 tablas de dominio: `rol`, `usuario`, `categoria`, `cliente`, `metodo_pago`, `comprobante_numero`, `producto`, `venta`, `detalle_venta`, `cierre_caja`, `detalle_cierre_caja` |
| `V2__unique_constraints.sql` | Índices únicos `cliente.numero_documento`, `producto.codigo` |
| `V3__venta_cierre_caja.sql` | `venta.id_cierre` (nullable para históricos) + FK a `cierre_caja` + índice |
| `db/seed/R__seed_demo_data.sql` | Datos demo (idempotentes, `INSERT IGNORE`): 2 roles, 2 usuarios, 5 categorías, 6 clientes, 5 métodos de pago, 5 productos, 2 correlativos, 5 ventas con 9 detalles. **Solo se aplica si `FLYWAY_LOCATIONS` incluye `classpath:db/seed`** |

- Tabla de control: `flyway_schema_history` (en tu base local ya tiene `1 baseline`, `2 unique constraints`, `3 venta cierre caja`).
- **Base existente** sin historial Flyway → se registra como *baseline V1* (`baseline-on-migrate=true`) y se aplican V2+.
- **Nunca editar una migración ya aplicada** (Flyway valida checksum y falla al arrancar). Todo cambio nuevo se agrega como `V4__descripcion.sql`, `V5__...`.
- Tests: H2 en memoria con `ddl-auto=create-drop` y `spring.flyway.enabled=false` (no dependen de MySQL).
- El antiguo `db_techstore.sql` fue reemplazado por Flyway (esquema en V1 + seed en `R__`).

**Diagrama ER**: `informe/diagramas/esquema-er.svg` / `.pdf` (generado desde la base real, leyendo `information_schema`), fuente Mermaid en `esquema-er.mmd` / `.md`. Para regenerarlo tras cambios de esquema usá herramientas clásicas (DBeaver, MySQL Workbench 8.0 CE, dbdiagram.io) o actualizá el `.mmd` a mano (la Workbench 26.x basada en Electron no incluye Reverse Engineer).

**Backup / restore**:
```bash
mysqldump -h 127.0.0.1 -u root -p --single-transaction --routines db_techstore > backup.sql
mysql -h 127.0.0.1 -u root -p db_techstore < backup.sql
```
La carpeta `backups/` (ignorada por git) guarda los respaldos locales de `mysqldump`.

---

## 8. API REST

Base: `http://localhost:8080`. Todo `/api/**` requiere `Authorization: Bearer <token>` salvo `POST /api/auth/login` y `GET /actuator/health`.

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| POST | `/api/auth/login` | público | `{correo, clave}` → token + datos del usuario |
| GET | `/actuator/health` | público | Healthcheck (`UP`) |
| GET | `/api/categorias` · `/api/productos` · `/api/clientes` · `/api/usuarios` | ambos (usuarios: admin) | Listar activos |
| GET | `/api/categorias/{id}` · `/api/productos/{id}` · `/api/clientes/{id}` · `/api/usuarios/{id}` | ambos (usuarios: admin) | Obtener uno (404 si no existe o está inactivo) |
| GET | `/api/productos/page?page=&size=&sort=&q=` | ambos | Listado paginado; `q` busca por código, nombre o categoría |
| POST | `/api/categorias` · `/api/productos` | **admin** | Crear (201) |
| PUT | `/api/categorias/{id}` · `/api/productos/{id}` | **admin** | Actualizar |
| DELETE | `/api/categorias/{id}` · `/api/productos/{id}` · `/api/clientes/{id}` | **admin** | Baja lógica (204) |
| POST / PUT | `/api/clientes` · `/api/clientes/{id}` | ambos | Crear/editar cliente |
| GET / POST / PUT / DELETE | `/api/usuarios` … `/api/usuarios/{id}` | **admin** | Gestión de usuarios |
| GET | `/api/usuarios/roles` | **admin** | Roles disponibles |
| GET | `/api/ventas` | ambos | Historial de ventas |
| GET | `/api/ventas/{id}` | ambos | Comprobante con detalle (404 `Venta no encontrada`) |
| POST | `/api/ventas` | ambos | Registrar venta (201). Requiere caja abierta (409) e importe suficiente (400) |
| GET | `/api/caja` | ambos | Historial de cierres (vendedor: solo los propios) |
| GET | `/api/caja/actual` | ambos | Estado del turno abierto del usuario (`abierta`, `cierre`, `totalVentasTurno`, `montoVentasTurno`, `montoEsperadoActual`, `desgloseMetodos`) |
| POST | `/api/caja/abrir` | ambos | `{montoApertura}` (201; 409 si ya tiene caja abierta) |
| POST | `/api/caja/{id}/cerrar` | dueño o admin | `{montoReal, observaciones}` (403 si es de otro usuario; 409 si ya cerrada) |
| GET | `/api/metodos-pago` | ambos | Catálogo de métodos activos |
| GET | `/api/dashboard` | ambos | Indicadores del dashboard |
| GET | `/api/reniec/dni?numero=<dni>` | ambos | Consulta DNI (proxy decolecta; 502 si falta token) |

Ejemplo completo:
```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"correo":"vendedor@techstore.com","clave":"Vendedor123"}' | sed -E 's/.*"token":"([^"]+)".*/\1/')

# Abrir caja
curl -s -X POST http://localhost:8080/api/caja/abrir -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" -d '{"montoApertura":100}'

# Registrar venta (BOLETA, 1 x MOU001, efectivo con S/ 200)
curl -s -X POST http://localhost:8080/api/ventas -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"idCliente":null,"idMetodoPago":1,"tipoDocumento":"BOLETA","importeRecibido":200,"items":[{"idProducto":2,"cantidad":1}]}'

# Cerrar caja (id del cierre abierto)
curl -s -X POST http://localhost:8080/api/caja/1/cerrar -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" -d '{"montoReal":235.90,"observaciones":"cierre"}'
```
Curl de verificación que **debe dar 403** para un vendedor: `POST /api/categorias`, `POST/PUT/DELETE /api/productos`, `DELETE /api/clientes/{id}`, `POST /api/caja/{id}/cerrar` ajeno, `/api/usuarios/**`.

---

## 9. Pruebas y calidad

```bash
# Backend (H2 en memoria, no toca tu MySQL) — 106 tests
cd backend && ./mvnw test

# Frontend — 32 tests (Vitest)
cd frontend && npm test
npm run lint      # ESLint 10 + angular-eslint 22 (TS + plantillas + accesibilidad)
npm run build     # build de producción (valida plantillas AOT)
npm run format    # Prettier (opt-in)
```

Cobertura backend (`backend/src/test/java`): `@DataJpaTest` de acceso a datos (insertar, actualizar, eliminar, listar) para Producto/Categoría/Cliente/Usuario; integración CRUD con JWT (`*CrudIntegrationTest`); seguridad y matriz de roles (`SecurityIntegrationTest`: 401 sin token/inválido/desactivado, 403 vendedor en usuarios/catálogo/eliminar cliente, 403 cerrar caja ajena, 200 lectura permitida); ventas/caja/dashboard (`VentaIntegrationTest`: correlativos, stock, IGV, 409 sin caja, 400 importe insuficiente, FACTURA sin RUC; `CajaYDashboardIntegrationTest`: ciclo abrir-vender-cerrar, desglose, aislamiento por turno, cierre ajeno 403, historial por rol); manejo de errores (`ApiExceptionHandlerTest`); migraciones (`MigrationFilesTest` guarda V1/seed).

Cobertura frontend (`frontend/src/app/**/*.spec.ts`): `AuthService` (expiración/roles), `authInterceptor` (Bearer, 401/403), `CrudService` (verbos/URLs), `roleGuard`, modal de confirmación y `VentasComponent` (POS: aviso de caja cerrada, cobro bloqueado por efectivo insuficiente, apertura de caja desde el ticket).

**CI** (`.github/workflows/ci.yml`): en push a `main` y pull requests corre `./mvnw -B verify` (backend) y en el frontend `npm ci` → `npm test` → `npm run lint` → `npm run build`.

---

## 10. Despliegue y producción

Checklist antes de exponer el sistema:

1. **Secretos por entorno** (nunca en el repo): `DB_USER/DB_PASS`, `JWT_SECRET` (≥32 caracteres), `RENIEC_API_TOKEN`, `CORS_ALLOWED_ORIGINS` con tu dominio real.
2. **Base de datos**: usuario dedicado con permisos solo sobre `db_techstore`; `JPA_DDL_AUTO=validate`; `FLYWAY_LOCATIONS=classpath:db/migration` (**sin** `classpath:db/seed` para no cargar datos demo/credenciales de ejemplo).
3. **Backups programados** de MySQL + prueba de restauración (Flyway no hace rollback).
4. **HTTPS** delante (proxy inverso terminando TLS) y `CORS_ALLOWED_ORIGINS` = URL pública del frontend.
5. **Docker Compose** (alternativa): `docker compose up --build` levanta MySQL 8.4 + backend + nginx con proxy `/api` (ver `docker-compose.yml`, `backend/Dockerfile`, `frontend/Dockerfile`, `frontend/nginx.conf`).
6. **CI**: el pipeline de GitHub Actions ejecuta tests + lint + build; requiere `package-lock.json` actualizado (`npm ci`).
7. **Observabilidad**: `/actuator/health` expuesto (healthcheck de Docker); logs en consola con `spring.application.name=techstore-pos`.
8. **Limitaciones conocidas a considerar**: el token JWT vive en `localStorage` sin refresh token (sesiones de 8 h); no hay anulación de ventas ni kardex todavía; no hay facturación electrónica SUNAT.

---

## 11. Solución de problemas

| Síntoma | Causa probable | Solución |
|---|---|---|
| `Port 8080 was already in use` / `Port 4200 is already in use` | Proceso previo vivo | Cerrar el proceso (Windows: `netstat -ano | findstr :8080` y `taskkill /PID <pid> /F`) o cambiar `SERVER_PORT` / `ng serve --port` |
| `Access denied for user 'root'@'localhost'` | `DB_PASS` no coincide | Exportar `DB_USER`/`DB_PASS` reales; en Windows el servicio puede ser `MySQL97` |
| `Flyway ... Validate failed: checksum mismatch` | Se editó una migración ya aplicada | No editar migraciones aplicadas; crear una nueva `V4__...`; en desarrollo recrear la base |
| `Found non-empty schema without schema history` | Base existente y `baseline-on-migrate` desactivado | Dejar `FLYWAY_BASELINE_ON_MIGRATE=true` (default) |
| `Schema-validation: missing column/table` | Entidades no coinciden con el esquema | Revisar la migración pendiente; nunca `ddl-auto=update` en producción |
| 401 en todas las llamadas | Token vencido (8 h), usuario desactivado o header mal armado | Volver a loguearse (`POST /api/auth/login`); el interceptor limpia la sesión ante 401 |
| 403 en acciones de admin | Usuario VENDEDOR | Usar un usuario ADMINISTRADOR (ver §5.1) |
| `Debe abrir una caja antes de registrar una venta` (409) | POS sin turno abierto | Abrir caja desde el ticket del POS o `POST /api/caja/abrir` |
| `El importe recibido es insuficiente...` (400) | Efectivo menor al total | Completar monto recibido; el botón "Registrar venta" se habilita al alcanzar el total |
| `Stock insuficiente para '<producto>'` (400) | Stock menor a la cantidad | Reducir cantidad o reponer stock (editar producto como admin) |
| `Para emitir FACTURA debe seleccionar un cliente con RUC (11 dígitos)` (400) | Cliente sin RUC o ausente | Seleccionar/crear cliente con RUC en el POS |
| `RENIEC rechazó la consulta...` (502) | Falta `RENIEC_API_TOKEN` o token inválido | Configurar el token de decolecta; el resto del sistema funciona sin él |
| `ng serve` muere por memoria (`JavaScript heap out of memory` / exit 127/134) | Máquina con memoria/commit justos | No correr procesos `node` pesados mientras `ng serve` arranca; usar `NODE_OPTIONS=--max-old-space-size=4096`; cerrar procesos java/mysql innecesarios |
| `The paging file is too small` al arrancar backend | JVM pide más memoria que la disponible | Arrancar con `JAVA_TOOL_OPTIONS="-Xms64m -Xmx256m -XX:MaxMetaspaceSize=192m"` |
| Comprobante impreso sale cortado o con botones | Vista previa antes del ajuste de impresión | Recargar con `Ctrl+F5`; el CSS `@media print` imprime solo el ticket de 95 mm y pagina automáticamente |
| `La ruta solicitada no existe` (404) | Endpoint inexistente o método incorrecto | Revisar §8 |

---

## 12. Glosario y referencias

- **POS**: punto de venta. **IGV**: impuesto (18%, incluido en el precio). **Arqueo**: conteo físico de caja al cerrar turno. **Kardex**: historial de movimientos de inventario (fase futura). **Correlativo**: numeración de comprobantes (B001-00000001…).
- **README.md** — arranque rápido, comandos y variables.
- **informe/** — `datos/resumen.md` + CSV de métricas; `diagramas/esquema-er.*` (ER).
- **docs/MANUAL.md** — este manual.
- Usuarios semilla y credenciales de ejemplo: ver §4.6.
