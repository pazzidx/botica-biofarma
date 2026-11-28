-- ============================================================================
-- SCRIPT: 01_schema_sprint1.sql
-- PROYECTO: Botica Biofarma
-- OBJETIVO: Esquema base del Sprint 1 (Roles, Usuarios, Productos y Lotes).
--           Idempotente: puede ejecutarse sobre una base ya existente.
-- ORDEN DE EJECUCION: 01 -> 03 -> 04 -> 07 -> 06 -> 05 (seed opcional)
-- NOTA: database/01_schema_completo.sql es un esquema legado basado en
--       medicamentos/lotes y NO debe ejecutarse sobre esta base de datos.
-- ============================================================================

IF NOT EXISTS (SELECT 1 FROM sys.databases WHERE name = N'DB_BoticaBiofarma')
BEGIN
    CREATE DATABASE DB_BoticaBiofarma;
END
GO

USE DB_BoticaBiofarma;
GO

-- 1. Roles del sistema (HU-01)
IF OBJECT_ID(N'dbo.Roles', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Roles (
        id_rol INT IDENTITY(1,1) PRIMARY KEY,
        nombre VARCHAR(30) NOT NULL UNIQUE
    );
END
GO

IF NOT EXISTS (SELECT 1 FROM dbo.Roles WHERE nombre = 'ADMINISTRADORA')
    INSERT INTO dbo.Roles (nombre) VALUES ('ADMINISTRADORA');

IF NOT EXISTS (SELECT 1 FROM dbo.Roles WHERE nombre = 'TRABAJADORA')
    INSERT INTO dbo.Roles (nombre) VALUES ('TRABAJADORA');
GO

-- 2. Usuarios (HU-01 y HU-02)
IF OBJECT_ID(N'dbo.Usuarios', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Usuarios (
        id_usuario INT IDENTITY(1,1) PRIMARY KEY,
        codigo_usuario VARCHAR(20) NOT NULL UNIQUE,
        nombres VARCHAR(100) NOT NULL,
        apellidos VARCHAR(100) NOT NULL,
        password_hash VARCHAR(255) NOT NULL,
        id_rol INT NOT NULL,
        activo BIT NOT NULL DEFAULT 1,
        fecha_creacion DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        CONSTRAINT FK_Usuarios_Roles FOREIGN KEY (id_rol) REFERENCES dbo.Roles(id_rol)
    );
END
GO

-- Usuario inicial -> Usuario: admin | Clave: definida por INITIAL_ADMIN_PASSWORD
-- El backend inicializa el hash BCrypt al arrancar si está vacío.
IF NOT EXISTS (SELECT 1 FROM dbo.Usuarios WHERE codigo_usuario = 'admin')
BEGIN
    INSERT INTO dbo.Usuarios (codigo_usuario, nombres, apellidos, password_hash, id_rol)
    VALUES (
        'admin',
        'Propietaria',
        'Biofarma',
        '',
        (SELECT id_rol FROM dbo.Roles WHERE nombre = 'ADMINISTRADORA')
    );
END
GO

-- 3. Productos Farmaceuticos (HU-04 / HU-05)
IF OBJECT_ID(N'dbo.Productos', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Productos (
        id_producto INT IDENTITY(1,1) PRIMARY KEY,
        codigo_producto VARCHAR(30) NOT NULL UNIQUE,
        nombre_comercial VARCHAR(150) NOT NULL,
        principio_activo VARCHAR(150) NOT NULL,
        presentacion VARCHAR(80) NOT NULL,
        laboratorio VARCHAR(100) NULL,
        stock_minimo INT NOT NULL CHECK (stock_minimo >= 0),
        activo BIT NOT NULL DEFAULT 1,
        fecha_registro DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
END
GO

-- 4. Lotes por Producto (HU-06)
IF OBJECT_ID(N'dbo.Lotes', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Lotes (
        id_lote INT IDENTITY(1,1) PRIMARY KEY,
        id_producto INT NOT NULL,
        numero_lote VARCHAR(50) NOT NULL UNIQUE,
        registro_sanitario VARCHAR(50) NOT NULL,
        fecha_vencimiento DATE NOT NULL,
        cantidad_inicial INT NOT NULL CHECK (cantidad_inicial > 0),
        cantidad_actual INT NOT NULL CHECK (cantidad_actual >= 0),
        precio_compra DECIMAL(10,2) NOT NULL CHECK (precio_compra >= 0),
        precio_venta DECIMAL(10,2) NOT NULL CHECK (precio_venta >= 0),
        fecha_ingreso DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        CONSTRAINT FK_Lotes_Productos FOREIGN KEY (id_producto) REFERENCES dbo.Productos(id_producto)
    );

    CREATE INDEX IX_Lotes_FechaVencimiento ON dbo.Lotes(id_producto, fecha_vencimiento ASC);
END
GO
