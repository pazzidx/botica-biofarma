import { check, sleep } from 'k6';
import exec from 'k6/execution';
import http from 'k6/http';
import { Counter } from 'k6/metrics';

const baseUrl = (__ENV.BASE_URL || 'http://localhost:8080').replace(/\/+$/, '');
const disponibilidadUrl = `${baseUrl}/api/v1/medicamentos/disponibilidad`;
const operaciones = [
  { nombre: 'paracetamol', termino: 'Paracetamol', codigo: 'MED-001' },
  { nombre: 'amoxicilina', termino: 'Amoxicilina', codigo: 'MED-002' },
  { nombre: 'listado' },
];

const consultas = new Counter('consultas');
const consultasFallidas = new Counter('consultas_fallidas');
const soloHttp200 = http.expectedStatuses(200);
const pausaEntreConsultasSegundos = 1;

export const options = {
  scenarios: {
    disponibilidad: {
      executor: 'constant-vus',
      vus: 15,
      duration: '20s',
      gracefulStop: '5s',
    },
  },
  thresholds: {
    'http_req_duration{fase:carga}': ['p(95)<2000'],
    'http_req_failed{fase:carga}': ['rate<0.01'],
    'checks{fase:carga}': ['rate==1'],
    consultas_fallidas: ['count==0'],
    'consultas{fase:carga,operacion:paracetamol}': ['count>=1'],
    'consultas{fase:carga,operacion:amoxicilina}': ['count>=1'],
    'consultas{fase:carga,operacion:listado}': ['count>=1'],
  },
};

export function setup() {
  const codigoUsuario = __ENV.BIOFARMA_USUARIO;
  const password = __ENV.BIOFARMA_PASSWORD;
  if (!codigoUsuario?.trim() || !password?.trim()) {
    exec.test.abort('Define BIOFARMA_USUARIO y BIOFARMA_PASSWORD antes de ejecutar k6.');
  }

  const tags = { fase: 'autenticacion', operacion: 'login' };
  const respuesta = http.post(
    `${baseUrl}/api/v1/auth/login`,
    JSON.stringify({ codigoUsuario, password }),
    {
      headers: { 'Content-Type': 'application/json' },
      tags,
      redirects: 0,
      timeout: '10s',
      responseCallback: soloHttp200,
    },
  );
  const { valido, datos } = leerJson(respuesta);
  const token = datos?.token;
  const autenticado = check(respuesta, {
    'login responde HTTP 200': (r) => r.status === 200,
    'login devuelve JSON válido': () => valido,
    'login devuelve un token no vacío': () => typeof token === 'string' && token.trim().length > 0,
  }, tags);

  if (!autenticado) {
    exec.test.abort(`Falló el login de Botica Biofarma (estado HTTP ${respuesta.status}). Revisa URL y credenciales.`);
  }

  // Inicializa las series en cero para detectar operaciones sin muestras de carga.
  for (const { nombre } of operaciones) {
    consultas.add(0, { fase: 'carga', operacion: nombre });
  }

  return { token };
}

export default function ({ token }) {
  // Los 15 VU empiezan repartidos entre las tres operaciones y rotan en cada iteración.
  const indice = (exec.vu.idInTest - 1 + exec.vu.iterationInScenario) % operaciones.length;
  const operacion = operaciones[indice];
  const url = operacion.termino
    ? `${disponibilidadUrl}?termino=${encodeURIComponent(operacion.termino)}`
    : disponibilidadUrl;
  const tags = { fase: 'carga', operacion: operacion.nombre };
  const respuesta = http.get(url, {
    headers: { Authorization: `Bearer ${token}` },
    tags,
    redirects: 0,
    timeout: '5s',
    responseCallback: soloHttp200,
  });

  const consultaValida = validarConsulta(respuesta, operacion, tags);
  consultas.add(1, tags);
  consultasFallidas.add(consultaValida ? 0 : 1, tags);

  // La pausa representa el tiempo entre consultas de una misma persona.
  sleep(pausaEntreConsultasSegundos);
}

function validarConsulta(respuesta, operacion, tags) {
  const { valido, datos } = leerJson(respuesta);
  const esArray = Array.isArray(datos);
  const validaciones = {
    'consulta responde HTTP 200': (r) => r.status === 200,
    'consulta devuelve JSON válido': () => valido,
    'consulta devuelve un array': () => esArray,
    'consulta devuelve al menos un medicamento del catálogo': () => esArray && datos.length > 0,
    'cada medicamento contiene los campos principales': () => esArray && datos.every(esMedicamento),
  };
  if (operacion.termino) {
    validaciones[`búsqueda devuelve coincidencias de ${operacion.termino}`] =
      () => esArray && datos.some((item) => coincide(item, operacion));
  }

  return check(respuesta, validaciones, tags);
}

function leerJson(respuesta) {
  try {
    return { valido: true, datos: respuesta.json() };
  } catch {
    return { valido: false, datos: null };
  }
}

function esMedicamento(item) {
  return item != null
    && Number.isInteger(item.idProducto)
    && typeof item.codigoProducto === 'string'
    && typeof item.nombreComercial === 'string'
    && typeof item.principioActivo === 'string'
    && typeof item.presentacion === 'string'
    && (item.laboratorio === null || typeof item.laboratorio === 'string')
    && Number.isFinite(item.precioVenta)
    && Number.isInteger(item.stockActual)
    && typeof item.requiereReceta === 'boolean'
    && typeof item.estadoDisponibilidad === 'string'
    && typeof item.disponible === 'boolean';
}

function coincide(item, operacion) {
  const termino = operacion.termino.toLowerCase();
  return esMedicamento(item) && (
    item.nombreComercial.toLowerCase().includes(termino)
    || item.principioActivo.toLowerCase().includes(termino)
    || item.codigoProducto.toUpperCase() === operacion.codigo
  );
}
