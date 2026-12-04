import assert from 'node:assert/strict';
import test from 'node:test';
import {
  construirPayloadMedicamento,
  filtrarMedicamentos,
  INITIAL_MEDICAMENTO_FORM,
  mapearMedicamentoAFormulario,
  validarMedicamentoForm,
} from './medicamentoFormUtils.js';

// Pruebas de caracterizacion/regresion (escritas despues de la implementacion, Fase 2):
// fijan las validaciones y la normalizacion actuales del formulario de catalogo (HU-04).

function formValido(sobrescribir = {}) {
  return {
    codigoProducto: 'MED-001',
    nombreComercial: 'Paracetamol 500mg',
    principioActivo: 'Paracetamol',
    presentacion: 'Caja x 20 tabletas',
    laboratorio: 'Genfar',
    precioVenta: '12.50',
    stockMinimo: '5',
    requiereReceta: false,
    ...sobrescribir,
  };
}

// ---------------------------------------------------------------- INITIAL_MEDICAMENTO_FORM

test('el formulario inicial tiene stock minimo 5 y receta desactivada', () => {
  assert.equal(INITIAL_MEDICAMENTO_FORM.stockMinimo, '5');
  assert.equal(INITIAL_MEDICAMENTO_FORM.requiereReceta, false);
  assert.equal(INITIAL_MEDICAMENTO_FORM.codigoProducto, '');
});

test('el formulario inicial vacio solo reporta los campos obligatorios sin valor por defecto', () => {
  const errores = validarMedicamentoForm(INITIAL_MEDICAMENTO_FORM);
  assert.deepEqual(Object.keys(errores).sort(), [
    'codigoProducto',
    'nombreComercial',
    'precioVenta',
    'presentacion',
    'principioActivo',
  ]);
  assert.equal(errores.stockMinimo, undefined);
  assert.equal(errores.laboratorio, undefined);
});

// ---------------------------------------------------------------- validarMedicamentoForm: caso valido

test('un formulario completo y valido no produce errores', () => {
  assert.deepEqual(validarMedicamentoForm(formValido()), {});
});

test('el laboratorio es opcional (vacio o solo espacios es valido)', () => {
  assert.deepEqual(validarMedicamentoForm(formValido({ laboratorio: '' })), {});
  assert.deepEqual(validarMedicamentoForm(formValido({ laboratorio: '   ' })), {});
});

// ---------------------------------------------------------------- codigo del producto

test('codigo vacio o con solo espacios es obligatorio', () => {
  assert.equal(
    validarMedicamentoForm(formValido({ codigoProducto: '' })).codigoProducto,
    'El código del medicamento es obligatorio.',
  );
  assert.equal(
    validarMedicamentoForm(formValido({ codigoProducto: '   ' })).codigoProducto,
    'El código del medicamento es obligatorio.',
  );
});

test('codigo respeta los limites de longitud 2 y 30 caracteres', () => {
  const mensaje = 'Debe tener entre 2 y 30 caracteres.';
  assert.equal(validarMedicamentoForm(formValido({ codigoProducto: 'A' })).codigoProducto, mensaje);
  assert.equal(validarMedicamentoForm(formValido({ codigoProducto: 'AB' })).codigoProducto, undefined);
  assert.equal(
    validarMedicamentoForm(formValido({ codigoProducto: 'A'.repeat(30) })).codigoProducto,
    undefined,
  );
  assert.equal(
    validarMedicamentoForm(formValido({ codigoProducto: 'A'.repeat(31) })).codigoProducto,
    mensaje,
  );
});

test('codigo solo admite letras, numeros, punto, guion y guion bajo', () => {
  const mensaje = 'Solo letras, números, punto, guion y guion bajo.';
  assert.equal(validarMedicamentoForm(formValido({ codigoProducto: 'a.b-c_9' })).codigoProducto, undefined);
  assert.equal(validarMedicamentoForm(formValido({ codigoProducto: 'MED 001' })).codigoProducto, mensaje);
  assert.equal(validarMedicamentoForm(formValido({ codigoProducto: 'MED#1' })).codigoProducto, mensaje);
  assert.equal(validarMedicamentoForm(formValido({ codigoProducto: 'MEDÑ1' })).codigoProducto, mensaje);
});

test('el codigo se evalua sin espacios laterales', () => {
  assert.equal(validarMedicamentoForm(formValido({ codigoProducto: '  MED-1  ' })).codigoProducto, undefined);
});

