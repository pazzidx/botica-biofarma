export const INITIAL_USUARIO_FORM = {
  codigoUsuario: '',
  nombres: '',
  apellidos: '',
  password: '',
};

const CODIGO_REGEX = /^[A-Za-z0-9._-]+$/;
const SOLO_LETRAS_REGEX = /^[a-zA-ZáéíóúÁÉÍÓÚüÜñÑ\s]+$/;

export function formatearNombrePropio(valor) {
  return valor
    .replace(/[^a-zA-ZáéíóúÁÉÍÓÚüÜñÑ\s]/g, '')
    .replace(/(^|\s+)([a-záéíóúüñ])/g, (_, sep, letra) => sep + letra.toLocaleUpperCase('es-PE'));
}

export function validarCampoNombre(valor, etiqueta) {
  const limpio = valor.trim();
  if (!limpio) {
    return `${etiqueta} son obligatorios.`;
  }
  if (limpio.length > 100) {
    return 'Máximo 100 caracteres.';
  }
  if (!SOLO_LETRAS_REGEX.test(limpio)) {
    return `${etiqueta} solo pueden contener letras, tildes, ñ y espacios (sin números ni símbolos).`;
  }
  return '';
}

export function validarFormularioRegistro(form) {
  const errors = {};
  const codigo = form.codigoUsuario.trim();

  if (!codigo) {
    errors.codigoUsuario = 'El código de usuario es obligatorio.';
  } else if (codigo.length < 3 || codigo.length > 20) {
    errors.codigoUsuario = 'Debe tener entre 3 y 20 caracteres.';
  } else if (!CODIGO_REGEX.test(codigo)) {
    errors.codigoUsuario = 'Solo letras, números, punto, guion y guion bajo.';
  }

  const errorNombres = validarCampoNombre(form.nombres, 'Los nombres');
  if (errorNombres) errors.nombres = errorNombres;

  const errorApellidos = validarCampoNombre(form.apellidos, 'Los apellidos');
  if (errorApellidos) errors.apellidos = errorApellidos;

  if (!form.password) {
    errors.password = 'La contraseña es obligatoria.';
  } else if (form.password.length < 6 || form.password.length > 100) {
    errors.password = 'Debe tener entre 6 y 100 caracteres.';
  }

  return errors;
}

export function validarFormularioEdicion(form) {
  const errors = {};
  const errorNombres = validarCampoNombre(form.nombres, 'Los nombres');
  if (errorNombres) errors.nombres = errorNombres;

  const errorApellidos = validarCampoNombre(form.apellidos, 'Los apellidos');
  if (errorApellidos) errors.apellidos = errorApellidos;

  return errors;
}
