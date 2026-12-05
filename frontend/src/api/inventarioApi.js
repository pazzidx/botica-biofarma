import httpClient from './httpClient';
import { buscarDisponibilidadMedicamentos, listarMedicamentos } from './medicamentosApi';

/**
 * Obtiene los medicamentos activos del catálogo para el formulario de ingresos (HU-06).
 */
export async function listarMedicamentosActivos() {
  return listarMedicamentos(true);
}

/**
 * Obtiene los medicamentos activos junto con su stock actual para mostrar en el selector de HU-06.
 */
export async function listarDisponibilidadActivos() {
  return buscarDisponibilidadMedicamentos(undefined);
}

/**
 * Registra un ingreso de mercadería (existente o nuevo medicamento atómico) (HU-06).
 * @param {Object} payload Datos del ingreso
 */
export async function registrarIngreso(payload) {
  const { data } = await httpClient.post('/api/v1/ingresos', payload);
  return data;
}

/**
 * Obtiene el historial de ingresos ordenado del más reciente al más antiguo (HU-06).
 */
export async function listarIngresos() {
  const { data } = await httpClient.get('/api/v1/ingresos');
  return data;
}

/**
 * Obtiene los KPIs reales del día actual para la cabecera de HU-06.
 */
export async function obtenerResumenIngresosHoy() {
  const { data } = await httpClient.get('/api/v1/ingresos/resumen-hoy');
  return data;
}

/**
 * Obtiene los lotes con stock positivo ordenados por FEFO (fecha de vencimiento ascendente) (HU-06).
 */
export async function listarLotesFefo() {
  const { data } = await httpClient.get('/api/v1/lotes/fefo');
  return data;
}

/**
 * Obtiene el consolidado de alertas preventivas de stock mínimo y lotes próximos a vencer (HU-07).
 */
export async function obtenerAlertasInventario() {
  const { data } = await httpClient.get('/api/v1/inventario/alertas');
  return data;
}
