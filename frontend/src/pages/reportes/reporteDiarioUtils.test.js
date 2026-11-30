import assert from 'node:assert/strict';
import test from 'node:test';
import {
  filtrarInventarioCierre,
  formatearFechaDisplay,
  formatearMonedaSoles,
  obtenerClaseEstadoStock,
  obtenerFechaHoyIso,
} from './reporteDiarioUtils.js';

test('formatea fechas ISO y moneda en soles correctamente', () => {
  assert.equal(formatearFechaDisplay('2026-11-29'), '29/11/2026');
  assert.equal(formatearFechaDisplay(''), '—');
  assert.equal(formatearMonedaSoles(125.5), 'S/ 125.50');
  assert.equal(formatearMonedaSoles(0), 'S/ 0.00');
  assert.equal(obtenerFechaHoyIso(new Date(2026, 10, 9)), '2026-11-09');
});

test('asigna clases de estado y filtra inventario por termino y estado', () => {
  assert.equal(obtenerClaseEstadoStock('Normal'), 'estado-normal');
  assert.equal(obtenerClaseEstadoStock('Stock Bajo'), 'estado-bajo');
  assert.equal(obtenerClaseEstadoStock('Agotado'), 'estado-agotado');

  const items = [
    { codigo: 'MED-001', nombre: 'Paracetamol 500mg', presentacion: 'Caja x 20', estado: 'Normal' },
    { codigo: 'MED-002', nombre: 'Ibuprofeno 400mg', presentacion: 'Caja x 10', estado: 'Stock Bajo' },
    { codigo: 'MED-003', nombre: 'Amoxicilina 500mg', presentacion: 'Caja x 12', estado: 'Agotado' },
  ];

  assert.equal(filtrarInventarioCierre(items, '', 'TODOS').length, 3);
  assert.equal(filtrarInventarioCierre(items, 'ibu', 'TODOS').length, 1);
  assert.equal(filtrarInventarioCierre(items, '', 'Agotado')[0].codigo, 'MED-003');
  assert.equal(filtrarInventarioCierre(items, 'MED-001', 'Agotado').length, 0);
});
