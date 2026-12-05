import { useCallback, useEffect, useRef, useState } from 'react';
import {
  AlertCircle,
  CheckCircle2,
  Clock,
  FileWarning,
  Keyboard,
  Layers,
  Package,
  PackageX,
  Search,
  X,
  XCircle,
} from 'lucide-react';
import { buscarDisponibilidadMedicamentos } from '../../api/medicamentosApi';
import {
  formatearPrecioSoles,
  normalizarTerminoBusqueda,
  obtenerEstadoDisponibilidad,
  validarTerminoBusqueda,
} from './consultaStockUtils';
import './ConsultaStockPage.css';

const DEBOUNCE_MS = 320;
const ITEMS_POR_PAGINA = 10;

export default function ConsultaStockPage() {
  const [termino, setTermino] = useState('');
  const [terminoConsultado, setTerminoConsultado] = useState('');
  const [resultados, setResultados] = useState([]);
  const [paginaActual, setPaginaActual] = useState(1);
  const [haBuscado, setHaBuscado] = useState(false);
  const [loading, setLoading] = useState(true);
  const [validationError, setValidationError] = useState('');
  const [requestError, setRequestError] = useState('');
  const [tiempoRespuestaMs, setTiempoRespuestaMs] = useState(null);

  const inputRef = useRef(null);
  const abortControllerRef = useRef(null);
  const primeraCargaRef = useRef(true);

  const ejecutarConsulta = useCallback(async (valorBruto) => {
    const limpio = normalizarTerminoBusqueda(valorBruto);
    if (limpio) {
      const errorValidacion = validarTerminoBusqueda(limpio);
      if (errorValidacion) {
        setValidationError(errorValidacion);
        return;
      }
    }

    if (abortControllerRef.current) {
      abortControllerRef.current.abort();
    }
    const controller = new AbortController();
    abortControllerRef.current = controller;

    setValidationError('');
    setRequestError('');
    setLoading(true);
    const inicio = performance.now();

    try {
      const data = await buscarDisponibilidadMedicamentos(limpio || undefined, controller.signal);
      setResultados(Array.isArray(data) ? data : []);
      setPaginaActual(1);
      setTerminoConsultado(limpio);
      setHaBuscado(true);
      setTiempoRespuestaMs(Math.round(performance.now() - inicio));
    } catch (err) {
      if (err?.name === 'CanceledError' || err?.code === 'ERR_CANCELED') {
        return;
      }
      setResultados([]);
      setPaginaActual(1);
      setTerminoConsultado(limpio);
      setHaBuscado(true);
      setRequestError(
        err?.message || 'No se pudo consultar la disponibilidad de medicamentos.'
      );
    } finally {
      if (abortControllerRef.current === controller) {
        setLoading(false);
      }
    }
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    abortControllerRef.current = controller;
    const inicio = performance.now();

    buscarDisponibilidadMedicamentos(undefined, controller.signal)
      .then((data) => {
        if (abortControllerRef.current !== controller) return;
        setResultados(Array.isArray(data) ? data : []);
        setPaginaActual(1);
        setTerminoConsultado('');
        setHaBuscado(true);
        setRequestError('');
        setTiempoRespuestaMs(Math.round(performance.now() - inicio));
      })
      .catch((err) => {
        if (err?.name === 'CanceledError' || err?.code === 'ERR_CANCELED') {
          return;
        }
        if (abortControllerRef.current !== controller) return;
        setResultados([]);
        setPaginaActual(1);
        setTerminoConsultado('');
        setHaBuscado(true);
        setRequestError(
          err?.message || 'No se pudo consultar la disponibilidad de medicamentos.'
        );
      })
      .finally(() => {
        if (abortControllerRef.current === controller) {
          setLoading(false);
        }
      });

    return () => {
      controller.abort();
    };
  }, []);

  useEffect(() => {
    if (primeraCargaRef.current) {
      primeraCargaRef.current = false;
      return undefined;
    }

    const limpio = normalizarTerminoBusqueda(termino);
    if (limpio.length > 150) {
      return undefined;
    }

    const timerId = window.setTimeout(() => {
      ejecutarConsulta(limpio);
    }, DEBOUNCE_MS);

    return () => {
      window.clearTimeout(timerId);
    };
  }, [termino, ejecutarConsulta]);

  useEffect(() => {
    const handleKeyDown = (event) => {
      if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
        event.preventDefault();
        inputRef.current?.focus();
      } else if (
        event.key === '/' &&
        document.activeElement?.tagName !== 'INPUT' &&
        document.activeElement?.tagName !== 'TEXTAREA'
      ) {
        event.preventDefault();
        inputRef.current?.focus();
      }
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, []);

  useEffect(() => () => {
    if (abortControllerRef.current) {
      abortControllerRef.current.abort();
    }
  }, []);

  const handleInputChange = (event) => {
    const nuevoValor = event.target.value;
    setTermino(nuevoValor);
    const limpio = normalizarTerminoBusqueda(nuevoValor);
    if (limpio.length > 150) {
      setValidationError('El término de búsqueda no puede superar los 150 caracteres.');
      return;
    }
    setValidationError('');
  };

  const handleSubmit = (event) => {
    event.preventDefault();
    ejecutarConsulta(termino);
  };

  const handleLimpiar = () => {
    setTermino('');
    setValidationError('');
    ejecutarConsulta('');
    inputRef.current?.focus();
  };

  const totalRegistros = resultados.length;
  const totalPaginas = Math.max(1, Math.ceil(totalRegistros / ITEMS_POR_PAGINA));
  const inicioIndice = (paginaActual - 1) * ITEMS_POR_PAGINA;
  const resultadosPaginados = resultados.slice(inicioIndice, inicioIndice + ITEMS_POR_PAGINA);
  const inicioMostrado = totalRegistros === 0 ? 0 : inicioIndice + 1;
  const finMostrado = Math.min(inicioIndice + ITEMS_POR_PAGINA, totalRegistros);
  const paginas = Array.from({ length: totalPaginas }, (_, idx) => idx + 1);

  const totalDisponibles = resultados.filter(
    (item) => obtenerEstadoDisponibilidad(item).disponible
  ).length;
  const totalAgotados = resultados.filter(
    (item) =>
      !obtenerEstadoDisponibilidad(item).disponible &&
      !obtenerEstadoDisponibilidad(item).inconsistente
  ).length;

  return (
    <div className="consulta-stock-shell">
      <header className="consulta-header">
        <div className="consulta-brand">
          <div className="consulta-badge" aria-hidden="true">
            <Search size={24} strokeWidth={2} />
          </div>
          <div className="consulta-brand-copy">
            <span className="consulta-eyebrow">Botica Biofarma · Atención en Mostrador</span>
            <h1>Consulta de Disponibilidad y Stock</h1>
            <p className="consulta-subtitle">
              Busque medicamentos activos por código identificador, nombre comercial o principio activo.
            </p>
          </div>
        </div>

        {haBuscado && !requestError && (
          <div className="consulta-stats" aria-label="Resumen de resultados">
            <div className="consulta-stat-chip">
              <div className="consulta-stat-icon is-indigo" aria-hidden="true">
                <Layers size={19} strokeWidth={2} />
              </div>
              <div className="consulta-stat-meta">
                <span>Coincidencias</span>
                <strong>{resultados.length}</strong>
              </div>
            </div>
            <div className="consulta-stat-chip is-disponible">
              <div className="consulta-stat-icon is-green" aria-hidden="true">
                <CheckCircle2 size={19} strokeWidth={2} />
              </div>
              <div className="consulta-stat-meta">
                <span>Disponibles</span>
                <strong>{totalDisponibles}</strong>
              </div>
            </div>
            <div className="consulta-stat-chip is-agotado">
              <div className="consulta-stat-icon is-red" aria-hidden="true">
                <XCircle size={19} strokeWidth={2} />
              </div>
              <div className="consulta-stat-meta">
                <span>Agotados</span>
                <strong>{totalAgotados}</strong>
              </div>
            </div>
          </div>
        )}
      </header>

      <section className="consulta-search-card" aria-label="Buscador de medicamentos">
        <form onSubmit={handleSubmit} noValidate className="consulta-search-form">
          <label htmlFor="busqueda-medicamento" className="sr-only">
            Buscar medicamento por nombre o código
          </label>
          <div className="consulta-input-wrap">
            <Search size={18} className="consulta-input-icon" aria-hidden="true" />
            <input
              ref={inputRef}
              id="busqueda-medicamento"
              type="text"
              value={termino}
              onChange={handleInputChange}
              placeholder="Escriba código o nombre del medicamento (ej. MED-001, Paracetamol)..."
              autoFocus
              maxLength={160}
              aria-invalid={Boolean(validationError)}
              aria-describedby={validationError ? 'busqueda-error' : 'busqueda-ayuda'}
            />
            {termino && (
              <button
                type="button"
                className="consulta-clear-btn"
                onClick={handleLimpiar}
                aria-label="Limpiar búsqueda"
                title="Limpiar búsqueda"
              >
                <X size={16} />
              </button>
            )}
          </div>

          <button type="submit" className="consulta-submit-btn" disabled={loading}>
            <Search size={16} strokeWidth={2.2} aria-hidden="true" />
            <span>{loading ? 'Buscando...' : 'Buscar'}</span>
          </button>
        </form>

        <div className="consulta-meta-bar">
          {validationError ? (
            <span id="busqueda-error" className="consulta-validation-msg" role="alert">
              <AlertCircle size={15} />
              {validationError}
            </span>
          ) : (
            <span id="busqueda-ayuda" className="consulta-help-msg">
              <Keyboard size={15} className="consulta-meta-icon" aria-hidden="true" />
              <span>
                Atajo rápido: presione <kbd>/</kbd> o <kbd>Ctrl</kbd> + <kbd>K</kbd> para enfocar el buscador.
              </span>
            </span>
          )}

          {tiempoRespuestaMs !== null && haBuscado && !loading && !requestError && (
            <span className="consulta-latency">
              <Clock size={14} aria-hidden="true" />
              <span>Consulta en {tiempoRespuestaMs} ms</span>
            </span>
          )}
        </div>
      </section>

      {requestError && (
        <div className="consulta-alert-error" role="alert">
          <AlertCircle size={18} />
          <span>{requestError}</span>
        </div>
      )}

      {loading && (
        <div className="consulta-status-box" role="status" aria-live="polite">
          <div className="consulta-spinner" aria-hidden="true" />
          <span>Consultando stock actualizado en inventario...</span>
        </div>
      )}

      {!loading && haBuscado && !requestError && resultados.length === 0 && (
        <div className="consulta-empty-card is-not-found" role="status" aria-live="polite">
          <PackageX size={36} className="consulta-empty-icon" aria-hidden="true" />
          <h2>No se encontraron medicamentos para esa búsqueda</h2>
          <p>
            {terminoConsultado ? (
              <>
                No existen medicamentos activos que coincidan con{' '}
                <strong>&ldquo;{terminoConsultado}&rdquo;</strong>. Verifique el código o intente con
                otro nombre comercial o principio activo.
              </>
            ) : (
              'No existen medicamentos activos registrados en este momento.'
            )}
          </p>
        </div>
      )}

      {!loading && !requestError && resultados.length > 0 && (
        <section className="consulta-results-card" aria-label="Resultados de disponibilidad">
          <div className="consulta-results-header">
            <div className="consulta-results-title-wrap">
              <Package size={19} strokeWidth={2} aria-hidden="true" />
              <h2>Resultados de búsqueda</h2>
            </div>
            <span className="consulta-results-count">
              {resultados.length} {resultados.length === 1 ? 'medicamento' : 'medicamentos'}
            </span>
          </div>

          <div className="consulta-table-scroll">
            <table className="consulta-table">
              <thead>
                <tr>
                  <th>Código</th>
                  <th>Medicamento</th>
                  <th>Presentación</th>
                  <th>Precio Unitario</th>
                  <th>Stock Disponible</th>
                  <th>Disponibilidad</th>
                </tr>
              </thead>
              <tbody>
                {resultadosPaginados.map((med) => {
                  const estado = obtenerEstadoDisponibilidad(med);
                  const precioTexto = formatearPrecioSoles(med.precioVenta);

                  return (
                    <tr
                      key={med.idProducto}
                      className={!estado.disponible ? 'row-agotado' : ''}
                    >
                      <td>
                        <code className="codigo-pill">{med.codigoProducto}</code>
                      </td>
                      <td>
                        <div className="med-nombre">{med.nombreComercial}</div>
                        <div className="med-subtext">
                          {med.principioActivo}
                          {med.laboratorio ? ` · ${med.laboratorio}` : ''}
                        </div>
                        {med.requiereReceta && (
                          <span className="receta-tag">
                            <FileWarning size={12} /> Receta médica retenida
                          </span>
                        )}
                      </td>
                      <td>{med.presentacion}</td>
                      <td className="precio-cell">{precioTexto}</td>
                      <td className="stock-cell">
                        {estado.inconsistente ? (
                          <span className="stock-error">Dato inconsistente</span>
                        ) : (
                          <strong>{med.stockActual} unid.</strong>
                        )}
                      </td>
                      <td>
                        <span
                          className={`estado-pill ${
                            estado.inconsistente
                              ? 'estado-inconsistente'
                              : estado.disponible
                                ? 'estado-disponible'
                                : 'estado-agotado'
                          }`}
                        >
                          {estado.disponible ? (
                            <CheckCircle2 size={14} aria-hidden="true" />
                          ) : (
                            <AlertCircle size={14} aria-hidden="true" />
                          )}
                          <span>{estado.etiqueta}</span>
                        </span>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>

          <div className="consulta-pagination" role="navigation" aria-label="Paginación de resultados">
            <span className="consulta-pagination-info">
              Mostrando {inicioMostrado}–{finMostrado} de {totalRegistros} medicamentos
            </span>

            <div className="consulta-pagination-controls">
              <button
                type="button"
                className="consulta-page-btn"
                onClick={() => setPaginaActual((prev) => Math.max(1, prev - 1))}
                disabled={paginaActual === 1}
              >
                Anterior
              </button>

              {paginas.map((num) => (
                <button
                  key={num}
                  type="button"
                  className={`consulta-page-btn is-number${num === paginaActual ? ' is-active' : ''}`}
                  onClick={() => setPaginaActual(num)}
                  aria-current={num === paginaActual ? 'page' : undefined}
                >
                  {num}
                </button>
              ))}

              <button
                type="button"
                className="consulta-page-btn"
                onClick={() => setPaginaActual((prev) => Math.min(totalPaginas, prev + 1))}
                disabled={paginaActual === totalPaginas}
              >
                Siguiente
              </button>
            </div>
          </div>
        </section>
      )}
    </div>
  );
}
