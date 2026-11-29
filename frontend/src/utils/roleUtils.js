/**
 * Convierte el código interno de rol del backend a su etiqueta visible en masculino.
 */
export function formatearRol(rol) {
  if (rol === 'ADMINISTRADORA') return 'ADMINISTRADOR';
  if (rol === 'TRABAJADORA') return 'TRABAJADOR';
  return rol || 'USUARIO';
}