test('en modo edicion el codigo no se valida', () => {
  const errores = validarMedicamentoForm(formValido({ codigoProducto: '' }), true);
  assert.equal(errores.codigoProducto, undefined);
  assert.deepEqual(errores, {});
});

// ---------------------------------------------------------------- campos de texto

test('nombre comercial: obligatorio y maximo 150 caracteres', () => {
  assert.equal(
    validarMedicamentoForm(formValido({ nombreComercial: '  ' })).nombreComercial,
    'El nombre comercial es obligatorio.',
  );
  assert.equal(validarMedicamentoForm(formValido({ nombreComercial: 'N'.repeat(150) })).nombreComercial, undefined);
  assert.equal(
    validarMedicamentoForm(formValido({ nombreComercial: 'N'.repeat(151) })).nombreComercial,
    'Máximo 150 caracteres.',
  );
});

test('principio activo: obligatorio y maximo 150 caracteres', () => {
  assert.equal(
    validarMedicamentoForm(formValido({ principioActivo: '' })).principioActivo,
    'El principio activo es obligatorio.',
  );
  assert.equal(validarMedicamentoForm(formValido({ principioActivo: 'P'.repeat(150) })).principioActivo, undefined);
  assert.equal(
    validarMedicamentoForm(formValido({ principioActivo: 'P'.repeat(151) })).principioActivo,
    'Máximo 150 caracteres.',
  );
});

test('presentacion: obligatoria y maximo 80 caracteres', () => {
  assert.equal(
    validarMedicamentoForm(formValido({ presentacion: '' })).presentacion,
    'La presentación es obligatoria.',
  );
  assert.equal(validarMedicamentoForm(formValido({ presentacion: 'X'.repeat(80) })).presentacion, undefined);
  assert.equal(
    validarMedicamentoForm(formValido({ presentacion: 'X'.repeat(81) })).presentacion,
    'Máximo 80 caracteres.',
  );
});

test('laboratorio: maximo 100 caracteres', () => {
  assert.equal(validarMedicamentoForm(formValido({ laboratorio: 'L'.repeat(100) })).laboratorio, undefined);
  assert.equal(
    validarMedicamentoForm(formValido({ laboratorio: 'L'.repeat(101) })).laboratorio,
    'Máximo 100 caracteres.',
  );
});

test('la longitud de los textos se mide sin espacios laterales', () => {
  const errores = validarMedicamentoForm(
    formValido({ nombreComercial: ` ${'N'.repeat(150)} `, presentacion: ` ${'X'.repeat(80)} ` }),
  );
  assert.equal(errores.nombreComercial, undefined);
  assert.equal(errores.presentacion, undefined);
});

// ---------------------------------------------------------------- precio de venta

test('precio de venta debe ser un numero mayor a 0', () => {
  const mensaje = 'El precio unitario debe ser mayor a 0.';
  assert.equal(validarMedicamentoForm(formValido({ precioVenta: '' })).precioVenta, mensaje);
  assert.equal(validarMedicamentoForm(formValido({ precioVenta: 'abc' })).precioVenta, mensaje);
  assert.equal(validarMedicamentoForm(formValido({ precioVenta: '0' })).precioVenta, mensaje);
  assert.equal(validarMedicamentoForm(formValido({ precioVenta: '-1' })).precioVenta, mensaje);
  assert.equal(validarMedicamentoForm(formValido({ precioVenta: '   ' })).precioVenta, mensaje);
});

test('precio de venta acepta decimales positivos y el limite inferior 0.01', () => {
  assert.equal(validarMedicamentoForm(formValido({ precioVenta: '0.01' })).precioVenta, undefined);
  assert.equal(validarMedicamentoForm(formValido({ precioVenta: '12.5' })).precioVenta, undefined);
  assert.equal(validarMedicamentoForm(formValido({ precioVenta: 15 })).precioVenta, undefined);
});

// ---------------------------------------------------------------- stock minimo

test('stock minimo debe ser un entero mayor o igual a 0', () => {
  const mensaje = 'El stock mínimo debe ser un entero mayor o igual a 0.';
  assert.equal(validarMedicamentoForm(formValido({ stockMinimo: '' })).stockMinimo, mensaje);
  assert.equal(validarMedicamentoForm(formValido({ stockMinimo: 'abc' })).stockMinimo, mensaje);
  assert.equal(validarMedicamentoForm(formValido({ stockMinimo: '1.5' })).stockMinimo, mensaje);
  assert.equal(validarMedicamentoForm(formValido({ stockMinimo: '-1' })).stockMinimo, mensaje);
});

