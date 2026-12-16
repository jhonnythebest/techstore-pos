# TechStore – Spring Boot 4.2.0 (REST API + JWT) + Angular 22

```
backend/    Spring Boot 4.2.0 · Java 21 · MySQL   (API REST pura, sin Thymeleaf)
frontend/   Angular 22 (standalone) + Vitest 5
db_techstore.sql   Script MySQL con datos semilla (claves 100% BCrypt)
```

## 1. Cómo ejecutar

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

## 2. Arquitectura del backend

Capas limpias `RestController -> I*Service -> *Repository`, inyección por constructor (`@RequiredArgsConstructor`, cero `@Autowired`), DTOs de petición (`dto/*Request`) y de respuesta (`dto/response/*Response`) que nunca exponen entidades JPA ni la clave del usuario, y excepciones de dominio (`ResourceNotFoundException`, `BusinessConflictException`, `BadRequestException`) centralizadas en `ApiExceptionHandler` con JSON uniforme `{mensaje, errores?}`.

**Seguridad (`Spring Security` + JWT):**

| Requisito | Dónde está |
|---|---|
| Login REST con usuario/password en BD | `POST /api/auth/login` (`AuthRestController`, `AuthService`) |
| Password cifrado con `BCryptPasswordEncoder` | `SecurityConfig.passwordEncoder()` + `db_techstore.sql` (hashes `$2a$10$...`) |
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
| GET | `/api/productos/page` | Listado paginado (`?page=&size=&sort=`) |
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
npm run build        # Verificación de compilación Angular
```

Cobertura backend: `@DataJpaTest` de acceso a datos (**insertar, actualizar, eliminar y listar**) para `Producto`, `Categoria`, `Cliente` y `Usuario` (incluye baja lógica), tests de login (`AuthServiceTest`, `AuthRestControllerTest`), integración CRUD completa con JWT (`*CrudIntegrationTest`), seguridad y roles (`SecurityIntegrationTest`), ventas/caja/dashboard y manejo de errores (`ApiExceptionHandlerTest`).

Cobertura frontend: `AuthService` (expiración/roles), `authInterceptor` (Bearer, 401/403), `CrudService` (verbos/URLs), `roleGuard` y modal de confirmación.

## 5. Frontend Angular 22

* Standalone con `provideHttpClient(withInterceptors([authInterceptor]))`, rutas lazy y guards (`authGuard`, `loginGuard`, `roleGuard('ADMINISTRADOR')` para `/usuarios`).
* `AuthService` decodifica el JWT (`exp`) y limpia sesiones vencidas; menú oculta *Usuarios* para no administradores.
* El interceptor adjunta `Authorization: Bearer` solo al API, cierra sesión en `401` y **no** desloguea en `403`.
* Eliminaciones con modal de confirmación propio (`shared/confirm-modal`) en lugar de `window.confirm`.
* URL del backend: `frontend/src/app/core/api.config.ts`.
