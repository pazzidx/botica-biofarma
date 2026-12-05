import assert from 'node:assert/strict';
import test from 'node:test';
import {
  coincideRangoFecha,
  extraerUnidadComercial,
  fechaLimiteSeisMesesISO,
  fechaMinimaVencimientoISO,
  formatearFechaHoraIngreso,
  formatearFechaSoloDia,
  INITIAL_INGRESO_FORM,
  MENSAJE_VIGENCIA_MINIMA_6_MESES,
  validarFormularioIngreso,
} from './ingresosMercaderiaUtils.js';

function ingresoValido(override = {}) {
  return {
    idProducto: '10',
    numeroLote: 'LOT-2026-01',
    cantidadBuenEstado: '25',
    fechaVencimiento: '2027-07-01',
    cantidadFaltante: '',
    observacionFaltantes: '',
    ...override,
  };
}

test('validarFormularioIngreso acepta un ingreso con mas de 6 meses de vigencia', () => {
  assert.deepEqual(validarFormularioIngreso(ingresoValido(), { hoyIso: '2026-12-04' }), {});
  assert.deepEqual(
    validarFormularioIngreso(ingresoValido({ idProducto: '' }), {
      requerirProducto: false,
      hoyIso: '2026-12-04',
    }),
    {},
  );
});

test('validarFormularioIngreso rechaza fechas anteriores, iguales o menores a 6 meses con mensaje exacto', () => {
  const errores = validarFormularioIngreso(INITIAL_INGRESO_FORM, { hoyIso: '2026-12-04' });
  assert.deepEqual(Object.keys(errores).sort(), [
    'cantidadBuenEstado',
    'fechaVencimiento',
    'idProducto',
    'numeroLote',
  ]);

  assert.equal(fechaLimiteSeisMesesISO('2026-12-04'), '2027-06-04');
  assert.equal(fechaMinimaVencimientoISO('2026-12-04'), '2027-06-05');

  for (const fecha of ['2026-12-04', '2027-03-10', '2027-06-04']) {
    const errFecha = validarFormularioIngreso(ingresoValido({ fechaVencimiento: fecha }), {
      hoyIso: '2026-12-04',
    });
    assert.equal(errFecha.fechaVencimiento, MENSAJE_VIGENCIA_MINIMA_6_MESES);
  }

  assert.equal(
    validarFormularioIngreso(ingresoValido({ fechaVencimiento: '2027-06-05' }), {
      hoyIso: '2026-12-04',
    }).fechaVencimiento,
    undefined,
  );
});

test('validarFormularioIngreso exige observacion obligatoria si cantidadFaltante > 0', () => {
  const errSinObs = validarFormularioIngreso(
    ingresoValido({ cantidadFaltante: '2', observacionFaltantes: '   ' }),
    { hoyIso: '2026-12-04' },
  );
  assert.equal(
    errSinObs.observacionFaltantes,
    'Debe ingresar una observación cuando existen unidades faltantes o dañadas.',
  );

  assert.deepEqual(
    validarFormularioIngreso(
      ingresoValido({ cantidadFaltante: '2', observacionFaltantes: '2 cajas dañadas' }),
      { hoyIso: '2026-12-04' },
    ),
    {},
  );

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

test('extraerUnidadComercial deriva la unidad comercial desde la presentacion', () => {
  assert.equal(extraerUnidadComercial('Caja x 20 tabletas'), 'Cajas');
  assert.equal(extraerUnidadComercial('Frasco x 120 mL'), 'Frascos');
  assert.equal(extraerUnidadComercial('Tubo x 30g'), 'Tubos');
  assert.equal(extraerUnidadComercial('Sobre x 10g'), 'Sobres');
  assert.equal(extraerUnidadComercial('Unidad'), 'Unidades');
  assert.equal(extraerUnidadComercial(''), 'Unidades');
});

test('coincideRangoFecha filtra hoy, semana, mes y todas correctamente', () => {
  assert.equal(coincideRangoFecha('2026-12-04T09:00:00', 'hoy', '2026-12-04'), true);
  assert.equal(coincideRangoFecha('2026-12-03T09:00:00', 'hoy', '2026-12-04'), false);
  assert.equal(coincideRangoFecha('2026-11-30T09:00:00', 'semana', '2026-12-04'), true);
  assert.equal(coincideRangoFecha('2026-12-01T09:00:00', 'mes', '2026-12-04'), true);
  assert.equal(coincideRangoFecha('2026-11-30T09:00:00', 'mes', '2026-12-04'), false);
  assert.equal(coincideRangoFecha('2025-01-01T09:00:00', 'todas', '2026-12-04'), true);
});

test('formatearFechaSoloDia y formatearFechaHoraIngreso conservan exactamente el formato y manejo de errores', () => {
  assert.equal(formatearFechaSoloDia('2027-06-30'), '30/06/2027');
  assert.equal(formatearFechaSoloDia(''), '—');
  assert.equal(formatearFechaSoloDia('sin-guiones'), 'sin-guiones');

  assert.equal(formatearFechaHoraIngreso(null), '—');
  assert.equal(formatearFechaHoraIngreso('no-es-fecha'), 'no-es-fecha');
});
