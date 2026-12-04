# Botica Biofarma — Sistema Web de Control de Inventario y Ventas

Sistema web integral de gestión, inventario y punto de venta para la botica farmacéutica **"Botica Biofarma"**.

---

## 1. Arquitectura y Tecnologías
- **Backend:** Java, Spring Boot 4.2.0, Spring Security, JWT (HMAC-SHA256), Spring Data JPA, Hibernate, Maven (wrapper `mvnw`).
  - Arquitectura Limpia (Clean Architecture) dividida en capas: `domain`, `application`, `infrastructure` y `presentation`.
- **Frontend:** React 19, Vite 8, React Router, Axios, Lucide React.
  - Diseño modular con protección de rutas por roles (`ADMINISTRADORA` y `TRABAJADORA`).
- **Base de Datos:** Microsoft SQL Server 2022/2025.
  - Base de datos: `DB_BoticaBiofarma` (esquema en `/database`).
- **Pruebas:** JUnit 5 + Spring Boot Test + H2 en memoria (backend) y `node --test` (frontend).

---

## 2. Requisitos Previos

| Componente | Versión objetivo / requerida | Versión usada y comprobada |
|---|---|---|
| **Java (compilación)** | **Java 17** — `java.version=17` en `backend/pom.xml` (los `.class` generados son versión de clase 61, Java 17). Es además el mínimo que exige Spring Boot 4. | — |
| **JDK para ejecutar Maven y la aplicación** | **JDK 17 o superior** (cualquier LTS compatible, p. ej. 21). | Microsoft OpenJDK **21.0.13.1** (LTS) |
| **Maven** | Incluido mediante el wrapper (`backend/mvnw.cmd`); no requiere instalación. | Apache Maven **3.9.11** |
| **Node.js** | **20.19+ o 22.12+** (requisito de Vite 8 y del plugin de React). Node 18 **no** es compatible. | Node.js **v26.13.0**, npm **11.20.0** |
| **SQL Server** | 2022/2025 con TCP/IP habilitado en el puerto `1433` (instancia local **o** contenedor Docker, ver sección 4). | — |
| **Docker (opcional)** | Docker con Compose v2, solo si se usa el contenedor de SQL Server. | Docker Compose v5.7.0 |

> **Nota sobre Java:** el proyecto *compila para Java 17* y fue *probado con JDK 21*. Usar JDK 17 o 21 es válido;
> no es necesario cambiar `java.version` en el `pom.xml`.

---

## 3. Configuración del Entorno y Credenciales

Las credenciales **no se versionan**. El repositorio incluye plantillas con valores de ejemplo:

| Plantilla | Uso |
|---|---|
| `.env.example` | Variables de Docker Compose y del backend. Copiar como `.env`. |
| `frontend/.env.example` | Variable opcional `VITE_API_URL` del frontend. Copiar como `frontend/.env`. |

```powershell
# Desde la carpeta raíz del proyecto (botica-biofarma)
Copy-Item .env.example .env
# Edite .env y reemplace TODOS los valores de ejemplo por valores propios
```

> `.env` está excluido en `.gitignore` (`.env.example` sí se versiona). Evite el carácter `$` en los valores.

### Variables de entorno

| Variable | Obligatoria | Descripción |
|---|---|---|
| `MSSQL_SA_PASSWORD` | Sí (Docker) | Contraseña del usuario `sa` del contenedor SQL Server. Docker Compose la lee de `.env`. |
| `SPRING_DATASOURCE_URL` | No | URL JDBC. Por defecto `jdbc:sqlserver://localhost:1433;databaseName=DB_BoticaBiofarma;encrypt=true;trustServerCertificate=true`. |
| `SPRING_DATASOURCE_USERNAME` | No | Usuario SQL. Por defecto `sa`. |
| `SPRING_DATASOURCE_PASSWORD` | Sí | Contraseña SQL. Con el contenedor Docker debe **coincidir** con `MSSQL_SA_PASSWORD`. |
| `JWT_SECRET` | Sí | Clave HMAC-SHA256 de los tokens, mínimo 32 caracteres. Sin ella el backend no arranca. |
| `JWT_EXPIRATION_MS` | No | Vigencia del token en ms. Por defecto `28800000` (8 horas). |
| `INITIAL_ADMIN_PASSWORD` | Condicional | Contraseña inicial de `admin`; solo se aplica si su `password_hash` está vacío. |
| `SPRING_PROFILES_ACTIVE` | No | `dev` activa el registro de sentencias SQL (sección 5.2). |
| `SPRING_JPA_SHOW_SQL` | No | `true` habilita el registro de SQL sin activar el perfil `dev`. |
| `VITE_API_URL` | No | URL del backend para el frontend. Por defecto `http://localhost:8080`. |

