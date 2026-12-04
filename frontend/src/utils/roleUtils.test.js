import assert from 'node:assert/strict';
import test from 'node:test';
import { formatearRol } from './roleUtils.js';

// Pruebas de caracterizacion/regresion (escritas despues de la implementacion, Fase 2).
// roleUtils.js solo expone formatearRol (etiqueta visible del rol). No contiene funciones
// de autorizacion: los permisos por rol se aplican en otras capas y no se evaluan aqui.

test('formatea el rol ADMINISTRADORA como ADMINISTRADOR', () => {
  assert.equal(formatearRol('ADMINISTRADORA'), 'ADMINISTRADOR');
});

test('formatea el rol TRABAJADORA como TRABAJADOR', () => {
  assert.equal(formatearRol('TRABAJADORA'), 'TRABAJADOR');
});

test('un rol desconocido se devuelve sin cambios', () => {
  assert.equal(formatearRol('SUPERVISORA'), 'SUPERVISORA');
  assert.equal(formatearRol('ROL_X'), 'ROL_X');
});

test('valores nulos, indefinidos o vacios usan la etiqueta USUARIO', () => {
  assert.equal(formatearRol(null), 'USUARIO');
  assert.equal(formatearRol(undefined), 'USUARIO');
  assert.equal(formatearRol(''), 'USUARIO');
});

test('caracterizacion: no normaliza mayusculas ni espacios (comparacion exacta)', () => {
  assert.equal(formatearRol('administradora'), 'administradora');
  assert.equal(formatearRol('Trabajadora'), 'Trabajadora');
  assert.equal(formatearRol(' TRABAJADORA '), ' TRABAJADORA ');
});
