export function formatearMontoTicket(monto, simboloMoneda = 'S/') {
  if (monto === null || monto === undefined || (typeof monto === 'string' && !monto.trim())) {
    throw new TypeError('El importe del ticket debe ser un número no negativo.');
  }
  const valor = Number(monto);
  if (!Number.isFinite(valor) || valor < 0) {
    throw new TypeError('El importe del ticket debe ser un número no negativo.');
  }
  if (typeof simboloMoneda !== 'string' || !simboloMoneda.trim()) {
    throw new TypeError('El símbolo de moneda del ticket es inválido.');
  }
  return `${simboloMoneda} ${valor.toFixed(2)}`;
}

export function formatearFechaHoraTicket(fechaHora) {
  if (typeof fechaHora !== 'string') {
    throw new TypeError('La fecha y hora del ticket debe ser una cadena ISO válida.');
  }
  const fecha = new Date(fechaHora);
  if (Number.isNaN(fecha.getTime())) {
    throw new TypeError('La fecha y hora del ticket debe ser una cadena ISO válida.');
  }
  return new Intl.DateTimeFormat('es-PE', {
    dateStyle: 'short',
    timeStyle: 'short',
  }).format(fecha);
}