test('stock minimo acepta 0 y enteros positivos', () => {
  assert.equal(validarMedicamentoForm(formValido({ stockMinimo: '0' })).stockMinimo, undefined);
  assert.equal(validarMedicamentoForm(formValido({ stockMinimo: '25' })).stockMinimo, undefined);
  assert.equal(validarMedicamentoForm(formValido({ stockMinimo: 3 })).stockMinimo, undefined);
});

test('caracterizacion: un stock minimo de solo espacios se interpreta como 0 y no genera error', () => {
  // Comportamiento actual: Number('   ') === 0. No se corrige en esta fase.
  assert.equal(validarMedicamentoForm(formValido({ stockMinimo: '   ' })).stockMinimo, undefined);
});

test('varios campos invalidos se reportan a la vez', () => {
  const errores = validarMedicamentoForm(
    formValido({ nombreComercial: '', precioVenta: '0', stockMinimo: '-3' }),
  );
  assert.deepEqual(Object.keys(errores).sort(), ['nombreComercial', 'precioVenta', 'stockMinimo']);
});

// ---------------------------------------------------------------- construirPayloadMedicamento

test('payload normaliza textos, convierte numeros y omite el codigo por defecto', () => {
  const payload = construirPayloadMedicamento(
    formValido({
      nombreComercial: '  Paracetamol 500mg ',
      principioActivo: ' Paracetamol ',
      presentacion: ' Caja x 20 ',
      laboratorio: '  Genfar ',
      precioVenta: '12.50',
      stockMinimo: '7',
      requiereReceta: true,
    }),
  );
  assert.deepEqual(payload, {
    nombreComercial: 'Paracetamol 500mg',
    principioActivo: 'Paracetamol',
    presentacion: 'Caja x 20',
    laboratorio: 'Genfar',
    precioVenta: 12.5,
    stockMinimo: 7,
    requiereReceta: true,
  });
  assert.equal('codigoProducto' in payload, false);
});

test('payload incluye el codigo normalizado solo cuando includeCodigo es true', () => {
  const payload = construirPayloadMedicamento(formValido({ codigoProducto: '  MED-9 ' }), {
    includeCodigo: true,
  });
  assert.equal(payload.codigoProducto, 'MED-9');
});

test('payload envia laboratorio nulo cuando esta vacio o solo tiene espacios', () => {
  assert.equal(construirPayloadMedicamento(formValido({ laboratorio: '' })).laboratorio, null);
  assert.equal(construirPayloadMedicamento(formValido({ laboratorio: '   ' })).laboratorio, null);
});

test('payload convierte requiereReceta a booleano estricto', () => {
  assert.equal(construirPayloadMedicamento(formValido({ requiereReceta: undefined })).requiereReceta, false);
  assert.equal(construirPayloadMedicamento(formValido({ requiereReceta: 1 })).requiereReceta, true);
  assert.equal(construirPayloadMedicamento(formValido({ requiereReceta: false })).requiereReceta, false);
});

test('filtrarMedicamentos busca por codigo, nombre comercial o principio activo sin distinguir mayusculas', () => {
  const lista = [
    { codigoProducto: 'MED-1', nombreComercial: 'Paracetamol', principioActivo: 'Acetaminofen' },
    { codigoProducto: 'MED-2', nombreComercial: 'Amoxil', principioActivo: 'Amoxicilina' },
  ];
  assert.equal(filtrarMedicamentos(lista, '   ').length, 2);
  assert.equal(filtrarMedicamentos(lista, 'med-2').length, 1);
  assert.equal(filtrarMedicamentos(lista, 'acetamino').length, 1);
});

test('mapearMedicamentoAFormulario convierte numeros a texto y normaliza campos opcionales nulos', () => {
  assert.deepEqual(
    mapearMedicamentoAFormulario({
      codigoProducto: 'MED-1',
      nombreComercial: 'Paracetamol',
      principioActivo: null,
      presentacion: 'Caja',
      laboratorio: null,
      precioVenta: 12.5,
      stockMinimo: 5,
      requiereReceta: 0,
    }),
    {
      codigoProducto: 'MED-1',
      nombreComercial: 'Paracetamol',
      principioActivo: '',
      presentacion: 'Caja',
      laboratorio: '',
      precioVenta: '12.5',
      stockMinimo: '5',
      requiereReceta: false,
    },
  );
});
