# CampusTech Hub

Plataforma web para la **administración, publicación e inscripción de talleres prácticos y mentorías técnicas** dentro de un entorno académico.

Proyecto del curso Full Stack de **Campuslands**.
**Trainer:** Cristian Díaz

---

## Tabla de contenido

1. [Integrantes y ramas](#1-integrantes-y-ramas)
2. [Arquitectura del sistema](#2-arquitectura-del-sistema)
3. [Tecnologías](#3-tecnologías)
4. [Estructura del repositorio](#4-estructura-del-repositorio)
5. [Cómo ejecutar el proyecto](#5-cómo-ejecutar-el-proyecto)
6. [Credenciales del administrador inicial](#6-credenciales-del-administrador-inicial)
7. [Documentación de la API (Swagger)](#7-documentación-de-la-api-swagger)
8. [Endpoints principales](#8-endpoints-principales)
9. [Seguridad: JWT, roles y CORS](#9-seguridad-jwt-roles-y-cors)
10. [Manejo global de errores](#10-manejo-global-de-errores)
11. [Base de datos y JPA](#11-base-de-datos-y-jpa)
12. [Reglas de negocio](#12-reglas-de-negocio)
13. [Frontend](#13-frontend)
14. [Control de versiones](#14-control-de-versiones)

---

## 1. Integrantes y ramas

| Integrante | Rama en GitHub | Responsabilidades principales |
|---|---|---|
| Juan Sebastián Sierra Alarcón | `dev-Sebastian` | Módulo de talleres (workshops). Seguridad: reglas de acceso por rol, respuestas 401/403 en JSON, manejadores de errores 400/401/403/500, CORS, `UserDetailsService`, `AuthenticationProvider` y `AuthenticationManager`. |
| Yuritza Juliana Rojas Mantilla | `dev-Yuritza` | Módulo de inscripciones (enrollments) y manejo global de excepciones. |
| Miguel Ángel Fonceca Rojas | `dev-Angel` | Módulo de usuarios y administrador inicial (`DataInitializer`). Autenticación JWT: login, generación del token y filtro JWT. |

La rama principal es `main`. Cada integrante trabajó en su propia rama y los cambios se integraron mediante **Pull Requests**.

---

## 2. Arquitectura del sistema

Aplicación **full stack desacoplada**, con arquitectura **cliente-servidor**:

```
┌──────────────────────────┐        HTTP + JSON         ┌──────────────────────────┐        JPA         ┌──────────────┐
│        FRONTEND          │  ───────────────────────▶  │         BACKEND          │  ───────────────▶  │  PostgreSQL  │
│  HTML + CSS + JS (fetch) │  Authorization: Bearer JWT │   API REST Spring Boot   │                    │              │
│  http://localhost:5500   │  ◀───────────────────────  │   http://localhost:8081  │  ◀───────────────  │              │
└──────────────────────────┘                            └──────────────────────────┘                    └──────────────┘
```

- **Backend:** API REST en Spring Boot. Contiene la lógica de negocio, la persistencia con JPA, el control de acceso por roles con JWT y la documentación interactiva con Swagger.
- **Frontend:** páginas estáticas en HTML, CSS y JavaScript puro. Consume la API con `fetch`, guarda el token en `localStorage` y respeta las políticas CORS configuradas en el backend.
- **Base de datos:** PostgreSQL. Las tablas las genera JPA/Hibernate a partir de las entidades.

### Capas del backend

El backend sigue una separación estricta de responsabilidades por paquetes (`cp.campus.campusTechHub`):

| Paquete | Responsabilidad |
|---|---|
| `config` | Clases `@Configuration` con los `@Bean`: seguridad, CORS, BCrypt, OpenAPI, claves JWT y creación del administrador inicial. |
| `controller` | Controladores REST. Reciben y devuelven **solo DTOs**. |
| `dto` | Objetos de entrada y salida, definidos como `record` de Java 21 y con anotaciones de validación. |
| `entity` | Entidades JPA (`User`, `Workshop`, `Enrollment`) y enums (`Role`, `WorkshopStatus`, `EnrollmentStatus`). |
| `exceptions` | Excepciones de negocio y el manejador global `@RestControllerAdvice`. |
| `repository` | Interfaces que extienden `JpaRepository`. |
| `security` | Filtro JWT, `UserDetailsService`, manejadores de 401/403 y utilidades de autenticación. |
| `service` | Lógica de negocio y transacciones (`@Transactional`). |

**Inyección de dependencias:** todas las dependencias se inyectan **por constructor**. No se usa `@Autowired` sobre atributos.

### Beans declarados explícitamente

| Bean | Clase |
|---|---|
| `PasswordEncoder` (`BCryptPasswordEncoder`) | `config/PasswordConfig` |
| `AuthenticationProvider` y `AuthenticationManager` | `config/SecurityConfig` |
| `SecurityFilterChain` | `config/SecurityConfig` |
| `CorsConfigurationSource` | `config/CorsConfig` |
| `OpenAPI` (personalización de Swagger) | `config/OpenApiConfig` |
| `JwtEncoder`, `JwtDecoder` y clave secreta | `config/JwtKeyConfig` |
| `CommandLineRunner` (crea el administrador inicial) | `config/DataInitializer` |

---

## 3. Tecnologías

**Backend**
- Java 21
- Spring Boot 4.2.0 (Spring Web MVC, Spring Data JPA, Bean Validation)
- Spring Security + JWT (`spring-security-oauth2-jose`, firma HS256)
- SpringDoc OpenAPI 3.2.1 (Swagger UI)
- Lombok
- Gradle

**Base de datos**
- PostgreSQL

**Frontend**
- HTML5, CSS3 y JavaScript ES6+ (sin frameworks, con `fetch`)

**Control de versiones**
- Git y GitHub

---

## 4. Estructura del repositorio

```
CampusTechHub/
├── security_template/               # Proyecto Spring Boot (Gradle)
│   ├── src/main/java/cp/campus/campusTechHub/
│   │   ├── config/
│   │   ├── controller/
│   │   ├── dto/
│   │   ├── entity/
│   │   ├── exceptions/
│   │   ├── repository/
│   │   ├── security/
│   │   └── service/
│   ├── src/main/resources/
│   │   ├── application.properties          # Configuración (lee variables de entorno)
│   │   └── application-example.properties  # Plantilla de configuración
│   ├── .env.example                 # Plantilla de variables de entorno
│   └── build.gradle
├── front_template/                  # Cliente web estático
│   ├── index.html
│   ├── styles.css
│   └── app.js
├── docs/                            # Diagrama entidad-relación
└── README.md
```

---

## 5. Cómo ejecutar el proyecto

### Requisitos previos

- **Java 21**
- **PostgreSQL** (cualquier versión reciente)
- Un servidor de archivos estáticos para el frontend: la extensión **Live Server** de VS Code, o **Python 3**.
- No hace falta instalar Gradle: el proyecto incluye el *wrapper* (`gradlew`).

### Paso 1: Crear la base de datos

Con PostgreSQL encendido, crea la base de datos vacía. Por ejemplo, desde `psql` o pgAdmin:

```sql
CREATE DATABASE campustechhub_db;
```

No hay que crear tablas: Hibernate las crea solas al arrancar (`spring.jpa.hibernate.ddl-auto=update`).

### Paso 2: Configurar las variables de entorno

Las credenciales **no** están escritas en el código. El backend las lee desde un archivo `.env`, que **no se sube a GitHub** porque está en el `.gitignore`.

1. Entra a la carpeta `security_template/`.
2. Copia `.env.example` con el nombre `.env`.
3. Completa los valores:

```properties
DB_URL=jdbc:postgresql://localhost:5432/campustechhub_db
DB_USER=postgres
DB_PASSWORD=tu_contraseña_de_postgres
JWT_SECRET_BASE64=clave_generada_en_el_paso_siguiente
TIME_EXPIRATION=3600
ADMIN_EMAIL=admin@campustechhub.com
ADMIN_PASSWORD=Admin12345
```

| Variable | Qué es |
|---|---|
| `DB_URL` | Dirección de la base de datos. Cambia el puerto si tu PostgreSQL no usa el 5432. |
| `DB_USER` / `DB_PASSWORD` | Usuario y contraseña de PostgreSQL. |
| `JWT_SECRET_BASE64` | Clave secreta con la que se firman los tokens. Debe ser aleatoria, de al menos 32 bytes y en Base64. |
| `TIME_EXPIRATION` | Duración del token en segundos. Debe estar entre 1 y 3600. |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | Credenciales del administrador que se crea automáticamente al arrancar. |

**Generar `JWT_SECRET_BASE64`:**

- Windows (PowerShell):
  ```powershell
  $b = New-Object byte[] 32; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
  ```
- macOS / Linux:
  ```bash
  openssl rand -base64 32
  ```

Copia el texto que imprime el comando y pégalo como valor de `JWT_SECRET_BASE64`.

### Paso 3: Ejecutar el backend

Desde la carpeta `security_template/`:

- Windows:
  ```bash
  gradlew.bat bootRun
  ```
- macOS / Linux:
  ```bash
  ./gradlew bootRun
  ```

También se puede ejecutar la clase `CampusTechHubApplication` desde IntelliJ IDEA. En ese caso, el directorio de trabajo debe ser la carpeta `security_template/`, porque ahí se busca el archivo `.env`.

El backend queda disponible en **http://localhost:8081**. Al arrancar por primera vez, crea automáticamente el usuario administrador.

### Paso 4: Abrir el frontend

El frontend **debe servirse desde el puerto 5500** (o 3000). Esos son los orígenes permitidos por la configuración CORS del backend.

- **Opción A, Live Server (VS Code):** abre la carpeta `front_template/`, clic derecho sobre `index.html` → **Open with Live Server**.
- **Opción B, Python:** desde la carpeta `front_template/`:
  ```bash
  python -m http.server 5500
  ```
  y abre **http://localhost:5500** en el navegador.

> ⚠️ No abras `index.html` con doble clic ni con el navegador integrado de IntelliJ (puerto 63342): el navegador bloquearía las peticiones por CORS.

---

## 6. Credenciales del administrador inicial

El administrador se crea automáticamente al arrancar el backend, con los valores de `ADMIN_EMAIL` y `ADMIN_PASSWORD` del `.env`. Si se usan los valores del ejemplo:

| Campo | Valor |
|---|---|
| Correo | `admin@campustechhub.com` |
| Contraseña | `Admin12345` |
| Rol | `ADMIN` |

Solo se crea si todavía no existe ningún administrador en la base de datos (`DataInitializer`, un `CommandLineRunner`).

**No existe registro público.** Los demás usuarios (USER o ADMIN) se crean **desde dentro de la aplicación** por un administrador autenticado: en el frontend, desde el módulo **Usuarios**; en Swagger, con `POST /api/users`.

---

## 7. Documentación de la API (Swagger)

Con el backend encendido:

**👉 http://localhost:8081/swagger-ui.html**

Cómo probar los endpoints protegidos sin herramientas externas:

1. Ejecuta `POST /api/auth/login` con el correo y la contraseña del administrador.
2. Copia el valor de `token` de la respuesta.
3. Pulsa el botón **Authorize** (arriba a la derecha), pega el token y confirma.
4. Desde ese momento, Swagger envía `Authorization: Bearer <token>` en cada petición.

Cada controlador está documentado con `@Tag`, cada endpoint con `@Operation` y `@ApiResponses`, y la configuración global (`OpenApiConfig`) define el esquema de seguridad **Bearer JWT**.

---

## 8. Endpoints principales

| Método | Ruta | Acceso | Descripción | Respuestas |
|---|---|---|---|---|
| POST | `/api/auth/login` | Público | Inicia sesión y devuelve el JWT | 200, 400, 401 |
| POST | `/api/users` | ADMIN | Registra un usuario (USER o ADMIN) | 201, 400, 409 |
| GET | `/api/users` | ADMIN | Lista los usuarios | 200 |
| POST | `/api/workshops` | ADMIN | Crea un taller (estado inicial `SCHEDULED`) | 201, 400 |
| GET | `/api/workshops?status=&category=` | ADMIN, USER | Lista talleres, con filtros opcionales por estado y categoría | 200 |
| GET | `/api/workshops/{id}` | ADMIN, USER | Detalle de un taller con cupos totales y disponibles | 200, 404 |
| PUT | `/api/workshops/{id}` | ADMIN | Actualiza la información de un taller | 200, 400, 404, 409 |
| PATCH | `/api/workshops/{id}/status` | ADMIN | Cambia el estado de un taller | 200, 400, 404, 409 |
| GET | `/api/workshops/{workshopId}/enrollments` | ADMIN | Lista los inscritos activos de un taller | 200, 404 |
| POST | `/api/workshops/{workshopId}/enroll` | USER | Inscribe al usuario autenticado | 201, 404, 409 |
| DELETE | `/api/workshops/{workshopId}/enroll` | USER | Cancela la inscripción del usuario autenticado | 204, 404, 409 |
| GET | `/api/enrollments/my` | USER | Historial de inscripciones del usuario autenticado | 200 |

Todos los endpoints protegidos responden **401** sin token válido y **403** si el rol no tiene permiso.

**Ejemplo de respuesta del login:**

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresIn": 3600,
  "email": "admin@campustechhub.com",
  "name": "Administrador",
  "role": "ADMIN"
}
```

**Estados de un taller:** `SCHEDULED` (programado), `IN_PROGRESS` (en curso), `COMPLETED` (finalizado) y `CANCELLED` (cancelado).

---

## 9. Seguridad: JWT, roles y CORS

### Flujo de autenticación

1. **Login:** `AuthService` entrega el correo y la contraseña al `AuthenticationManager`. Este usa el `AuthenticationProvider` (`DaoAuthenticationProvider`), que busca el usuario con `CustomUserDetailsService` y compara la contraseña con **BCrypt**.
2. **Token:** si las credenciales son correctas, `JwtService` genera un JWT firmado con **HS256** que incluye el id del usuario (`sub`), el rol, el emisor, la audiencia y la fecha de vencimiento.
3. **Peticiones siguientes:** el frontend envía `Authorization: Bearer <token>`.
4. **Filtro JWT:** `JwtAuthenticationFilter` (hereda de `OncePerRequestFilter`) extrae el token, **valida la firma y el vencimiento**, **carga el usuario desde la base de datos** (así usa siempre el rol actual) y registra la autenticación en el `SecurityContextHolder`.
5. **Reglas de acceso:** `SecurityFilterChain` decide si la petición pasa según la ruta y el rol.

### Configuración de `SecurityFilterChain`

- **Sin estado:** CSRF desactivado (es una API REST con JWT) y `SessionCreationPolicy.STATELESS`.
- **Rutas públicas:** solo `POST /api/auth/login` y la documentación de Swagger (`/swagger-ui/**`, `/swagger-ui.html`, `/v3/api-docs/**`).
- **Resto de rutas:** protegidas, con permisos diferenciados para ADMIN y USER (ver la tabla de endpoints).
- **Rechazos en formato JSON:**
  - Sin token, o con token inválido o vencido → **401** (`JsonAuthenticationEntryPoint`).
  - Con token pero sin permiso → **403** (`JsonAccessDeniedHandler`).

  Estos rechazos ocurren antes de llegar a los controladores, por eso tienen sus propios manejadores, con el mismo formato que el resto de errores.

### CORS

Configurado en `CorsConfig` (`CorsConfigurationSource`) e integrado con `http.cors(...)`:

| Configuración | Valores permitidos |
|---|---|
| Orígenes | `http://localhost:5500`, `http://127.0.0.1:5500`, `http://localhost:3000` |
| Métodos | `GET`, `POST`, `PUT`, `PATCH`, `DELETE`, `OPTIONS` |
| Cabeceras | `Authorization`, `Content-Type` |

---

## 10. Manejo global de errores

`GlobalExceptionHandler` (`@RestControllerAdvice`) convierte cualquier error en una respuesta JSON con el mismo formato:

```json
{
  "timestamp": "2026-12-04T16:30:00",
  "status": 400,
  "error": "Datos inválidos",
  "message": "title: must not be blank, maxCapacity: must be greater than 0",
  "path": "/api/workshops"
}
```

| Excepción | Código |
|---|---|
| `MethodArgumentNotValidException` (validaciones `@NotBlank`, `@Email`, `@Positive`, `@Future`…) | 400, indicando qué campo falló |
| `ConstraintViolationException`, `IllegalArgumentException` | 400 |
| `BadCredentialsException` | 401 |
| `AccessDeniedException` | 403 |
| `ResourceNotFoundException` | 404 |
| `BusinessRuleException` (cupo lleno, inscripción duplicada, correo repetido…) | 409 |
| `PessimisticLockingFailureException` (conflicto entre peticiones simultáneas) | 409 |
| `Exception` (cualquier error no controlado) | 500, con un mensaje genérico y **sin stack trace** |

---

## 11. Base de datos y JPA

El diagrama entidad-relación está en la carpeta [`docs/`](docs/).

### Entidades

| Entidad | Tabla | Campos principales |
|---|---|---|
| `User` | `users` | `id`, `name`, `email` (único), `passwordHash` (BCrypt), `role` |
| `Workshop` | `workshops` | `id`, `title`, `description`, `mentor`, `category`, `dateTime`, `maxCapacity`, `status` |
| `Enrollment` | `enrollments` | `id`, `user_id`, `workshop_id`, `enrolledAt`, `status` |

- Llaves primarias autogeneradas con `@GeneratedValue(strategy = GenerationType.IDENTITY)`.
- Restricciones de columna: `nullable = false`, `unique = true` y `length`.
- **Relaciones:** `Enrollment` tiene dos relaciones `@ManyToOne`, una con `User` y otra con `Workshop`. Un usuario puede tener muchas inscripciones y un taller también. Son relaciones **unidireccionales** y las entidades nunca se devuelven directamente en JSON (siempre se usan DTOs), así que no hay riesgo de recursión infinita al serializar.

### Repositorios

- **Consultas derivadas por nombre:** `existsByUserIdAndWorkshopIdAndStatus`, `countByWorkshopIdAndStatus`, `findByStatus`, `findByCategoryIgnoreCase`, `findByEmail`, `existsByRole`, entre otras.
- **Consultas JPQL con `@Query`:** en `EnrollmentRepository`, las consultas de "mis inscripciones" y de "inscritos por taller" usan `JOIN FETCH` para traer la inscripción junto con su usuario y su taller **en una sola consulta**. Así se evita el problema *N+1*: una consulta extra por cada inscripción.

### Transacciones

- Los servicios usan `@Transactional(readOnly = true)` por defecto y `@Transactional` en las operaciones que escriben.
- **Inscribir** y **cancelar** usan `@Transactional(isolation = Isolation.SERIALIZABLE)`. Así, si dos usuarios intentan tomar el último cupo al mismo tiempo, solo uno lo consigue y el cupo nunca se sobrepasa.

---

## 12. Reglas de negocio

**Talleres**
- Al crearse, un taller queda en estado `SCHEDULED`.
- La capacidad máxima debe ser un entero positivo (máximo 500) y la fecha debe ser futura.
- No se puede reducir la capacidad por debajo del número de inscritos activos.
- Un taller `CANCELLED` o `COMPLETED` ya no puede cambiar de estado.
- Los cupos disponibles se calculan en tiempo real: capacidad máxima menos inscripciones activas.

**Inscripciones**
- Solo se permite inscribirse si el taller existe y está `SCHEDULED`.
- Solo si hay cupos disponibles (inscritos activos < capacidad máxima).
- Un usuario no puede tener dos inscripciones activas en el mismo taller.
- Se registra la fecha de inscripción.
- Solo se puede cancelar si el taller sigue `SCHEDULED`. Al cancelar, el cupo se libera automáticamente.

**Usuarios**
- El correo es único.
- La contraseña debe tener entre 8 y 72 bytes (72 es el máximo que admite BCrypt) y se guarda encriptada.

---

## 13. Frontend

Cliente web sin frameworks, separado en `index.html`, `styles.css` y `app.js`.

- **Inicio de sesión:** consume `POST /api/auth/login`, guarda el token y los datos del usuario en `localStorage` y muestra la vista principal. Si las credenciales fallan, muestra el mensaje que envía el backend.
- **Navegación por rol:** la barra superior muestra el nombre y el rol del usuario, y un botón para cerrar sesión (limpia `localStorage`).
  - **USER:** catálogo de talleres, con el botón **Inscribirme** habilitado solo si hay cupos y aún no está inscrito, y la sección **Mis inscripciones**, con la opción de cancelar.
  - **ADMIN:** catálogo completo, crear y editar talleres, cambiar su estado, ver los inscritos de cada taller y el módulo **Usuarios** para registrar participantes o administradores.
- **Peticiones centralizadas:** todas pasan por una sola función que envía `Content-Type: application/json` y `Authorization: Bearer <token>`.
  - **401:** cierra la sesión y pide iniciar sesión de nuevo.
  - **403:** avisa que no hay permisos.
  - **400 / 409:** muestra una alerta con el `message` del servidor.
- La sesión se cierra automáticamente cuando el token vence.

---

## 14. Control de versiones

- Cada integrante trabajó en su propia rama (`dev-Sebastian`, `dev-Yuritza`, `dev-Angel`), creada a partir de `main` y publicada en GitHub.
- Los avances se integraron en `main` mediante **Pull Requests**.
- Los commits siguen la convención `feat:`, `fix:`, `refactor:`, `docs:` y `build:`.


<img width="1294" height="899" alt="image" src="https://github.com/user-attachments/assets/0d994080-fde1-4b7e-9cb8-8d5b03f22c46" />
