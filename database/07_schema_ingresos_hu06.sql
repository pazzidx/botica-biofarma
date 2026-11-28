-- ============================================================================
-- SCRIPT: 07_schema_ingresos_hu06.sql
-- PROYECTO: Botica Biofarma
-- HISTORIA DE USUARIO: HU-06 (EP-02) - Registro de ingresos de mercaderia con
--                      lotes, vencimientos y faltantes.
-- OBJETIVO:
--   1. Relajar las columnas de Lotes que el formulario de HU-06 no captura
--      (registro sanitario y precios) sin perder los datos existentes.
--   2. Crear la tabla ingresos_inventario alineada al esquema real del backend
--      (Productos / Lotes / Usuarios), no al esquema legado de medicamentos.
-- NOTA IMPORTANTE:
--   NO ejecutar database/01_schema_completo.sql. El backend mapea Productos,
--   Lotes, Ventas y DetalleVentas (Sprint 1) y valida con ddl-auto=validate.
-- ORDEN DE EJECUCION: 03 -> 04 -> 07 -> 06 -> 05 (seed opcional)
-- ============================================================================

USE DB_BoticaBiofarma;
GO

IF OBJECT_ID(N'dbo.Lotes', N'U') IS NULL
BEGIN
    ;THROW 51001, 'No existe la tabla dbo.Lotes. Ejecute primero el esquema del Sprint 1.', 1;
END
GO

-- ----------------------------------------------------------------------------
-- 1. Relajar columnas de Lotes no capturadas por el formulario de HU-06
-- ----------------------------------------------------------------------------
IF EXISTS (
    SELECT 1
    FROM sys.columns
    WHERE object_id = OBJECT_ID(N'dbo.Lotes')
      AND name = N'registro_sanitario'
      AND is_nullable = 0
)
BEGIN
    ALTER TABLE dbo.Lotes ALTER COLUMN registro_sanitario VARCHAR(50) NULL;
END
GO

IF EXISTS (
    SELECT 1
    FROM sys.columns
    WHERE object_id = OBJECT_ID(N'dbo.Lotes')
      AND name = N'precio_compra'
      AND is_nullable = 0
)
BEGIN
    ALTER TABLE dbo.Lotes ALTER COLUMN precio_compra DECIMAL(10,2) NULL;
END
GO

IF EXISTS (
    SELECT 1
    FROM sys.columns
    WHERE object_id = OBJECT_ID(N'dbo.Lotes')
      AND name = N'precio_venta'
      AND is_nullable = 0
)
BEGIN
    ALTER TABLE dbo.Lotes ALTER COLUMN precio_venta DECIMAL(10,2) NULL;
END
GO

-- ----------------------------------------------------------------------------
-- 2. Validar compatibilidad con una version previa incompatible
-- ----------------------------------------------------------------------------
IF OBJECT_ID(N'dbo.ingresos_inventario', N'U') IS NOT NULL
   AND COL_LENGTH(N'dbo.ingresos_inventario', N'id_producto') IS NULL
BEGIN
    ;THROW 51002, 'La tabla dbo.ingresos_inventario existe con un esquema incompatible (id_medicamento). Eliminela y vuelva a ejecutar este script.', 1;
END
GO

-- ----------------------------------------------------------------------------
-- 3. Tabla de ingresos de mercaderia (HU-06)
-- ----------------------------------------------------------------------------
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

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'ix_ingresos_fecha'
      AND object_id = OBJECT_ID(N'dbo.ingresos_inventario')
)
BEGIN
    CREATE INDEX ix_ingresos_fecha
        ON dbo.ingresos_inventario(fecha_ingreso DESC, id_ingreso DESC);
END
GO
