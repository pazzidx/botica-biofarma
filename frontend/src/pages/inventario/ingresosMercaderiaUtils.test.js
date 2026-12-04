import assert from 'node:assert/strict';
import test from 'node:test';
import {
  formatearFechaHoraIngreso,
  formatearFechaSoloDia,
  INITIAL_INGRESO_FORM,
  validarFormularioIngreso,
} from './ingresosMercaderiaUtils.js';

function ingresoValido(override = {}) {
  return {
    idProducto: '10',
    numeroLote: 'LOT-2026-01',
    cantidadBuenEstado: '25',
    fechaVencimiento: '2027-06-30',
    cantidadFaltante: '',
    observacionFaltantes: '',
    ...override,
  };
}

test('validarFormularioIngreso acepta un ingreso valido y omite idProducto si requerirProducto es false', () => {
  assert.deepEqual(validarFormularioIngreso(ingresoValido(), { hoyIso: '2026-12-04' }), {});
  assert.deepEqual(
    validarFormularioIngreso(ingresoValido({ idProducto: '' }), {
      requerirProducto: false,
      hoyIso: '2026-12-04',
    }),
    {},
  );
});

test('validarFormularioIngreso reporta campos obligatorios y fecha no posterior a hoy', () => {
  const errores = validarFormularioIngreso(INITIAL_INGRESO_FORM, { hoyIso: '2026-12-04' });
  assert.deepEqual(Object.keys(errores).sort(), [
    'cantidadBuenEstado',
    'fechaVencimiento',
    'idProducto',
    'numeroLote',
  ]);

  const errFecha = validarFormularioIngreso(ingresoValido({ fechaVencimiento: '2026-12-04' }), {
    hoyIso: '2026-12-04',
  });
  assert.equal(errFecha.fechaVencimiento, 'Debe ser posterior a la fecha actual.');
});

test('validarFormularioIngreso valida faltantes enteros >= 0 y limite de observacion (255)', () => {
  assert.equal(
    validarFormularioIngreso(ingresoValido({ cantidadFaltante: '-1' }), { hoyIso: '2026-12-04' })
      .cantidadFaltante,
    'Ingrese un entero mayor o igual a 0.',
  );
  assert.equal(
    validarFormularioIngreso(ingresoValido({ observacionFaltantes: 'x'.repeat(256) }), {
      hoyIso: '2026-12-04',
    }).observacionFaltantes,
    'Máximo 255 caracteres.',
  );
});

test('formatearFechaSoloDia y formatearFechaHoraIngreso conservan exactamente el formato y manejo de errores', () => {
  assert.equal(formatearFechaSoloDia('2027-06-30'), '30/06/2027');
  assert.equal(formatearFechaSoloDia(''), '—');
  assert.equal(formatearFechaSoloDia('sin-guiones'), 'sin-guiones');

  assert.equal(formatearFechaHoraIngreso(null), '—');
  assert.equal(formatearFechaHoraIngreso('no-es-fecha'), 'no-es-fecha');
});