### Cargar el `.env` en la terminal del backend
Spring Boot no lee `.env` automáticamente. En PowerShell, cargue las variables antes de iniciar el backend:

```powershell
Get-Content .env | Where-Object { $_ -match '^\s*[^#\s].*=' } | ForEach-Object {
    $k, $v = $_ -split '=', 2
    Set-Item -Path "Env:$($k.Trim())" -Value $v.Trim()
}
```

> ⚠️ **Rotación de credenciales:** una contraseña de SQL Server utilizada en versiones anteriores de `docker-compose.yml`
> permanece en el historial de Git. Debe considerarse expuesta y **rotarse**. El historial no se reescribe.

---

## 4. Base de Datos

### 4.1 SQL Server con Docker Compose (opcional)
`docker-compose.yml` levanta `mcr.microsoft.com/mssql/server:2022-latest` (contenedor `biofarma-sqlserver`, puerto `1433`,
volumen persistente `sqlserver_data`).

```powershell
# Validar la configuración sin imprimir secretos
docker compose config --quiet

# Iniciar / detener (los datos persisten en el volumen)
docker compose up -d
docker compose down          # NO usar -v: eliminaría el volumen con los datos
```

- `MSSQL_SA_PASSWORD` es obligatoria: si falta, Docker Compose aborta con un mensaje claro.
- SQL Server **solo aplica la contraseña al inicializar un volumen nuevo**. Si el volumen `sqlserver_data` ya existe,
  use en `.env` la misma contraseña con la que fue creado; cambiar `.env` no modifica la contraseña de una instancia existente.

### 4.2 Scripts SQL — orden de ejecución
Ejecute los scripts desde SQL Server Management Studio (SSMS) o `sqlcmd`, **en este orden**. Todos son idempotentes
(verifican existencia antes de crear/alterar).

| Orden | Script | Propósito | Dependencias |
|---|---|---|---|
| 1 | `database/01_schema_sprint1.sql` | Crea `DB_BoticaBiofarma` y las tablas base `Roles`, `Usuarios`, `Productos` y `Lotes`; inserta los roles y el usuario `admin` (hash vacío). | Ninguna |
| 2 | `database/03_alter_productos_hu04.sql` | Agrega `precio_venta`, `stock_actual` y `requiere_receta` a `Productos` (HU-04). | Tabla `Productos` (paso 1) |
| 3 | `database/04_schema_ventas_hu03.sql` | Crea `Ventas` y `DetalleVentas` (HU-03 / HU-08). | `Usuarios`, `Lotes` (paso 1) |
| 4 | `database/07_schema_ingresos_hu06.sql` | Relaja columnas opcionales de `Lotes` y crea `ingresos_inventario` (HU-06). Aborta con error si no existe `Lotes`. | `Productos`, `Lotes`, `Usuarios` (paso 1) |
| 5 | `database/06_indices_busqueda_hu05.sql` | Índices de búsqueda de `Productos` (HU-05). | Columnas agregadas en el paso 2 |
| 6 | `database/08_indices_alertas_hu07.sql` | Índice de `Lotes` por vencimiento y stock para las alertas (HU-07). | `Lotes` (paso 1) |
| 7 | `database/09_alter_ventas_hu10.sql` | Agrega `codigo_receta` y `observacion_receta` a `Ventas` (HU-10). El backend los mapea y valida con `ddl-auto=validate`, por lo que **es obligatorio**. | `Ventas` (paso 3) |
| 8 | `database/05_seed_prueba_hu03.sql` | **Opcional, solo desarrollo.** Datos de prueba: usuarios `trab01`/`trab02`, productos, lotes y ventas. Crea además `admin` con un hash de prueba si no existía. | Pasos 1–7 |
| 9 | `database/02_corregir_password_admin.sql` | **Opcional.** Plantilla para fijar manualmente el hash BCrypt de `admin` (`sqlcmd -v ADMIN_BCRYPT_HASH=...`). Alternativa: variable `INITIAL_ADMIN_PASSWORD`. | Paso 1 |

