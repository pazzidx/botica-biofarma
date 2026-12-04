/**
 * Formatea una fecha ISO con estilo corto de fecha y hora en es-PE.
 * Usado de forma idéntica en UsuariosPage e HistorialVentasPage.
 */
export function formatearFechaHoraCorta(fechaIso) {
  if (!fechaIso) return '—';
  const fecha = new Date(fechaIso);
  if (Number.isNaN(fecha.getTime())) return '—';
  return new Intl.DateTimeFormat('es-PE', {
    dateStyle: 'short',
    timeStyle: 'short',
  }).format(fecha);
}
