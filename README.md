# TechStore POS – Spring Boot 4.2.0 (REST API + JWT) + Angular 22

**Proyecto:** `TechStore-POS_Spring+Angular` · punto de venta full-stack (POS, caja, inventario y comprobantes).

![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-6DB33F) ![Angular](https://img.shields.io/badge/Angular-22-DD0031) ![Java](https://img.shields.io/badge/Java-21-007396) ![MySQL](https://img.shields.io/badge/MySQL-9.7-4479A1) ![Flyway](https://img.shields.io/badge/Flyway-12-CC0200) ![Tests](https://img.shields.io/badge/tests-106%20backend%20%C2%B7%2032%20UI-blue)

```
backend/    Spring Boot 4.2.0 · Java 21 · MySQL · Flyway   (API REST pura, sin Thymeleaf)
frontend/   Angular 22 (standalone) + Vitest 5
backend/src/main/resources/db/migration/   Esquema versionado con Flyway (V1__baseline.sql, V2__unique_constraints.sql, V3__venta_cierre_caja.sql)
backend/src/main/resources/db/seed/        Datos demo opt-in (R__seed_demo_data.sql, claves BCrypt)
docker-compose.yml · env.example           Stack completo: MySQL + backend + frontend
backend/Dockerfile · frontend/Dockerfile   Imágenes de cada capa (nginx proxea /api en el frontend)
.github/workflows/ci.yml                   CI: mvnw verify + tests y build de Angular
```

## 1. Cómo ejecutar

### Docker Compose (stack completo: MySQL + backend + frontend)

```bash
cp env.example .env    # completa JWT_SECRET (mín. 32 caracteres) y las contraseñas
docker compose up --build
```

* Frontend: `http://localhost:4200` (nginx reverse-proxea `/api` hacia el backend)
* API: `http://localhost:8080` · Healthcheck: `http://localhost:8080/actuator/health`
* MySQL: `localhost:3306`
* El compose carga el seed de demostración (`FLYWAY_LOCATIONS=classpath:db/migration,classpath:db/seed`); en producción quita ese override para aplicar solo el esquema.

### Local sin Docker

**Backend** (puerto 8080; MySQL configurable por variables de entorno):

```bash
cd backend
./mvnw spring-boot:run
```

Variables de entorno soportadas (valores por defecto para desarrollo local):

| Variable | Defecto | Descripción |
|---|---|---|
| `SERVER_PORT` | `8080` | Puerto del API REST |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `3306` / `db_techstore` | Conexión MySQL |
| `DB_USER` / `DB_PASS` | `root` / `123456` | Credenciales MySQL |
| `JWT_SECRET` | (valor de desarrollo) | Secreto HMAC para JWT (mín. 32 caracteres; cámbialo en producción) |
| `JWT_EXPIRATION_MS` | `28800000` (8 h) | Vigencia del token |
| `RENIEC_API_TOKEN` | (vacío) | Token de api.decolecta.com para consultar DNI (RENIEC) |
| `RENIEC_API_URL` | `https://api.decolecta.com/v1/reniec/dni` | Endpoint del servicio RENIEC |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:4200` | Orígenes permitidos (separados por coma) |
| `JPA_DDL_AUTO` | `validate` | El esquema lo gestiona Flyway; `update` solo para desarrollo local sin Flyway |
| `FLYWAY_ENABLED` | `true` | Activa las migraciones (los tests usan H2 con `false`) |
| `FLYWAY_LOCATIONS` | `classpath:db/migration` | Agrega `classpath:db/seed` para cargar los datos de demostración |
| `FLYWAY_BASELINE_ON_MIGRATE` | `true` | Una BD existente sin historial Flyway se registra como baseline V1 |
| `MANAGEMENT_ENDPOINTS` | `health` | Endpoints de Actuator expuestos |

**Base de datos (Flyway):** el esquema se versiona en `backend/src/main/resources/db/migration` (`V1__baseline.sql`). Los datos de demostración viven en `backend/src/main/resources/db/seed/R__seed_demo_data.sql` y solo se aplican si `FLYWAY_LOCATIONS` incluye `classpath:db/seed`. En bases creadas antes de Flyway, `baseline-on-migrate=true` registra el baseline V1 sin re-ejecutarlo. Todo cambio de esquema nuevo se agrega como `V2__...`, `V3__...` (nunca editar una migración ya aplicada).

**Frontend** (puerto 4200):

```bash
cd frontend
npm install
npm start
```

Abre `http://localhost:4200`. Usuarios semilla (contraseñas cifradas con `BCryptPasswordEncoder` en la BD):

| Correo | Contraseña | Rol |
|---|---|---|
| `admin@techstore.com` | `Admin123` | ADMINISTRADOR |
| `vendedor@techstore.com` | `Vendedor123` | VENDEDOR |

> Los usuarios semilla requieren el seed de demostración (`db/seed`). El stack Docker ya lo carga; para desarrollo local sin Docker, aplica el seed la primera vez con `FLYWAY_LOCATIONS=classpath:db/migration,classpath:db/seed ./mvnw spring-boot:run` (luego puedes arrancar normal: los datos ya quedaron en la BD) o crea los usuarios a mano.

## 2. Arquitectura del backend

Capas limpias `RestController -> I*Service -> *Repository`, inyección por constructor (`@RequiredArgsConstructor`, cero `@Autowired`), DTOs de petición (`dto/*Request`) y de respuesta (`dto/response/*Response`) que nunca exponen entidades JPA ni la clave del usuario, y excepciones de dominio (`ResourceNotFoundException`, `BusinessConflictException`, `BadRequestException`) centralizadas en `ApiExceptionHandler` con JSON uniforme `{mensaje, errores?}`.

**Seguridad (`Spring Security` + JWT):**

| Requisito | Dónde está |
|---|---|
| Login REST con usuario/password en BD | `POST /api/auth/login` (`AuthRestController`, `AuthService`) |
| Password cifrado con `BCryptPasswordEncoder` | `SecurityConfig.passwordEncoder()` + `R__seed_demo_data.sql` (hashes `$2a$10$...`) |
| `UserDetailsService` real contra BD (usuarios activos) | `security/CustomUserDetailsService` (+ `UsuarioPrincipal`) |
| Validación de vigencia y usuario activo en cada petición | `security/JwtAuthFilter` (recarga el usuario y valida `JwtService.isTokenValid`) |
| Autorización por roles | `/api/usuarios/**` → `hasRole("ADMINISTRADOR")`; `/api/auth/**` público; resto `/api/**` autenticado |
| Errores JSON 401/403 | `security/RestAuthenticationEntryPoint`, `security/RestAccessDeniedHandler` |
| CORS centralizado para Angular | `SecurityConfig.corsConfigurationSource` |

## 3. API REST (todo `/api/**` excepto login requiere `Authorization: Bearer <token>`)

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/auth/login` | `{correo, clave}` → token JWT + datos del usuario |
| GET | `/api/categorias` · `/api/productos` · `/api/clientes` · `/api/usuarios` | Listar activos |
| GET | `.../{id}` | Obtener uno (404 si no existe) |
| GET | `/api/productos/page` | Listado paginado (`?page=&size=&sort=`); `?q=` filtra por código, nombre o categoría |
| POST | `...` | Crear (201) |
| PUT | `.../{id}` | Actualizar |
| DELETE | `.../{id}` | Eliminar lógico (204): `activo = false` |
| GET | `/api/reniec/dni?numero=<dni>` | Consulta DNI en RENIEC (autocompletar clientes) |
| GET | `/api/dashboard`, `/api/ventas`, `/api/caja/actual`, `/api/metodos-pago` | Módulos POS |

Códigos de error: `400` validación · `401` no autenticado · `403` sin rol · `404` no existe · `409` duplicado/conflicto.

## 4. Pruebas

```bash
cd backend
./mvnw test          # JUnit 5 + H2 en memoria (no toca tu MySQL)

cd ../frontend
npm test             # Vitest 5 + jsdom (una sola ejecución, sin Chrome)
npm run lint         # ESLint (angular-eslint 22) sobre TypeScript y plantillas
npm run build        # Verificación de compilación Angular
npm run format       # Formatea el frontend con Prettier (.prettierrc)
```

La misma verificación corre en GitHub Actions (`.github/workflows/ci.yml`) en cada push a `main` y pull request.

Cobertura backend: `@DataJpaTest` de acceso a datos (**insertar, actualizar, eliminar y listar**) para `Producto`, `Categoria`, `Cliente` y `Usuario` (incluye baja lógica), tests de login (`AuthServiceTest`, `AuthRestControllerTest`), integración CRUD completa con JWT (`*CrudIntegrationTest`), seguridad y roles (`SecurityIntegrationTest`), ventas/caja/dashboard y manejo de errores (`ApiExceptionHandlerTest`).

Cobertura frontend: `AuthService` (expiración/roles), `authInterceptor` (Bearer, 401/403), `CrudService` (verbos/URLs), `roleGuard`, modal de confirmación y `VentasComponent` (POS: aviso de caja cerrada, cobro bloqueado por efectivo insuficiente, apertura de caja desde el ticket).

## 5. Frontend Angular 22

* Standalone con `provideHttpClient(withInterceptors([authInterceptor]))`, rutas lazy y guards (`authGuard`, `loginGuard`, `roleGuard('ADMINISTRADOR')` para `/usuarios`).
* `AuthService` decodifica el JWT (`exp`) y limpia sesiones vencidas; menú oculta *Usuarios* para no administradores.
* El interceptor adjunta `Authorization: Bearer` solo al API, cierra sesión en `401` y **no** desloguea en `403`.
* Eliminaciones con modal de confirmación propio (`shared/confirm-modal`) en lugar de `window.confirm`; los modales se cierran con `Esc`.
* POS consciente de caja: si no hay turno abierto, el ticket muestra el aviso y permite abrir la caja; "Registrar venta" se deshabilita sin caja abierta o con efectivo insuficiente (el backend responde 409/400 como red de seguridad).
* Roles en la UI: el VENDEDOR consulta productos/categorías y no elimina clientes; el ADMINISTRADOR ve todas las acciones.
* URL del backend: `frontend/src/environments/environment.ts` (desarrollo, `http://localhost:8080/api`) y `environment.production.ts` (`/api` relativo, proxeado por nginx); `angular.json` los intercambia con `fileReplacements` en la configuración `production`.