> ⚠️ **No ejecute `database/01_schema_completo.sql`.** Es un esquema legado (`medicamentos`, `lotes`, `detalle_ventas`,
> `ventas`) que no coincide con las entidades JPA del backend y provoca fallos de arranque con `spring.jpa.hibernate.ddl-auto=validate`.
>
> Estos scripts **no deben ejecutarse sobre una base de datos que ya contiene datos** sin revisarlos antes; en una base
> existente, ejecute únicamente los que aún no se hayan aplicado.

### 4.3 Contraseña inicial del administrador
El backend crea el hash BCrypt del usuario `admin` al arrancar únicamente si `password_hash` está vacío y se define
`INITIAL_ADMIN_PASSWORD` (sección 3).

---

## 5. Ejecución del Backend (Spring Boot)

### 5.1 Inicio
```powershell
# 1. Cargue las variables de entorno (sección 3)
cd backend
.\mvnw.cmd spring-boot:run
```
El servidor backend estará disponible en `http://localhost:8080`.

### 5.2 Diagnóstico de consultas SQL (desarrollo)
Por defecto el backend **no** imprime las sentencias SQL (`spring.jpa.show-sql=false`). Para diagnosticarlas:

```powershell
# Opción A: perfil de desarrollo (backend/src/main/resources/application-dev.properties)
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"

# Opción B: variable de entorno
$env:SPRING_JPA_SHOW_SQL = "true"
.\mvnw.cmd spring-boot:run
```

---

## 6. Ejecución del Frontend (React + Vite)

En una nueva ventana de terminal:

```powershell
cd frontend

# Instalar dependencias si es la primera vez
npm install

# (Opcional) Configurar la URL del backend
Copy-Item .env.example .env

# Iniciar servidor de desarrollo
npm run dev
```
La aplicación web estará disponible en `http://localhost:5173`.

---

## 7. Pruebas y Compilación

| Componente | Comando | Descripción |
|---|---|---|
| Backend | `cd backend; .\mvnw.cmd test` | Ejecuta todas las pruebas con H2 en memoria. |
| Frontend | `cd frontend; npm test` | Pruebas unitarias (`node --test`). |
| Frontend | `cd frontend; npm run lint` | Análisis estático con `oxlint`. |
| Frontend | `cd frontend; npm run build` | Compilación de producción con Vite (salida en `dist/`). |

### Aislamiento de las pruebas del backend
Las pruebas **nunca usan SQL Server**: emplean H2 en memoria. El URL de H2 está fijado en `backend/pom.xml` (plugin
Surefire) para que variables de entorno como `SPRING_DATASOURCE_URL` no puedan redirigirlas a la base real.

Archivos de configuración de pruebas (`backend/src/test/resources/`):
- `application.properties`: **configuración efectiva** de las pruebas (reemplaza a la del `main` en el classpath de test).
- `application-test.properties`: perfil opcional `test`, **no activado por ninguna prueba actual**; se conserva sin cambios
  porque sus valores difieren de la configuración efectiva.

---

## 8. Endpoints Principales de la API
- **Autenticación:**
  - `POST /api/v1/auth/login`: Inicio de sesión (público).
  - `POST /api/v1/auth/logout`: Cierre de sesión (requiere token JWT).
- **Gestión de Personal (Exclusivo ADMINISTRADORA):**
  - `POST /api/v1/usuarios`: Registro de nuevo usuario.
  - `GET /api/v1/usuarios`: Listado de usuarios registrados.
