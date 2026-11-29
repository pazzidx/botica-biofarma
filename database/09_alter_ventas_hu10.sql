USE DB_BoticaBiofarma;
GO

IF COL_LENGTH('dbo.Ventas', 'codigo_receta') IS NULL
BEGIN
    ALTER TABLE dbo.Ventas ADD codigo_receta NVARCHAR(50) NULL;
END
GO

IF COL_LENGTH('dbo.Ventas', 'observacion_receta') IS NULL
BEGIN
    ALTER TABLE dbo.Ventas ADD observacion_receta NVARCHAR(255) NULL;
END
GO
