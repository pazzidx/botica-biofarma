import assert from 'node:assert/strict';
import test from 'node:test';
import {
  formatearNombrePropio,
  INITIAL_USUARIO_FORM,
  validarCampoNombre,
  validarFormularioEdicion,
  validarFormularioRegistro,
} from './usuariosFormUtils.js';

test('formatearNombrePropio elimina caracteres no alfabeticos y capitaliza cada palabra', () => {
  assert.equal(formatearNombrePropio('ana maría123!'), 'Ana María');
  assert.equal(formatearNombrePropio('pérez ñuñez'), 'Pérez Ñuñez');
});

test('validarCampoNombre rechaza vacio, exceso de 100 caracteres y caracteres invalidos', () => {
  assert.equal(validarCampoNombre('   ', 'Los nombres'), 'Los nombres son obligatorios.');
  assert.equal(validarCampoNombre('A'.repeat(101), 'Los nombres'), 'Máximo 100 caracteres.');
  assert.equal(
    validarCampoNombre('Ana123', 'Los nombres'),
    'Los nombres solo pueden contener letras, tildes, ñ y espacios (sin números ni símbolos).',
  );
  assert.equal(validarCampoNombre('Ana María', 'Los nombres'), '');
});

test('validarFormularioRegistro acepta datos validos y reporta errores en campos invalidos', () => {
  assert.deepEqual(
    validarFormularioRegistro({
      codigoUsuario: 'trab_01',
      nombres: 'Ana María',
      apellidos: 'Torres López',
      password: 'claveSegura1',
    }),
    {},
  );

  const errores = validarFormularioRegistro(INITIAL_USUARIO_FORM);
  assert.deepEqual(Object.keys(errores).sort(), [
    'apellidos',
    'codigoUsuario',
    'nombres',
    'password',
  ]);
});

test('validarFormularioRegistro valida limites de codigo (3-20) y password (6-100)', () => {
  const errCorto = validarFormularioRegistro({
    codigoUsuario: 'ab',
    nombres: 'Ana',
    apellidos: 'Ruiz',
    password: '123',
  });
  assert.equal(errCorto.codigoUsuario, 'Debe tener entre 3 y 20 caracteres.');
  assert.equal(errCorto.password, 'Debe tener entre 6 y 100 caracteres.');
});

test('validarFormularioEdicion valida solo nombres y apellidos', () => {
  assert.deepEqual(validarFormularioEdicion({ nombres: 'Ana', apellidos: 'Ruiz' }), {});
  const errores = validarFormularioEdicion({ nombres: '', apellidos: '123' });
  assert.deepEqual(Object.keys(errores).sort(), ['apellidos', 'nombres']);
});
