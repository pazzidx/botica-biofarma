import assert from 'node:assert/strict';
import test from 'node:test';
import { formatearFechaHoraTicket, formatearMontoTicket } from './ticketTermicoUtils.js';

test('formatea importes del ticket en soles con dos decimales', () => {
  assert.equal(formatearMontoTicket(12), 'S/ 12.00');
  assert.equal(formatearMontoTicket('7.5'), 'S/ 7.50');
  assert.equal(formatearMontoTicket(0), 'S/ 0.00');
  assert.equal(formatearMontoTicket(12, 'PEN'), 'PEN 12.00');
});

test('rechaza importes no numéricos o negativos en vez de imprimir datos inválidos', () => {
  assert.throws(() => formatearMontoTicket('no es un importe'), TypeError);
  assert.throws(() => formatearMontoTicket(-1), TypeError);
  assert.throws(() => formatearMontoTicket(null), TypeError);
  assert.throws(() => formatearMontoTicket(' '), TypeError);
  assert.throws(() => formatearMontoTicket(1, ''), TypeError);
});

test('formatea fecha y hora ISO y rechaza fechas inválidas', () => {
  assert.match(formatearFechaHoraTicket('2026-11-28T10:15:00'), /\d/);
  assert.throws(() => formatearFechaHoraTicket('fecha inválida'), TypeError);
});
