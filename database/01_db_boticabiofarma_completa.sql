-- ============================================================================
-- SCRIPT MAESTRO ÚNICO: DB_BoticaBiofarma (Microsoft SQL Server 2022)
-- Estructura completa + Índices + Usuarios del Equipo + Catálogo (35) + Ventas Base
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
-- 7. CATÁLOGO BASE DE MEDICAMENTOS Y LOTES (MED-001 A MED-005 + ALERTAS HU-07)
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
-- 7B. AMPLIACIÓN DE CATÁLOGO CONSOLIDADO (+30 MEDICAMENTOS: MED-006 A MED-035)
-- ============================================================================
IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-006')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-006', 'Naproxeno Sódico 550mg', 'Naproxeno Sódico', 'Caja x 20 tabletas', 'Farmindustria', 24.00, 50, 10, 0, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-007')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-007', 'Diclofenaco Sódico 50mg', 'Diclofenaco Sódico', 'Caja x 30 tabletas', 'Genfar', 14.50, 60, 15, 0, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-008')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-008', 'Ketorolaco 10mg', 'Ketorolaco Trometamina', 'Caja x 10 tabletas', 'Portugal', 15.00, 45, 10, 1, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-009')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-009', 'Metamizol Sódico 500mg', 'Metamizol Sódico', 'Caja x 20 tabletas', 'Medrock', 16.50, 40, 10, 1, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-010')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-010', 'Celecoxib 200mg', 'Celecoxib', 'Caja x 10 cápsulas', 'Genfar', 28.00, 30, 8, 1, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-011')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-011', 'Ciprofloxacino 500mg', 'Ciprofloxacino', 'Caja x 10 tabletas', 'Genfar', 19.50, 55, 12, 1, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-012')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-012', 'Cefalexina 500mg', 'Cefalexina', 'Caja x 12 cápsulas', 'Portugal', 21.00, 40, 10, 1, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-013')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-013', 'Doxiciclina 100mg', 'Doxiciclina', 'Caja x 10 cápsulas', 'Medrock', 17.50, 35, 10, 1, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-014')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-014', 'Metronidazol 500mg', 'Metronidazol', 'Caja x 20 tabletas', 'Farmindustria', 13.00, 65, 15, 1, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-015')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-015', 'Sulfametoxazol + Trimetoprima 800/160mg', 'Sulfametoxazol / Trimetoprima', 'Caja x 10 tabletas', 'Genfar', 14.00, 45, 10, 1, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-016')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-016', 'Cetirizina 10mg', 'Cetirizina Diclorhidrato', 'Caja x 10 tabletas', 'Genfar', 9.50, 80, 15, 0, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-017')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-017', 'Desloratadina 5mg', 'Desloratadina', 'Caja x 10 tabletas', 'Siegfried', 18.50, 40, 10, 0, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-018')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-018', 'Clorfenamina Maleato 4mg', 'Clorfenamina Maleato', 'Caja x 20 tabletas', 'Portugal', 7.50, 90, 20, 0, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-019')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-019', 'Ambroxol 30mg/5mL Jarabe', 'Ambroxol Clorhidrato', 'Frasco x 120 mL', 'Portugal', 15.50, 35, 8, 0, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-020')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-020', 'Acetilcisteína 600mg', 'Acetilcisteína', 'Caja x 10 sobres efervescentes', 'Bagó', 29.00, 30, 8, 0, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-021')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-021', 'Salbutamol 100mcg Inhalador', 'Salbutamol Sulfato', 'Aerosol x 200 dosis', 'GlaxoSmithKline', 26.50, 25, 6, 1, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-022')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-022', 'Omeprazol 20mg', 'Omeprazol', 'Caja x 14 cápsulas', 'Genfar', 11.00, 100, 20, 0, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-023')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-023', 'Esomeprazol 40mg', 'Esomeprazol Magnésico', 'Caja x 14 tabletas', 'Farmindustria', 27.00, 35, 8, 0, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-024')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-024', 'Simeticona 80mg', 'Simeticona', 'Caja x 20 tabletas masticables', 'Portugal', 12.00, 55, 12, 0, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-025')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-025', 'Hioscina Butilbromuro 10mg', 'Butilbromuro de Hioscina', 'Caja x 20 tabletas', 'Sanofi', 23.50, 40, 10, 0, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-026')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-026', 'Loperamida 2mg', 'Loperamida Clorhidrato', 'Caja x 10 tabletas', 'Genfar', 9.00, 60, 12, 0, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-027')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-027', 'Sales de Rehidratación Oral', 'Cloruro de Sodio + Glucosa + Potasio', 'Caja x 4 sobres', 'Medrock', 10.50, 70, 15, 0, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-028')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-028', 'Losartán Potásico 50mg', 'Losartán Potásico', 'Caja x 30 tabletas', 'Genfar', 22.50, 45, 10, 1, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-029')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-029', 'Enalapril 10mg', 'Enalapril Maleato', 'Caja x 20 tabletas', 'Portugal', 11.50, 50, 12, 1, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-030')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-030', 'Atorvastatina 20mg', 'Atorvastatina Cálcica', 'Caja x 30 tabletas', 'Farmindustria', 32.00, 30, 8, 1, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-031')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-031', 'Metformina 850mg', 'Metformina Clorhidrato', 'Caja x 30 tabletas', 'Genfar', 17.00, 55, 12, 1, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-032')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-032', 'Prednisona 20mg', 'Prednisona', 'Caja x 10 tabletas', 'Medrock', 13.50, 40, 10, 1, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-033')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-033', 'Clotrimazol 1% Crema Tópica', 'Clotrimazol', 'Tubo x 20 g', 'Bayer', 16.00, 45, 10, 0, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-034')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-034', 'Complejo B + Vitamina C', 'Tiamina + Piridoxina + Cianocobalamina', 'Caja x 30 tabletas', 'Farmindustria', 24.50, 60, 15, 0, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.Productos WHERE codigo_producto = 'MED-035')
    INSERT INTO dbo.Productos (codigo_producto, nombre_comercial, principio_activo, presentacion, laboratorio, precio_venta, stock_actual, stock_minimo, requiere_receta, activo)
    VALUES ('MED-035', 'Sulfato Ferroso + Ácido Fólico', 'Sulfato Ferroso / Ácido Fólico', 'Caja x 30 tabletas', 'Portugal', 12.50, 75, 15, 0, 1);
