import assert from 'node:assert/strict';
import test from 'node:test';
import { formatearFechaHoraCorta } from './dateFormatUtils.js';

test('retorna guion largo ante valores nulos, vacios o fecha invalida', () => {
  assert.equal(formatearFechaHoraCorta(null), '—');
  assert.equal(formatearFechaHoraCorta(undefined), '—');
  assert.equal(formatearFechaHoraCorta(''), '—');
  assert.equal(formatearFechaHoraCorta('fecha-invalida'), '—');
});

test('formatea una fecha ISO valida con Intl.DateTimeFormat es-PE short/short', () => {
  const iso = '2026-11-29T14:35:00';
  const esperado = new Intl.DateTimeFormat('es-PE', {
    dateStyle: 'short',
    timeStyle: 'short',
  }).format(new Date(iso));

  assert.equal(formatearFechaHoraCorta(iso), esperado);
});
