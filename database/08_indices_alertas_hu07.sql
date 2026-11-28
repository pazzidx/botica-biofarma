-- ============================================================================
-- SCRIPT: 08_indices_alertas_hu07.sql
-- PROYECTO: Botica Biofarma
-- HISTORIA DE USUARIO: HU-07 - Alertas preventivas de stock minimo y vencimientos
-- OBJETIVO: Optimizar la consulta de lotes con existencias positivas ordenados
--           por fecha de vencimiento.
-- ============================================================================

USE DB_BoticaBiofarma;
GO

IF OBJECT_ID(N'dbo.Lotes', N'U') IS NOT NULL
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM sys.indexes
        WHERE name = N'IX_Lotes_Vencimiento_Stock'
          AND object_id = OBJECT_ID(N'dbo.Lotes')
    )
    BEGIN
        CREATE NONCLUSTERED INDEX IX_Lotes_Vencimiento_Stock
            ON dbo.Lotes (fecha_vencimiento ASC, cantidad_actual)
            INCLUDE (id_producto, numero_lote);
    END
END
GO
