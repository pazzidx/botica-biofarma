export function obtenerFechaHoyIso(fechaBase = new Date()) {
  const year = fechaBase.getFullYear();
  const month = String(fechaBase.getMonth() + 1).padStart(2, '0');
  const day = String(fechaBase.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

export function formatearFechaDisplay(fechaIso) {
  if (!fechaIso || typeof fechaIso !== 'string') {
    return '—';
  }
  const [anio, mes, dia] = fechaIso.split('-');
  if (!anio || !mes || !dia) {
    return fechaIso;
  }
  return `${dia}/${mes}/${anio}`;
}

export function formatearMonedaSoles(monto) {
  const valor = Number(monto ?? 0);
  if (!Number.isFinite(valor)) {
    return 'S/ 0.00';
  }
  return `S/ ${valor.toFixed(2)}`;
}

export function obtenerClaseEstadoStock(estado) {
  if (estado === 'Agotado') return 'estado-agotado';
  if (estado === 'Stock Bajo') return 'estado-bajo';
  return 'estado-normal';
}

export function filtrarInventarioCierre(items, terminoBusqueda, filtroEstado) {
  const lista = Array.isArray(items) ? items : [];
  const termino = (terminoBusqueda || '').trim().toLowerCase();

  return lista.filter((item) => {
    if (filtroEstado && filtroEstado !== 'TODOS' && item.estado !== filtroEstado) {
      return false;
    }
    if (!termino) {
      return true;
    }
    return (
      (item.codigo || '').toLowerCase().includes(termino) ||
      (item.nombre || '').toLowerCase().includes(termino) ||
      (item.presentacion || '').toLowerCase().includes(termino)
    );
  });
}
