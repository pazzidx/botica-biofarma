-- ============================================================================
-- SCRIPT MAESTRO ÚNICO: DB_BoticaBiofarma (Microsoft SQL Server 2022)
-- Estructura completa + Índices + Usuarios del Equipo + Catálogo + Ventas Base
-- Compatible con Hibernate ddl-auto=validate (HU-01 a HU-12)
-- ============================================================================

IF NOT EXISTS (SELECT name FROM sys.databases WHERE name = N'DB_BoticaBiofarma')
BEGIN
    CREATE DATABASE DB_BoticaBiofarma;
END
GO

USE DB_BoticaBiofarma;
GO

-- ============================================================================
-- 1. SEGURIDAD Y USUARIOS (HU-01, HU-02, HU-03, HU-11)
-- ============================================================================
IF OBJECT_ID(N'dbo.Roles', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Roles (
        id_rol INT IDENTITY(1,1) PRIMARY KEY,
        nombre VARCHAR(30) NOT NULL UNIQUE
    );
END
GO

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

-- ============================================================================
-- 2. CATÁLOGO DE PRODUCTOS Y LOTES (HU-04, HU-05, HU-06, HU-07)
-- ============================================================================
IF OBJECT_ID(N'dbo.Productos', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Productos (
        id_producto INT IDENTITY(1,1) PRIMARY KEY,
        codigo_producto VARCHAR(30) NOT NULL UNIQUE,
        nombre_comercial VARCHAR(150) NOT NULL,
        principio_activo VARCHAR(150) NOT NULL,
        presentacion VARCHAR(80) NOT NULL,
        laboratorio VARCHAR(100) NULL,
        precio_venta DECIMAL(10,2) NOT NULL CONSTRAINT DF_Productos_PrecioVenta DEFAULT (0.00),
        stock_actual INT NOT NULL CONSTRAINT DF_Productos_StockActual DEFAULT (0),
        stock_minimo INT NOT NULL CHECK (stock_minimo >= 0),
        requiere_receta BIT NOT NULL CONSTRAINT DF_Productos_RequiereReceta DEFAULT (0),
        activo BIT NOT NULL DEFAULT 1,
        fecha_registro DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
END
GO

IF OBJECT_ID(N'dbo.Lotes', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Lotes (
        id_lote INT IDENTITY(1,1) PRIMARY KEY,
        id_producto INT NOT NULL,
        numero_lote VARCHAR(50) NOT NULL UNIQUE,
        registro_sanitario VARCHAR(50) NULL,
        fecha_vencimiento DATE NOT NULL,
        cantidad_inicial INT NOT NULL CHECK (cantidad_inicial > 0),
        cantidad_actual INT NOT NULL CHECK (cantidad_actual >= 0),
        precio_compra DECIMAL(10,2) NULL CHECK (precio_compra >= 0),
        precio_venta DECIMAL(10,2) NULL CHECK (precio_venta >= 0),
        fecha_ingreso DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        CONSTRAINT FK_Lotes_Productos FOREIGN KEY (id_producto) REFERENCES dbo.Productos(id_producto)
    );
END
GO

-- ============================================================================
-- 3. INGRESOS DE INVENTARIO (HU-06)
-- ============================================================================
IF OBJECT_ID(N'dbo.ingresos_inventario', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.ingresos_inventario (
        id_ingreso INT IDENTITY(1,1) PRIMARY KEY,
        id_producto INT NOT NULL,
        id_lote INT NOT NULL,
        id_usuario INT NOT NULL,
        cantidad_recibida INT NOT NULL CHECK (cantidad_recibida > 0),
        cantidad_faltante INT NULL CHECK (cantidad_faltante >= 0),
        observacion_faltantes VARCHAR(255) NULL,
        fecha_ingreso DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        CONSTRAINT fk_ingresos_producto FOREIGN KEY (id_producto) REFERENCES dbo.Productos(id_producto),
        CONSTRAINT fk_ingresos_lote FOREIGN KEY (id_lote) REFERENCES dbo.Lotes(id_lote),
        CONSTRAINT fk_ingresos_usuario FOREIGN KEY (id_usuario) REFERENCES dbo.Usuarios(id_usuario)
    );
END
GO

-- ============================================================================
-- 4. VENTAS Y DETALLE DE VENTAS (HU-03, HU-08, HU-09, HU-10, HU-12)
-- ============================================================================
IF OBJECT_ID(N'dbo.Ventas', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Ventas (
        id_venta INT IDENTITY(1,1) PRIMARY KEY,
        numero_ticket VARCHAR(30) NOT NULL UNIQUE,
        id_usuario INT NOT NULL,
        fecha_venta DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        total DECIMAL(10,2) NOT NULL CHECK (total >= 0),
        estado VARCHAR(20) NOT NULL DEFAULT 'COMPLETADA',
        codigo_receta NVARCHAR(50) NULL,
        observacion_receta NVARCHAR(255) NULL,
        CONSTRAINT FK_Ventas_Usuarios FOREIGN KEY (id_usuario) REFERENCES dbo.Usuarios(id_usuario)
    );
END
GO

IF OBJECT_ID(N'dbo.DetalleVentas', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.DetalleVentas (
        id_detalle INT IDENTITY(1,1) PRIMARY KEY,
        id_venta INT NOT NULL,
        id_lote INT NOT NULL,
        nombre_producto VARCHAR(150) NOT NULL,
        numero_lote VARCHAR(50) NOT NULL,
        cantidad INT NOT NULL CHECK (cantidad > 0),
        precio_unitario DECIMAL(10,2) NOT NULL CHECK (precio_unitario >= 0),
        subtotal DECIMAL(10,2) NOT NULL CHECK (subtotal >= 0),
        CONSTRAINT FK_DetalleVentas_Ventas FOREIGN KEY (id_venta) REFERENCES dbo.Ventas(id_venta),
        CONSTRAINT FK_DetalleVentas_Lotes FOREIGN KEY (id_lote) REFERENCES dbo.Lotes(id_lote)
    );
END
GO

-- ============================================================================
-- 5. ÍNDICES DE RENDIMIENTO (< 2 SEGUNDOS EN BÚSQUEDAS Y ALERTAS)
-- ============================================================================
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_Productos_Activo_NombreComercial' AND object_id = OBJECT_ID(N'dbo.Productos'))
BEGIN
    CREATE NONCLUSTERED INDEX IX_Productos_Activo_NombreComercial
        ON dbo.Productos (activo, nombre_comercial)
        INCLUDE (codigo_producto, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, requiere_receta);
END
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_Productos_Activo_PrincipioActivo' AND object_id = OBJECT_ID(N'dbo.Productos'))
BEGIN
    CREATE NONCLUSTERED INDEX IX_Productos_Activo_PrincipioActivo
        ON dbo.Productos (activo, principio_activo)
        INCLUDE (codigo_producto, nombre_comercial);
END
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_Lotes_FechaVencimiento' AND object_id = OBJECT_ID(N'dbo.Lotes'))
BEGIN
    CREATE INDEX IX_Lotes_FechaVencimiento ON dbo.Lotes(id_producto, fecha_vencimiento ASC);
END
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_Lotes_Vencimiento_Stock' AND object_id = OBJECT_ID(N'dbo.Lotes'))
BEGIN
    CREATE NONCLUSTERED INDEX IX_Lotes_Vencimiento_Stock
        ON dbo.Lotes (fecha_vencimiento ASC, cantidad_actual)
        INCLUDE (id_producto, numero_lote);
END
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'ix_ingresos_fecha' AND object_id = OBJECT_ID(N'dbo.ingresos_inventario'))
BEGIN
    CREATE INDEX ix_ingresos_fecha ON dbo.ingresos_inventario(fecha_ingreso DESC, id_ingreso DESC);
END
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_Ventas_Usuario_Fecha' AND object_id = OBJECT_ID(N'dbo.Ventas'))
BEGIN
    CREATE INDEX IX_Ventas_Usuario_Fecha ON dbo.Ventas(id_usuario, fecha_venta DESC);
END
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_DetalleVentas_Venta' AND object_id = OBJECT_ID(N'dbo.DetalleVentas'))
BEGIN
    CREATE INDEX IX_DetalleVentas_Venta ON dbo.DetalleVentas(id_venta);
END
GO

-- ============================================================================
-- 6. ROLES Y CUENTAS DEL EQUIPO (admin, trab01, trab02, trab_rony)
-- ============================================================================
IF NOT EXISTS (SELECT 1 FROM dbo.Roles WHERE nombre = 'ADMINISTRADORA')
    INSERT INTO dbo.Roles (nombre) VALUES ('ADMINISTRADORA');

IF NOT EXISTS (SELECT 1 FROM dbo.Roles WHERE nombre = 'TRABAJADORA')
    INSERT INTO dbo.Roles (nombre) VALUES ('TRABAJADORA');
GO

DECLARE @idRolAdmin INT = (SELECT id_rol FROM dbo.Roles WHERE nombre = 'ADMINISTRADORA');
DECLARE @idRolTrab  INT = (SELECT id_rol FROM dbo.Roles WHERE nombre = 'TRABAJADORA');

-- Cuenta Administradora (se deja en '' para que AdminPasswordInitializer asigne Admin123! al arrancar)
IF NOT EXISTS (SELECT 1 FROM dbo.Usuarios WHERE codigo_usuario = 'admin')
BEGIN
    INSERT INTO dbo.Usuarios (codigo_usuario, nombres, apellidos, password_hash, id_rol, activo)
    VALUES ('admin', 'Propietaria', 'Biofarma', '', @idRolAdmin, 1);
END
ELSE
BEGIN
    -- Si existía con hash genérico de prueba, lo limpia para que el backend genere el hash real de Admin123!
    UPDATE dbo.Usuarios
    SET password_hash = '', activo = 1
    WHERE codigo_usuario = 'admin'
      AND password_hash LIKE '$2a$10$N9qo8uLOickgx2ZMRZoMye%';
END

-- Cuentas de Trabajadoras (Clave para todas: Clave123*)
DECLARE @hashTrab VARCHAR(255) = '$2a$10$wyyJvJCLo2q2wGsk0ur0Suspb8NSB7u82sRvZcAWtKAWjQpwzNWGa';

IF NOT EXISTS (SELECT 1 FROM dbo.Usuarios WHERE codigo_usuario = 'trab01')
    INSERT INTO dbo.Usuarios (codigo_usuario, nombres, apellidos, password_hash, id_rol, activo)
    VALUES ('trab01', 'Lucia', 'Gomez', @hashTrab, @idRolTrab, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Usuarios WHERE codigo_usuario = 'trab02')
    INSERT INTO dbo.Usuarios (codigo_usuario, nombres, apellidos, password_hash, id_rol, activo)
    VALUES ('trab02', 'Rosa', 'Paredes', @hashTrab, @idRolTrab, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Usuarios WHERE codigo_usuario = 'trab_rony')
    INSERT INTO dbo.Usuarios (codigo_usuario, nombres, apellidos, password_hash, id_rol, activo)
    VALUES ('trab_rony', 'Rony', 'Perez', @hashTrab, @idRolTrab, 1);
GO

-- ============================================================================
-- 7. CATÁLOGO DE MEDICAMENTOS Y LOTES (SINCRONIZADOS + ALERTAS DE PRUEBA)
-- ============================================================================
IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-001')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-001', 'Paracetamol 500mg', 'Paracetamol', 'Caja x 20 tabletas', 'Genfar', 12.50, 95, 15, 0, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-002')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-002', 'Amoxicilina 500mg', 'Amoxicilina', 'Caja x 12 cápsulas', 'Portugal', 16.00, 76, 15, 1, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-003')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-003', 'Ibuprofeno 400mg', 'Ibuprofeno', 'Caja x 30 tabletas', 'Farmindustria', 18.00, 8, 10, 0, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-004')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-004', 'Azitromicina 500mg', 'Azitromicina', 'Caja x 3 tabletas', 'Medrock', 22.00, 20, 10, 1, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-005')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-005', 'Loratadina 10mg', 'Loratadina', 'Caja x 10 tabletas', 'Genfar', 8.50, 40, 10, 0, 1);
GO

DECLARE @p1 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-001');
DECLARE @p2 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-002');
DECLARE @p3 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-003');
DECLARE @p4 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-004');
DECLARE @p5 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-005');

-- Lotes vigentes normales
IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-A')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p1, 'LOT-2026-A', 'RS-EN00123', '2027-08-31', 100, 95, 8.00, 12.50);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-B')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p2, 'LOT-2026-B', 'RS-EN00456', '2027-10-31', 80, 76, 11.00, 16.00);

-- Lote con stock bajo (8 <= 10) para alerta HU-07
IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-C')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p3, 'LOT-2026-C', 'RS-EN00789', '2027-06-30', 10, 8, 12.00, 18.00);

-- Lote próximo a vencer en 12 días (ventana 15 días HU-07) + receta retenida HU-10
IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-D')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p4, 'LOT-2026-D', 'RS-EN00321', DATEADD(DAY, 12, CAST(SYSDATETIME() AS DATE)), 20, 20, 15.00, 22.00);

-- Lote próximo a vencer en 25 días (ventana 30 días HU-07)
IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-E')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p5, 'LOT-2026-E', 'RS-EN00654', DATEADD(DAY, 25, CAST(SYSDATETIME() AS DATE)), 40, 40, 5.00, 8.50);
GO

-- ============================================================================
-- 8. HISTORIAL INICIAL DE INGRESOS Y VENTAS POR TRABAJADORA (HU-03, HU-06, HU-12)
-- ============================================================================
DECLARE @uAdmin INT = (SELECT id_usuario FROM dbo.Usuarios WHERE codigo_usuario = 'admin');
DECLARE @uTrab1 INT = (SELECT id_usuario FROM dbo.Usuarios WHERE codigo_usuario = 'trab01');
DECLARE @uTrab2 INT = (SELECT id_usuario FROM dbo.Usuarios WHERE codigo_usuario = 'trab02');
DECLARE @uRony  INT = (SELECT id_usuario FROM dbo.Usuarios WHERE codigo_usuario = 'trab_rony');

DECLARE @pr1 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-001');
DECLARE @pr2 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-002');
DECLARE @pr3 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-003');
DECLARE @pr4 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-004');
DECLARE @pr5 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-005');

DECLARE @lt1 INT = (SELECT id_lote FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-A');
DECLARE @lt2 INT = (SELECT id_lote FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-B');
DECLARE @lt3 INT = (SELECT id_lote FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-C');
DECLARE @lt4 INT = (SELECT id_lote FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-D');
DECLARE @lt5 INT = (SELECT id_lote FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-E');

-- Ingresos de inventario iniciales
IF NOT EXISTS (SELECT 1 FROM dbo.ingresos_inventario)
BEGIN
    INSERT INTO dbo.ingresos_inventario (id_producto, id_lote, id_usuario, cantidad_recibida, cantidad_faltante, observacion_faltantes, fecha_ingreso)
    VALUES
        (@pr1, @lt1, @uAdmin, 100, 0, 'Recepción inicial conforme', DATEADD(DAY, -2, SYSDATETIME())),
        (@pr2, @lt2, @uAdmin, 80,  0, 'Recepción inicial conforme', DATEADD(DAY, -2, SYSDATETIME())),
        (@pr3, @lt3, @uAdmin, 10,  2, 'Faltaron 2 cajas en guía de remisión', DATEADD(DAY, -1, SYSDATETIME())),
        (@pr4, @lt4, @uAdmin, 20,  0, 'Lote de rotación rápida', DATEADD(DAY, -1, SYSDATETIME())),
        (@pr5, @lt5, @uAdmin, 40,  0, 'Recepción inicial conforme', DATEADD(DAY, -1, SYSDATETIME()));
END

-- Ventas de muestra repartidas entre las 3 trabajadoras (para probar privacidad HU-03 y reporte diario HU-12)
IF NOT EXISTS (SELECT 1 FROM dbo.Ventas WHERE numero_ticket = 'T-2026-0001')
BEGIN
    INSERT INTO dbo.Ventas (numero_ticket, id_usuario, fecha_venta, total, estado)
    VALUES ('T-2026-0001', @uTrab1, DATEADD(HOUR, -4, SYSDATETIME()), 25.00, 'COMPLETADA');
    DECLARE @v1 INT = SCOPE_IDENTITY();
    INSERT INTO dbo.DetalleVentas (id_venta, id_lote, nombre_producto, numero_lote, cantidad, precio_unitario, subtotal)
    VALUES (@v1, @lt1, 'Paracetamol 500mg', 'LOT-2026-A', 2, 12.50, 25.00);
END

IF NOT EXISTS (SELECT 1 FROM dbo.Ventas WHERE numero_ticket = 'T-2026-0002')
BEGIN
    INSERT INTO dbo.Ventas (numero_ticket, id_usuario, fecha_venta, total, estado, codigo_receta, observacion_receta)
    VALUES ('T-2026-0002', @uTrab1, DATEADD(HOUR, -3, SYSDATETIME()), 44.50, 'COMPLETADA', 'REC-2026-001', 'Receta médica retenida en mostrador');
    DECLARE @v2 INT = SCOPE_IDENTITY();
    INSERT INTO dbo.DetalleVentas (id_venta, id_lote, nombre_producto, numero_lote, cantidad, precio_unitario, subtotal)
    VALUES
        (@v2, @lt1, 'Paracetamol 500mg', 'LOT-2026-A', 1, 12.50, 12.50),
        (@v2, @lt2, 'Amoxicilina 500mg', 'LOT-2026-B', 2, 16.00, 32.00);
END

IF NOT EXISTS (SELECT 1 FROM dbo.Ventas WHERE numero_ticket = 'T-2026-0003')
BEGIN
    INSERT INTO dbo.Ventas (numero_ticket, id_usuario, fecha_venta, total, estado, codigo_receta, observacion_receta)
    VALUES ('T-2026-0003', @uTrab2, DATEADD(HOUR, -2, SYSDATETIME()), 57.00, 'COMPLETADA', 'REC-2026-002', 'Prescripción verificada turno tarde');
    DECLARE @v3 INT = SCOPE_IDENTITY();
    INSERT INTO dbo.DetalleVentas (id_venta, id_lote, nombre_producto, numero_lote, cantidad, precio_unitario, subtotal)
    VALUES
        (@v3, @lt1, 'Paracetamol 500mg', 'LOT-2026-A', 2, 12.50, 25.00),
        (@v3, @lt2, 'Amoxicilina 500mg', 'LOT-2026-B', 2, 16.00, 32.00);
END

IF NOT EXISTS (SELECT 1 FROM dbo.Ventas WHERE numero_ticket = 'T-2026-0004')
BEGIN
    INSERT INTO dbo.Ventas (numero_ticket, id_usuario, fecha_venta, total, estado)
    VALUES ('T-2026-0004', @uRony, DATEADD(HOUR, -1, SYSDATETIME()), 36.00, 'COMPLETADA');
    DECLARE @v4 INT = SCOPE_IDENTITY();
    INSERT INTO dbo.DetalleVentas (id_venta, id_lote, nombre_producto, numero_lote, cantidad, precio_unitario, subtotal)
    VALUES (@v4, @lt3, 'Ibuprofeno 400mg', 'LOT-2026-C', 2, 18.00, 36.00);
END
GO
