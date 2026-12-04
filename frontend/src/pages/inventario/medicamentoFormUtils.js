export const INITIAL_MEDICAMENTO_FORM = {
  codigoProducto: '',
  nombreComercial: '',
  principioActivo: '',
  presentacion: '',
  laboratorio: '',
  precioVenta: '',
  stockMinimo: '5',
  requiereReceta: false,
};

const CODIGO_REGEX = /^[A-Za-z0-9._-]+$/;

/**
 * Valida los campos del formulario de catálogo de medicamentos (HU-04).
 */
export function validarMedicamentoForm(form, isEditing = false) {
  const errors = {};

  if (!isEditing) {
    const codigo = form.codigoProducto.trim();
    if (!codigo) {
      errors.codigoProducto = 'El código del medicamento es obligatorio.';
    } else if (codigo.length < 2 || codigo.length > 30) {
      errors.codigoProducto = 'Debe tener entre 2 y 30 caracteres.';
    } else if (!CODIGO_REGEX.test(codigo)) {
      errors.codigoProducto = 'Solo letras, números, punto, guion y guion bajo.';
    }
  }

  if (!form.nombreComercial.trim()) {
    errors.nombreComercial = 'El nombre comercial es obligatorio.';
  } else if (form.nombreComercial.trim().length > 150) {
    errors.nombreComercial = 'Máximo 150 caracteres.';
  }

  if (!form.principioActivo.trim()) {
    errors.principioActivo = 'El principio activo es obligatorio.';
  } else if (form.principioActivo.trim().length > 150) {
    errors.principioActivo = 'Máximo 150 caracteres.';
  }

  if (!form.presentacion.trim()) {
    errors.presentacion = 'La presentación es obligatoria.';
  } else if (form.presentacion.trim().length > 80) {
    errors.presentacion = 'Máximo 80 caracteres.';
  }

  if (form.laboratorio.trim().length > 100) {
    errors.laboratorio = 'Máximo 100 caracteres.';
  }

  const precio = Number(form.precioVenta);
  if (form.precioVenta === '' || Number.isNaN(precio) || precio <= 0) {
    errors.precioVenta = 'El precio unitario debe ser mayor a 0.';
  }

  const stockMin = Number(form.stockMinimo);
  if (form.stockMinimo === '' || !Number.isInteger(stockMin) || stockMin < 0) {
    errors.stockMinimo = 'El stock mínimo debe ser un entero mayor o igual a 0.';
  }

  return errors;
}

/**
 * Normaliza los valores del formulario hacia el DTO esperado por /api/v1/medicamentos.
 */
export function construirPayloadMedicamento(form, { includeCodigo = false } = {}) {
  const payload = {
    nombreComercial: form.nombreComercial.trim(),
    principioActivo: form.principioActivo.trim(),
    presentacion: form.presentacion.trim(),
    laboratorio: form.laboratorio.trim() || null,
    precioVenta: Number(form.precioVenta),
    stockMinimo: Number(form.stockMinimo),
    requiereReceta: Boolean(form.requiereReceta),
  };

  if (includeCodigo) {
    payload.codigoProducto = form.codigoProducto.trim();
  }

  return payload;
}

/**
 * Filtra el catálogo de medicamentos por código, nombre comercial o principio activo.
 */
export function filtrarMedicamentos(medicamentos, searchTerm) {
  const query = searchTerm.trim().toLowerCase();
  if (!query) return medicamentos;
  return medicamentos.filter(
    (item) =>
      (item.codigoProducto || '').toLowerCase().includes(query) ||
      (item.nombreComercial || '').toLowerCase().includes(query) ||
      (item.principioActivo || '').toLowerCase().includes(query)
  );
}

/**
 * Mapea un medicamento del catálogo al estado editable del formulario.
 */
export function mapearMedicamentoAFormulario(med) {
  return {
    codigoProducto: med.codigoProducto,
    nombreComercial: med.nombreComercial,
    principioActivo: med.principioActivo || '',
    presentacion: med.presentacion,
    laboratorio: med.laboratorio || '',
    precioVenta: String(med.precioVenta),
    stockMinimo: String(med.stockMinimo),
    requiereReceta: Boolean(med.requiereReceta),
  };
}
