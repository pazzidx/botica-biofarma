# 💊 Botica Biofarma — Sistema de Gestión de Inventario y Ventas

[![CI - Botica Biofarma](https://github.com/pazzidx/botica-biofarma/actions/workflows/ci.yml/badge.svg)](https://github.com/pazzidx/botica-biofarma/actions/workflows/ci.yml)
![Java 17](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-6DB33F?logo=springboot&logoColor=white)
![React](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=black)
![Vite](https://img.shields.io/badge/Vite-8-646CFF?logo=vite&logoColor=white)
![SQL Server](https://img.shields.io/badge/SQL%20Server-2022-CC2927?logo=microsoftsqlserver&logoColor=white)
![Docker Compose](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)
![k6](https://img.shields.io/badge/Load%20testing-k6-7D64FF?logo=k6&logoColor=white)

Sistema web integral de **gestión de inventario y punto de venta** para la botica farmacéutica **Botica Biofarma**. Centraliza el control de medicamentos por lotes, las alertas de stock y vencimiento, la atención en mostrador con descuento automático de stock **FEFO** y el cierre diario de ventas con trazabilidad por trabajadora y turno.

## Funcionalidades principales

- **Usuarios y seguridad**
  - Registro y administración de cuentas con roles `ADMINISTRADORA` y `TRABAJADORA`.
  - Contraseñas cifradas con **BCrypt** y sesiones sin estado mediante **JWT**.
  - Restricción de visibilidad del historial de ventas: una `TRABAJADORA` solo consulta las ventas de su turno activo; la `ADMINISTRADORA` tiene visibilidad global.
- **Catálogo e inventario**
  - CRUD de medicamentos: nombre comercial, principio activo, presentación, laboratorio, precio, stock mínimo e indicador `requiereReceta`.
  - Búsqueda instantánea por nombre, principio activo o código, con stock disponible en tiempo real.
  - Registro de ingresos de mercadería por **lote y fecha de vencimiento**, comparando cantidad esperada vs. recibida y registrando faltantes.
  - Alertas de **stock mínimo**, lotes próximos a vencer y lotes vencidos.
- **Ventas y comprobantes**
  - Punto de venta multiproducto con cálculo automático de subtotales y total.
  - Descuento de stock **FEFO (First Expired, First Out)** dentro de una transacción atómica; impide vender stock insuficiente o vencido.
  - Ticket interno formateado para impresión térmica (58 mm / 80 mm).
  - Registro obligatorio de la **receta médica retenida** cuando la venta incluye medicamentos que la requieren.
- **Supervisión y reportes**
  - Trazabilidad automática de la trabajadora y el turno desde el token JWT (sin selección manual en el frontend).
  - Reportes diarios consolidados: total vendido, desglose por trabajadora/turno, productos más vendidos, ingresos con faltantes y estado valorizado del inventario (exclusivo `ADMINISTRADORA`).

---

## 1. Arquitectura y Stack Tecnológico

| Capa | Tecnología |
|---|---|
| **Backend** | Java 17 · Spring Boot 4.2.0 · Spring Security 7 · JWT (HMAC-SHA256) · Spring Data JPA / Hibernate 7 · Bean Validation · Maven (wrapper `mvnw`) |
| **Arquitectura backend** | Clean Architecture / Hexagonal en 4 capas: `domain`, `application`, `infrastructure` y `presentation` |
| **Base de datos** | Microsoft SQL Server 2022 (`DB_BoticaBiofarma`) |
| **Frontend** | React 19 · Vite 8 · React Router 7 · Axios · Lucide React · Oxlint |
| **Servido del frontend** | Build multi-stage con Node 20 y **Nginx** como servidor estático y proxy inverso `/api/` |
| **Observabilidad / API docs** | Spring Boot Actuator (`/actuator/health`) y Swagger UI / OpenAPI (`/swagger-ui/index.html`, `/v3/api-docs`) |
| **Contenedores** | Docker Compose con 4 servicios: SQL Server, inicialización SQL, backend y frontend |
| **Pruebas** | JUnit 5 + Spring Boot Test + H2 en memoria (backend) · `node --test` (frontend) · GitHub Actions (CI) · **k6** para carga |

### Flujo de una petición

```
Navegador ──► http://localhost/            (nginx, puerto 80)
                 │
                 ├── /            → bundle React (SPA, fallback a index.html)
                 └── /api/...     → proxy_pass http://backend:8080 (Spring Boot)
                                        └── JPA / Hibernate ──► SQL Server :1433
```

El frontend se sirve **same-origin**: Axios usa rutas relativas `/api/v1/...`, Nginx las reenvía al backend conservando el prefijo y así se evita CORS en producción.

### Módulos REST

Los controladores del backend se agrupan bajo `/api/v1`:

| Módulo | Prefijo |
|---|---|
| Autenticación | `/api/v1/auth` |
| Usuarios (solo `ADMINISTRADORA`) | `/api/v1/usuarios` |
| Medicamentos y disponibilidad | `/api/v1/medicamentos` |
| Ventas, historial y tickets | `/api/v1/ventas` |
| Ingresos de mercadería | `/api/v1/inventario/ingresos` · `/api/v1/ingresos` |
| Lotes y sugerencia FEFO | `/api/v1/lotes` |
| Alertas de inventario | `/api/v1/inventario/alertas` |
| Reportes consolidados (solo `ADMINISTRADORA`) | `/api/v1/reportes` |

El detalle de cada operación está documentado en **Swagger UI**.

---

## 2. Estructura del Repositorio

> Nota: los scripts de base de datos viven en `database/`; **no existe** una carpeta `sqlserver/` en el repositorio.

```text
botica-biofarma/
├── backend/
│   ├── src/main/java/com/biofarma/inventario/
│   │   ├── domain/            # Modelos, puertos de repositorio y excepciones de negocio
│   │   ├── application/       # Casos de uso, DTOs y mappers
│   │   ├── infrastructure/    # Persistencia JPA, seguridad JWT, configuración e inicialización
│   │   └── presentation/      # Controladores REST y manejo global de errores
│   ├── src/test/              # Pruebas JUnit 5 con H2 en memoria
│   ├── Dockerfile             # Build multi-stage: Maven (JDK 17) → JRE 17 Alpine
│   ├── pom.xml
│   └── mvnw / mvnw.cmd        # Maven Wrapper (no requiere Maven instalado)
├── frontend/
│   ├── src/
│   │   ├── api/               # Cliente Axios, interceptores JWT y APIs por módulo
│   │   ├── components/        # UI reutilizable, rutas protegidas y ticket térmico
│   │   ├── context/           # AuthContext (sesión, rol y turno)
│   │   ├── pages/             # Vistas por épica: auth, inventario, ventas, reportes
│   │   └── utils/
│   ├── nginx.conf             # SPA + proxy inverso /api/ → backend:8080
│   ├── Dockerfile             # Build multi-stage: Node 20 → Nginx Alpine
│   └── package.json
├── database/
│   └── 01_db_boticabiofarma_completa.sql   # Esquema + datos iniciales (Roles, Usuarios, Productos, Lotes, Ingresos, Ventas, DetalleVentas)
├── k6/
│   └── biofarma-load.js       # Prueba de carga autenticada sobre disponibilidad de medicamentos
├── .github/workflows/ci.yml   # CI: pruebas Maven + build del frontend
├── docker-compose.yml         # Stack completo (SQL Server, sql-init, backend, frontend)
├── .env.example               # Plantilla de variables de entorno
└── README.md
```

---

## 3. Requisitos Previos

| Herramienta | ¿Obligatoria? | Uso |
|---|---|---|
| **Docker Desktop** con Docker Compose v2 | ✅ Sí (despliegue recomendado) | Levanta SQL Server, backend y frontend en contenedores |
| **Git** | ✅ Sí | Clonar el repositorio |
| **JDK 17+** y **Maven Wrapper** | Opcional | Ejecutar el backend fuera de Docker (`backend/mvnw`) |
| **Node.js 20.19+ o 22.12+** | Opcional | Ejecutar el frontend en modo desarrollo o pruebas |
| **k6** | Opcional | Pruebas de carga (`k6/biofarma-load.js`) |

- Docker Desktop debe estar en ejecución y los puertos **80**, **8080** y **1433** libres.
- El backend compila para **Java 17** (`java.version=17` en `backend/pom.xml`).
- Vite 8 requiere Node 20.19+ o 22.12+; Node 18 no es compatible.

---

## 4. Instalación y Despliegue con Docker (paso a paso)

### 4.1 Clonar el repositorio

```bash
git clone https://github.com/pazzidx/botica-biofarma.git
cd botica-biofarma
```

### 4.2 Crear el archivo `.env`

El repositorio versiona solo la plantilla. Cree su `.env` local (excluido por `.gitignore`):

```powershell
# Windows PowerShell
Copy-Item .env.example .env
```

```bash
# Linux / macOS / Git Bash
cp .env.example .env
```

Edite `.env` y reemplace los valores de ejemplo, como mínimo:

| Variable | Valor sugerido / descripción |
|---|---|
| `MSSQL_SA_PASSWORD` | Contraseña del usuario `sa` de SQL Server. Debe cumplir la política de complejidad. |
| `DB_PASSWORD` | Debe coincidir con `MSSQL_SA_PASSWORD` (el stack usa el usuario `sa`). |
| `JWT_SECRET` | Cadena aleatoria de **mínimo 32 caracteres** para firmar los JWT (HMAC-SHA256). |
| `JWT_EXPIRATION_MS` | Vigencia del token en milisegundos (por defecto `28800000` = 8 horas). |
| `INITIAL_ADMIN_PASSWORD` | Contraseña inicial de `admin` cuando su hash en BD está vacío (por defecto `Admin123!` en Compose). |
| `VITE_API_URL` | **Debe ser `/`** (ver explicación abajo). |

Variables de conexión que Compose inyecta al backend (`DB_*`):

| Variable | Valor en Docker | Descripción |
|---|---|---|
| `DB_HOST` | `sqlserver` | Nombre del servicio de base de datos en la red de Compose |
| `DB_PORT` | `1433` | Puerto TCP de SQL Server |
| `DB_NAME` | `DB_BoticaBiofarma` | Base de datos creada por el script inicial |
| `DB_USER` | `sa` | Usuario de SQL Server |
| `DB_PASSWORD` | igual a `MSSQL_SA_PASSWORD` | Contraseña de SQL Server |

Otras variables opcionales: `MSSQL_PID` (edición, por defecto `Express`), `SERVER_PORT` (por defecto `8080`), `SPRING_PROFILES_ACTIVE=dev` y `SPRING_JPA_SHOW_SQL=true` (diagnóstico local de SQL).

> ⚠️ **`VITE_API_URL=/` debe mantenerse así en Docker.** El bundle de React se sirve desde Nginx en el mismo origen (`http://localhost/`) y las peticiones `/api/v1/...` son redirigidas por el proxy inverso al backend (`http://backend:8080`). Si se usa `http://localhost:8080`, el navegador haría peticiones **cross-origin** y el CORS del backend solo permite el servidor de desarrollo de Vite (`http://localhost:5173`), por lo que las llamadas fallarían. El build de Docker fija esta URL en tiempo de compilación a través del argumento `VITE_API_URL` definido en `docker-compose.yml`.

> ℹ️ Si ejecuta el frontend **fuera de Docker** con `npm run dev`, use `frontend/.env` con `VITE_API_URL=http://localhost:8080` (puerto 5173 → 8080).

### 4.3 Levantar el stack

```bash
docker compose up -d --build
```

La primera ejecución compila el backend (Maven) y el frontend (Vite); puede tardar varios minutos. Los servicios se inician en orden gracias a `depends_on` y los healthchecks:

| Servicio (Compose) | Contenedor | Puerto | Función | Healthcheck |
|---|---|---|---|---|
| `sqlserver` | `biofarma-sqlserver` | `1433` | SQL Server 2022 con volumen persistente | `sqlcmd ... SELECT 1` cada 10 s (`start_period` 30 s) |
| `sql-init` | `biofarma-sql-init` | — | Ejecuta `database/01_db_boticabiofarma_completa.sql` **solo si la BD no existe** y termina | Contenedor de un solo uso: `Exited (0)` = correcto |
| `backend` | `biofarma-backend` | `8080` | API Spring Boot | `wget http://127.0.0.1:8080/actuator/health` cada 10 s (`start_period` 60 s); el health incluye el `DataSource` |
| `frontend` | `biofarma-frontend` | `80` | Bundle React servido por Nginx + proxy `/api/` | Sin healthcheck propio; arranca cuando `backend` está `healthy` |

Detalles importantes:

- `sql-init` se apoya en el healthcheck de `sqlserver` y en `depends_on: condition: service_completed_successfully`; si la base ya existe, imprime `DB_BoticaBiofarma ya existe: se omite la inicializacion`.
- El backend usa `spring.jpa.hibernate.ddl-auto=validate`: el esquema debe coincidir con las entidades JPA. El script consolidado de `database/` ya lo crea.
- El healthcheck del backend consulta Actuator (endpoint público), por lo que un fallo de conexión a SQL Server mantiene el contenedor como `unhealthy` y evita que el frontend arranque antes de tiempo.
- Los datos de SQL Server persisten en el volumen `sqlserver_data` (nombre real con prefijo del proyecto: `botica-biofarma_sqlserver_data`).

### 4.4 Verificar el estado

```bash
docker compose ps
```

Salida esperada (los tiempos y puertos pueden variar):

```text
NAME                 STATUS
biofarma-backend     Up (healthy)      0.0.0.0:8080->8080/tcp
biofarma-frontend    Up                0.0.0.0:80->80/tcp
biofarma-sql-init    Exited (0)
biofarma-sqlserver   Up (healthy)      0.0.0.0:1433->1433/tcp
```

Si el backend tarda en pasar a `healthy`, revise los logs:

```bash
docker compose logs -f backend
```

---

## 5. URLs de Acceso y Credenciales de Prueba

### 5.1 URLs

| Recurso | URL |
|---|---|
| Frontend (SPA) | <http://localhost/> |
| API backend (directo) | <http://localhost:8080> |
| Healthcheck Actuator | <http://localhost:8080/actuator/health> |
| Swagger UI | <http://localhost:8080/swagger-ui/index.html> |
| OpenAPI JSON | <http://localhost:8080/v3/api-docs> |

### 5.2 Usuarios por defecto

El script `database/01_db_boticabiofarma_completa.sql` crea las cuentas iniciales. La contraseña de `admin` se cifra al arrancar el backend mediante `INITIAL_ADMIN_PASSWORD` (solo si su `password_hash` está vacío).

| Usuario | Contraseña | Rol | Permisos principales |
|---|---|---|---|
| `admin` | `Admin123!` | `ADMINISTRADORA` | Acceso total: usuarios, catálogo (crear/editar/desactivar), ingresos, ventas, alertas y reportes |
| `trab01` | `Clave123*` | `TRABAJADORA` | Punto de venta, consulta de catálogo y disponibilidad, ingresos de mercadería y alertas. Sin gestión de usuarios ni reportes; historial limitado a su turno |
| `trab02` | `Clave123*` | `TRABAJADORA` | Igual que `trab01` |
| `trab_rony` | `Clave123*` | `TRABAJADORA` | Igual que `trab01` |

> 🔐 La contraseña `Admin123!` corresponde al valor por defecto de `INITIAL_ADMIN_PASSWORD` en Compose; si define otro valor en `.env`, use ese. Cambie las contraseñas por defecto antes de un entorno real. `INITIAL_ADMIN_PASSWORD` solo se aplica cuando el hash de `admin` está vacío; en un volumen ya inicializado no sobrescribe la contraseña existente.

### 5.3 Verificación rápida del login (a través de Nginx)

```powershell
$body = @{ codigoUsuario = 'admin'; password = 'Admin123!' } | ConvertTo-Json
Invoke-RestMethod -Uri 'http://localhost/api/v1/auth/login' -Method Post `
  -ContentType 'application/json' -Body $body
```

Respuesta esperada: un JSON con `token`, `tipoToken`, `expiraEnMs`, `idUsuario`, `codigoUsuario`, `nombres`, `apellidos` y `rol`.

---

## 6. Pruebas y Comandos Útiles

### 6.1 Operación de contenedores

| Acción | Comando |
|---|---|
| Ver estado | `docker compose ps` |
| Ver logs de un servicio | `docker compose logs -f backend` |
| Detener sin borrar contenedores | `docker compose stop` |
| Volver a iniciar | `docker compose start` |
| Reiniciar | `docker compose restart` |
| Reconstruir y levantar | `docker compose up -d --build` |
| Reconstruir solo el backend | `docker compose up -d --build backend` |
| Bajar el stack (conserva datos) | `docker compose down` |
| **Borrar también la base de datos** | `docker compose down -v` ⚠️ elimina el volumen `sqlserver_data`; el siguiente `up` vuelve a ejecutar `sql-init` |
| Validar Compose sin mostrar secretos | `docker compose config --quiet` |

> ⚠️ `docker compose down -v` es destructivo: se pierden los datos de SQL Server y se recrean desde el script SQL consolidado.

### 6.2 Pruebas automatizadas del backend

Las pruebas usan **H2 en memoria** y configuración aislada (`backend/src/test/resources/application.properties`); no necesitan SQL Server.

```powershell
# Windows PowerShell
cd backend
.\mvnw.cmd test
```

```bash
# Linux / macOS / Git Bash
cd backend
./mvnw test
```

Para ejecutar una prueba concreta: `.\mvnw.cmd -Dtest=NombreDeLaPrueba test`.

La CI (`.github/workflows/ci.yml`) ejecuta `mvn -B test` con Java 17 y compila el frontend con Node 20.19.

### 6.3 Pruebas del frontend y desarrollo local

```bash
cd frontend
npm ci            # instala desde package-lock.json
npm run lint      # Oxlint
npm test          # node --test
npm run build     # bundle de producción en dist/
npm run dev       # servidor de desarrollo en http://localhost:5173
```

Para desarrollo local con backend en `http://localhost:8080`, cree `frontend/.env` a partir de `frontend/.env.example` (`VITE_API_URL=http://localhost:8080`).

### 6.4 Pruebas de carga con k6

El script inicia sesión con un usuario real y consulta `/api/v1/medicamentos/disponibilidad` con 15 usuarios virtuales durante 20 s, validando HTTP 200, JSON y contenido del catálogo.

Requisitos: [k6 instalado](https://grafana.com/docs/k6/latest/set-up/install-k6/) y el backend en ejecución.

```powershell
# Windows PowerShell
$env:BASE_URL = "http://localhost:8080"
$env:BIOFARMA_USUARIO = "trab01"
$env:BIOFARMA_PASSWORD = "Clave123*"
k6 run k6/biofarma-load.js
```

```bash
# Linux / macOS
BASE_URL=http://localhost:8080 BIOFARMA_USUARIO=trab01 BIOFARMA_PASSWORD='Clave123*' \
  k6 run k6/biofarma-load.js
```

- `BIOFARMA_USUARIO` y `BIOFARMA_PASSWORD` son **obligatorios**; el script aborta si faltan.
- `BASE_URL` es opcional (por defecto `http://localhost:8080`). k6 llama al backend directamente, no a través de Nginx.
- Umbrales definidos en el script: `p(95) < 2000 ms`, tasa de errores HTTP `< 1 %`, `checks` al 100 % y cero consultas fallidas.

---

## 7. Solución de Problemas

| Síntoma | Causa probable | Solución |
|---|---|---|
| Backend no pasa a `healthy` y en logs aparece `Login failed for user 'sa'` | El volumen de SQL Server se creó con otra contraseña | Use en `.env` la contraseña original del volumen o ejecute `docker compose down -v` para recrear la BD (destructivo) |
| `ddl-auto=validate` falla al arrancar | El esquema del volumen no coincide con las entidades JPA | Recrear el volumen con `down -v` para que `sql-init` aplique el script consolidado |
| Errores de CORS o `/api/...` no resuelve | `VITE_API_URL` no es `/` en el build de Docker | Corregir `.env` (`VITE_API_URL=/`) y reconstruir: `docker compose up -d --build frontend` |
| `bind: address already in use` | Puerto 80, 8080 o 1433 ocupado | Liberar el puerto o cambiar el mapeo en `docker-compose.yml` |
| `sql-init` no importa datos | La base `DB_BoticaBiofarma` ya existe en el volumen | Es el comportamiento esperado; use `down -v` si necesita reinicializar desde cero |

---

## 8. Seguridad y Buenas Prácticas

- **Nunca** versione el archivo `.env` (ya está en `.gitignore`); solo se versiona `.env.example`.
- Use un `JWT_SECRET` aleatorio de al menos 32 caracteres y **rótelo** si se expone.
- Cambie las contraseñas por defecto de `admin` y de las trabajadoras en entornos reales.
- Deshabilite Swagger/OpenAPI en producción si no lo necesita (`springdoc.api-docs.enabled=false`, `springdoc.swagger-ui.enabled=false`).
- SQL Server solo aplica `MSSQL_SA_PASSWORD` al crear un volumen nuevo; no cambia la contraseña de una instancia ya inicializada.

---

## 9. Documentación Adicional

- [`AGENTS.md`](AGENTS.md) — arquitectura, reglas de desarrollo y mapa de Historias de Usuario.
- [`HISTORIAS_DE_USUARIO.md`](HISTORIAS_DE_USUARIO.md) — especificación funcional.
- [`HU-02_DOCUMENTACION_TDD.md`](HU-02_DOCUMENTACION_TDD.md) — autenticación y seguridad.
- [`HU-09_DOCUMENTACION_TDD.md`](HU-09_DOCUMENTACION_TDD.md) — tickets térmicos.
- [`GUIA_SPRINT1.md`](GUIA_SPRINT1.md) — guía del primer sprint.
