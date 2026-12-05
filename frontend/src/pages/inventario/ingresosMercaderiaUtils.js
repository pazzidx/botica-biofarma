export const INITIAL_INGRESO_FORM = {
  idProducto: '',
  numeroLote: '',
  cantidadBuenEstado: '',
  fechaVencimiento: '',
  cantidadFaltante: '',
  observacionFaltantes: '',
};

export const MENSAJE_VIGENCIA_MINIMA_6_MESES =
  'Operación rechazada: El lote debe tener al menos 6 meses de vigencia para ser recibido.';

export function fechaHoyISO(referencia = new Date()) {
  const offset = referencia.getTimezoneOffset();
  return new Date(referencia.getTime() - offset * 60000).toISOString().slice(0, 10);
}

/**
 * Calcula la fecha límite exacta de 6 meses desde {@code hoyIso} (YYYY-MM-DD).
 * Un lote debe tener fecha de vencimiento estrictamente posterior a esta fecha.
 */
export function fechaLimiteSeisMesesISO(hoyIso = fechaHoyISO()) {
  const [anio, mes, dia] = hoyIso.split('-').map(Number);
  const fecha = new Date(Date.UTC(anio, mes - 1 + 6, dia));
  // Ajuste de fin de mes (ej. 31 ago + 6 meses -> 28/29 feb)
  const mesEsperado = (mes - 1 + 6) % 12;
  if (fecha.getUTCMonth() !== mesEsperado) {
    fecha.setUTCDate(0);
  }
  return fecha.toISOString().slice(0, 10);
}

/**
 * Fecha mínima seleccionable en el calendario HTML (hoy + 6 meses + 1 día).
 */
export function fechaMinimaVencimientoISO(hoyIso = fechaHoyISO()) {
  const limite = fechaLimiteSeisMesesISO(hoyIso);
  const [anio, mes, dia] = limite.split('-').map(Number);
  const siguiente = new Date(Date.UTC(anio, mes - 1, dia + 1));
  return siguiente.toISOString().slice(0, 10);
}

/**
 * Extrae la unidad comercial en plural a partir de la presentación del medicamento.
 */
export function extraerUnidadComercial(presentacion) {
  const texto = (presentacion || '').trim().toLowerCase();
  if (texto.startsWith('caja')) return 'Cajas';
  if (texto.startsWith('frasco')) return 'Frascos';
  if (texto.startsWith('tubo')) return 'Tubos';
  if (texto.startsWith('sobre')) return 'Sobres';
  if (texto.startsWith('blister') || texto.startsWith('blíster')) return 'Blísters';
  if (texto.startsWith('ampolla')) return 'Ampollas';
  return 'Unidades';
}

export function validarFormularioIngreso(
  form,
  { requerirProducto = true, hoyIso = fechaHoyISO() } = {}
) {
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

  const limite6Meses = fechaLimiteSeisMesesISO(hoyIso);
  if (!form.fechaVencimiento) {
    errors.fechaVencimiento = 'La fecha de vencimiento es obligatoria.';
  } else if (form.fechaVencimiento <= limite6Meses) {
    errors.fechaVencimiento = MENSAJE_VIGENCIA_MINIMA_6_MESES;
  }

  let faltanteNumerico = 0;
  if (form.cantidadFaltante !== '') {
    const faltante = Number(form.cantidadFaltante);
    if (!Number.isInteger(faltante) || faltante < 0) {
      errors.cantidadFaltante = 'Ingrese un entero mayor o igual a 0.';
    } else {
      faltanteNumerico = faltante;
    }
  }

  const obs = form.observacionFaltantes.trim();
  if (faltanteNumerico > 0 && !obs) {
    errors.observacionFaltantes =
      'Debe ingresar una observación cuando existen unidades faltantes o dañadas.';
  } else if (obs.length > 255) {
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

/**
 * Filtra un registro por rango rápido de fecha (hoy, semana, mes, todas).
 */
export function coincideRangoFecha(fechaIso, rango, hoyIso = fechaHoyISO()) {
  if (!rango || rango === 'todas') return true;
  if (!fechaIso) return false;
  const soloFecha = String(fechaIso).slice(0, 10);
  if (rango === 'hoy') {
    return soloFecha === hoyIso;
  }
  const [anio, mes, dia] = hoyIso.split('-').map(Number);
  if (rango === 'semana') {
    const hace7 = new Date(Date.UTC(anio, mes - 1, dia - 6)).toISOString().slice(0, 10);
    return soloFecha >= hace7 && soloFecha <= hoyIso;
  }
  if (rango === 'mes') {
    return soloFecha.slice(0, 7) === hoyIso.slice(0, 7);
  }
  return true;
}
