import httpClient from './httpClient';
import { listarMedicamentos } from './medicamentosApi';

/**
 * Obtiene los medicamentos activos del catálogo para el formulario de ingresos (HU-06).
 */
export async function listarMedicamentosActivos() {
  return listarMedicamentos(true);
}

/**
 * Registra un ingreso de mercadería con lote, vencimiento y faltantes (HU-06).
 * @param {Object} payload Datos del ingreso
 */
export async function registrarIngreso(payload) {
  const { data } = await httpClient.post('/api/v1/inventario/ingresos', payload);
  return data;
}

/**
 * Obtiene el historial de ingresos ordenado del más reciente al más antiguo (HU-06).
 */
export async function listarIngresos() {
  const { data } = await httpClient.get('/api/v1/inventario/ingresos');
  return data;
}

/**
 * Obtiene el consolidado de alertas preventivas de stock mínimo y lotes próximos a vencer (HU-07).
 */
export async function obtenerAlertasInventario() {
  const { data } = await httpClient.get('/api/v1/inventario/alertas');
  return data;
}
