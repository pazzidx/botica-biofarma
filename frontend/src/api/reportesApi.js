import httpClient from './httpClient';

/**
 * Obtiene el reporte diario consolidado de ventas e inventario para una fecha dada (HU-12).
 * Solo accesible para usuarios con rol ADMINISTRADORA.
 * @param {string} [fecha] Fecha calendario en formato YYYY-MM-DD (opcional; por defecto hoy en servidor)
 */
export async function obtenerReporteDiario(fecha) {
  const params = fecha ? { fecha } : undefined;
  const { data } = await httpClient.get('/api/v1/reportes/diario', { params });
  return data;
}
