export const INITIAL_INGRESO_FORM = {
  idProducto: '',
  numeroLote: '',
  cantidadBuenEstado: '',
  fechaVencimiento: '',
  cantidadFaltante: '',
  observacionFaltantes: '',
};

export function fechaHoyISO() {
  const hoy = new Date();
  const offset = hoy.getTimezoneOffset();
  return new Date(hoy.getTime() - offset * 60000).toISOString().slice(0, 10);
}

export function validarFormularioIngreso(form, { requerirProducto = true, hoyIso = fechaHoyISO() } = {}) {
  const errors = {};

  if (requerirProducto && !form.idProducto) {
    errors.idProducto = 'Seleccione un medicamento activo.';
  }

  const numeroLote = form.numeroLote.trim();
  if (!numeroLote) {
    errors.numeroLote = 'El número de lote es obligatorio.';
  } else if (numeroLote.length > 50) {
    errors.numeroLote = 'Máximo 50 caracteres.';
  }

  const cantidad = Number(form.cantidadBuenEstado);
  if (form.cantidadBuenEstado === '' || !Number.isInteger(cantidad) || cantidad <= 0) {
    errors.cantidadBuenEstado = 'Ingrese una cantidad entera mayor a 0.';
  }

  if (!form.fechaVencimiento) {
    errors.fechaVencimiento = 'La fecha de vencimiento es obligatoria.';
  } else if (form.fechaVencimiento <= hoyIso) {
    errors.fechaVencimiento = 'Debe ser posterior a la fecha actual.';
  }

  if (form.cantidadFaltante !== '') {
    const faltante = Number(form.cantidadFaltante);
    if (!Number.isInteger(faltante) || faltante < 0) {
      errors.cantidadFaltante = 'Ingrese un entero mayor o igual a 0.';
    }
  }

  if (form.observacionFaltantes.trim().length > 255) {
    errors.observacionFaltantes = 'Máximo 255 caracteres.';
  }

  return errors;
}

export function formatearFechaSoloDia(valor) {
  if (!valor) return '—';
  const [anio, mes, dia] = String(valor).split('-');
  if (!anio || !mes || !dia) return valor;
  return `${dia}/${mes}/${anio}`;
}

export function formatearFechaHoraIngreso(valor) {
  if (!valor) return '—';
  const fecha = new Date(valor);
  if (Number.isNaN(fecha.getTime())) return valor;
  return fecha.toLocaleString('es-PE', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}
