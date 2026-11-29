import httpClient from './httpClient';

export async function buscarDisponibilidadVenta(termino, signal) {
  const { data } = await httpClient.get('/api/v1/ventas/disponibilidad', {
    params: { termino },
    signal,
  });
  return data;
}

export async function registrarVenta(items, constancia) {
  const { data } = await httpClient.post('/api/v1/ventas', { items, ...constancia });
  return data;
}

/**
 * Consulta el historial de ventas.
 * El servidor determina identidad y rol directamente desde el token JWT.
 */
export async function listarHistorialVentas() {
  const response = await httpClient.get('/api/v1/ventas/historial');
  return response.data;
}

/**
 * Consulta el detalle completo de una venta por su identificador.
 */
export async function obtenerDetalleVenta(idVenta) {
  const response = await httpClient.get(`/api/v1/ventas/${idVenta}`);
  return response.data;
}

/**
 * Consulta el ticket persistido de una venta; esta operación no registra ni modifica ventas.
 */
export async function obtenerTicketVenta(idVenta) {
  const response = await httpClient.get(`/api/v1/ventas/${idVenta}/ticket`);
  return response.data;
}