GO

DECLARE @p6  INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-006');
DECLARE @p7  INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-007');
DECLARE @p8  INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-008');
DECLARE @p9  INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-009');
DECLARE @p10 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-010');
DECLARE @p11 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-011');
DECLARE @p12 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-012');
DECLARE @p13 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-013');
DECLARE @p14 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-014');
DECLARE @p15 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-015');
DECLARE @p16 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-016');
DECLARE @p17 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-017');
DECLARE @p18 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-018');
DECLARE @p19 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-019');
DECLARE @p20 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-020');
DECLARE @p21 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-021');
DECLARE @p22 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-022');
DECLARE @p23 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-023');
DECLARE @p24 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-024');
DECLARE @p25 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-025');
DECLARE @p26 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-026');
DECLARE @p27 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-027');
DECLARE @p28 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-028');
DECLARE @p29 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-029');
DECLARE @p30 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-030');
DECLARE @p31 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-031');
DECLARE @p32 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-032');
DECLARE @p33 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-033');
DECLARE @p34 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-034');
DECLARE @p35 INT = (SELECT id_producto FROM dbo.Productos WHERE codigo_producto = 'MED-035');

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-006')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p6, 'LOT-2026-006', 'RS-EN01006', '2027-09-30', 50, 50, 15.50, 24.00);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-007')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p7, 'LOT-2026-007', 'RS-EN01007', '2027-11-30', 60, 60, 9.00, 14.50);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-008')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p8, 'LOT-2026-008', 'RS-EN01008', '2027-08-31', 45, 45, 9.50, 15.00);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-009')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p9, 'LOT-2026-009', 'RS-EN01009', '2027-10-31', 40, 40, 10.50, 16.50);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-010')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p10, 'LOT-2026-010', 'RS-EN01010', '2028-01-31', 30, 30, 18.00, 28.00);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-011')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p11, 'LOT-2026-011', 'RS-EN01011', '2027-12-31', 55, 55, 12.00, 19.50);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-012')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p12, 'LOT-2026-012', 'RS-EN01012', '2027-07-31', 40, 40, 13.50, 21.00);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-013')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p13, 'LOT-2026-013', 'RS-EN01013', '2027-09-30', 35, 35, 11.00, 17.50);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-014')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p14, 'LOT-2026-014', 'RS-EN01014', '2028-02-28', 65, 65, 8.00, 13.00);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-015')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p15, 'LOT-2026-015', 'RS-EN01015', '2027-11-30', 45, 45, 8.50, 14.00);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-016')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p16, 'LOT-2026-016', 'RS-EN01016', '2028-03-31', 80, 80, 5.50, 9.50);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-017')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p17, 'LOT-2026-017', 'RS-EN01017', '2028-01-31', 40, 40, 11.50, 18.50);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-018')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p18, 'LOT-2026-018', 'RS-EN01018', '2027-10-31', 90, 90, 4.20, 7.50);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-019')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p19, 'LOT-2026-019', 'RS-EN01019', '2027-08-31', 35, 35, 9.80, 15.50);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-020')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p20, 'LOT-2026-020', 'RS-EN01020', '2027-12-31', 30, 30, 19.00, 29.00);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-021')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p21, 'LOT-2026-021', 'RS-EN01021', '2028-04-30', 25, 25, 17.50, 26.50);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-022')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p22, 'LOT-2026-022', 'RS-EN01022', '2028-03-31', 100, 100, 6.50, 11.00);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-023')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p23, 'LOT-2026-023', 'RS-EN01023', '2027-11-30', 35, 35, 17.50, 27.00);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-024')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p24, 'LOT-2026-024', 'RS-EN01024', '2027-09-30', 55, 55, 7.20, 12.00);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-025')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p25, 'LOT-2026-025', 'RS-EN01025', '2028-02-28', 40, 40, 15.00, 23.50);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-026')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p26, 'LOT-2026-026', 'RS-EN01026', '2027-10-31', 60, 60, 5.20, 9.00);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-027')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p27, 'LOT-2026-027', 'RS-EN01027', '2028-05-31', 70, 70, 6.00, 10.50);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-028')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p28, 'LOT-2026-028', 'RS-EN01028', '2028-01-31', 45, 45, 14.00, 22.50);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-029')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p29, 'LOT-2026-029', 'RS-EN01029', '2027-12-31', 50, 50, 6.80, 11.50);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-030')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p30, 'LOT-2026-030', 'RS-EN01030', '2028-03-31', 30, 30, 20.50, 32.00);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-031')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p31, 'LOT-2026-031', 'RS-EN01031', '2028-02-28', 55, 55, 10.50, 17.00);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-032')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p32, 'LOT-2026-032', 'RS-EN01032', '2027-08-31', 40, 40, 8.20, 13.50);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-033')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p33, 'LOT-2026-033', 'RS-EN01033', '2027-11-30', 45, 45, 10.00, 16.00);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-034')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p34, 'LOT-2026-034', 'RS-EN01034', '2028-04-30', 60, 60, 15.50, 24.50);

IF NOT EXISTS (SELECT 1 FROM dbo.Lotes WHERE numero_lote = 'LOT-2026-035')
    INSERT INTO dbo.Lotes (id_producto, numero_lote, registro_sanitario, fecha_vencimiento, cantidad_inicial, cantidad_actual, precio_compra, precio_venta)
    VALUES (@p35, 'LOT-2026-035', 'RS-EN01035', '2028-05-31', 75, 75, 7.50, 12.50);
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