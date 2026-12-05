import { useEffect, useMemo, useRef, useState } from 'react';
import {
  Check,
  ChevronLeft,
  ChevronRight,
  FileWarning,
  Info,
  Minus,
  Plus,
  Receipt,
  Search,
  ShoppingCart,
  Store,
  Trash2,
} from 'lucide-react';
import { buscarDisponibilidadMedicamentos } from '../../api/medicamentosApi';
import { buscarDisponibilidadVenta, obtenerTicketVenta, registrarVenta } from '../../api/ventasApi';
import TicketTermico from '../../components/TicketTermico.jsx';
import './PuntoVentaPage.css';

const ITEMS_POR_PAGINA = 4;

const dinero = (centimos) => `S/ ${(centimos / 100).toFixed(2)}`;
const precioNumero = (precio) => Number(precio || 0).toFixed(2);
const precioEnCentimos = (precio) => Math.round(Number(precio) * 100);
const cantidadValida = (cantidad) => Number.isInteger(Number(cantidad)) && Number(cantidad) > 0;
const codigosBusqueda = (termino) =>
  termino
    .split(',')
    .map((codigo) => codigo.trim())
    .filter(Boolean);

export default function PuntoVentaPage() {
  const [termino, setTermino] = useState('');
  const [catalogoInicial, setCatalogoInicial] = useState([]);
  const [cargandoInicial, setCargandoInicial] = useState(true);
  const [resultados, setResultados] = useState([]);
  const [paginaActual, setPaginaActual] = useState(1);
  const [carrito, setCarrito] = useState([]);
  const [codigoReceta, setCodigoReceta] = useState('');
  const [observacionReceta, setObservacionReceta] = useState('');
  const requiereReceta = carrito.some((item) => item.requiereReceta);
  const [buscando, setBuscando] = useState(false);
  const [errorBusqueda, setErrorBusqueda] = useState('');
  const [errorVenta, setErrorVenta] = useState('');
  const [errorTicket, setErrorTicket] = useState('');
  const [venta, setVenta] = useState(null);
  const [ticket, setTicket] = useState(null);
  const [cargandoTicket, setCargandoTicket] = useState(false);
  const [enviando, setEnviando] = useState(false);
  const [recargaCatalogo, setRecargaCatalogo] = useState(0);
  const envio = useRef(false);
  const buscador = useRef(null);

  useEffect(() => {
    const buscar = (event) => {
      if (event.key === 'F2') {
        event.preventDefault();
        buscador.current?.focus();
        buscador.current?.select();
      }
    };
    buscador.current?.focus();
    window.addEventListener('keydown', buscar);
    return () => window.removeEventListener('keydown', buscar);
  }, []);

  // Carga inicial de medicamentos activos para atención inmediata en mostrador
  useEffect(() => {
    const controller = new AbortController();
    buscarDisponibilidadMedicamentos(undefined, controller.signal)
      .then((lista) => {
        if (!controller.signal.aborted) {
          setCatalogoInicial(Array.isArray(lista) ? lista : []);
          setCargandoInicial(false);
        }
      })
      .catch(() => {
        if (!controller.signal.aborted) {
          setCargandoInicial(false);
        }
      });
    return () => controller.abort();
  }, [recargaCatalogo]);

  useEffect(() => {
    const consulta = termino.trim();
    if (!consulta) return;
    const controller = new AbortController();
    const timer = setTimeout(async () => {
      try {
        const codigos = codigosBusqueda(consulta);
        if (consulta.includes(',')) {
          if (codigos.length < 2 || codigos.length > 3) {
            setErrorBusqueda('Separe dos o tres códigos de medicamento con comas.');
            return;
          }
          const grupos = await Promise.all(
            codigos.map((codigo) => buscarDisponibilidadVenta(codigo, controller.signal))
          );
          if (controller.signal.aborted) return;
          const encontrados = grupos.map((grupo, indice) =>
            grupo.find(
              (item) => item.codigoProducto.toLowerCase() === codigos[indice].toLowerCase()
            )
          );
          if (encontrados.some((item) => !item)) {
            setErrorBusqueda(
              'Revise los códigos. Al menos uno no corresponde a un medicamento activo.'
            );
            return;
          }
          setResultados(encontrados);
        } else {
          const medicamentos = await buscarDisponibilidadVenta(consulta, controller.signal);
          if (!controller.signal.aborted) setResultados(medicamentos);
        }
      } catch (error) {
        if (!controller.signal.aborted) {
          setErrorBusqueda(error.message || 'No se pudo buscar medicamentos.');
        }
      } finally {
        if (!controller.signal.aborted) setBuscando(false);
      }
    }, 200);
    return () => {
      clearTimeout(timer);
      controller.abort();
    };
  }, [termino]);

  const listaActiva = useMemo(() => {
    const fuente = termino.trim() ? resultados : catalogoInicial;
    return [...new Map(fuente.map((item) => [item.idProducto, item])).values()];
  }, [termino, resultados, catalogoInicial]);

  const totalRegistros = listaActiva.length;
  const totalPaginas = Math.max(1, Math.ceil(totalRegistros / ITEMS_POR_PAGINA));
  const paginaSegura = Math.min(paginaActual, totalPaginas);
  const indiceInicio = (paginaSegura - 1) * ITEMS_POR_PAGINA;
  const medicamentosPaginados = listaActiva.slice(indiceInicio, indiceInicio + ITEMS_POR_PAGINA);
  const mostrandoDesde = totalRegistros === 0 ? 0 : indiceInicio + 1;
  const mostrandoHasta = Math.min(indiceInicio + ITEMS_POR_PAGINA, totalRegistros);

  function actualizarCarrito(items) {
    setCarrito(items);
    if (!items.some((item) => item.requiereReceta)) {
      setCodigoReceta('');
      setObservacionReceta('');
    }
  }

  function agregar(medicamentos) {
    const actualizado = new Map(carrito.map((item) => [item.idProducto, item]));
    for (const medicamento of medicamentos) {
      const actual = actualizado.get(medicamento.idProducto);
      const cantidad =
        (actual && cantidadValida(actual.cantidad) ? Number(actual.cantidad) : 0) + 1;
      if (cantidad > medicamento.stockActual) {
        setErrorVenta(
          `${medicamento.nombreComercial}. Cantidad disponible: ${medicamento.stockActual}.`
        );
        return;
      }
      actualizado.set(medicamento.idProducto, { ...medicamento, cantidad });
    }
    actualizarCarrito([...actualizado.values()]);
    setErrorVenta('');
    setVenta(null);
    setTicket(null);
    setErrorTicket('');
    buscador.current?.focus();
    buscador.current?.select();
  }

  function cambiarCantidad(id, cantidad) {
    setCarrito(carrito.map((item) => (item.idProducto === id ? { ...item, cantidad } : item)));
    setErrorVenta('');
  }

  function ajustarCantidad(item, delta) {
    const actual = cantidadValida(item.cantidad) ? Number(item.cantidad) : 1;
    const siguiente = Math.max(1, Math.min(item.stockActual, actual + delta));
    cambiarCantidad(item.idProducto, siguiente);
  }

  function validar(item) {
    if (!cantidadValida(item.cantidad)) return 'Ingrese una cantidad entera mayor que cero.';
    if (Number(item.cantidad) > item.stockActual) return `Cantidad disponible: ${item.stockActual}.`;
    return '';
  }

  function subtotal(item) {
    return validar(item) ? 0 : precioEnCentimos(item.precioVenta) * Number(item.cantidad);
  }

  function vaciarCarrito() {
    if (enviando || !carrito.length) return;
    actualizarCarrito([]);
    setErrorVenta('');
  }

  async function confirmar(event) {
    event.preventDefault();
    if (envio.current || !carrito.length || carrito.some(validar)) return;

    const constancia = requiereReceta
      ? {
          codigoReceta: codigoReceta.trim(),
          observacionReceta: observacionReceta.trim(),
        }
      : undefined;
    if (constancia && (!constancia.codigoReceta || !constancia.observacionReceta)) {
      setErrorVenta('Complete el código o número de receta y la observación de la constancia.');
      return;
    }

    envio.current = true;
    setEnviando(true);
    setErrorVenta('');
    setErrorTicket('');
    setVenta(null);
    setTicket(null);
    try {
      const registrada = await registrarVenta(
        carrito.map(({ idProducto, cantidad }) => ({
          idProducto,
          cantidad: Number(cantidad),
        })),
        constancia
      );
      setVenta(registrada);
      actualizarCarrito([]);
      setResultados([]);
      setTermino('');
      setPaginaActual(1);
      setBuscando(false);
      setRecargaCatalogo((prev) => prev + 1);
      await cargarTicket(registrada.idVenta);
    } catch (error) {
      const detalle = Object.entries(error.fieldErrors || {}).find(([campo]) =>
        campo.endsWith('.cantidad')
      )?.[1];
      const mensaje = detalle || error.message || 'No se pudo confirmar la venta.';
      setErrorVenta(
        !error.status || error.status >= 500
          ? `${mensaje} Verifique el historial antes de reintentar.`
          : mensaje
      );
    } finally {
      envio.current = false;
      setEnviando(false);
    }
  }

  async function cargarTicket(idVenta) {
    setCargandoTicket(true);
    setErrorTicket('');
    try {
      setTicket(await obtenerTicketVenta(idVenta));
    } catch (error) {
      setErrorTicket(
        error.message || 'La venta se registró, pero no se pudo consultar su ticket.'
      );
    } finally {
      setCargandoTicket(false);
    }
  }

  const total = carrito.reduce((suma, item) => suma + subtotal(item), 0);
  const hasTicketPanel = Boolean(ticket || cargandoTicket || errorTicket || venta);
  const pasoActual = ticket || cargandoTicket ? 3 : carrito.length > 0 ? 2 : 1;

  return (
    <div className="pos-shell">
      {/* ENCABEZADO PREMIUM DE PUNTO DE VENTA */}
      <header className="pos-hero-header">
        <div className="pos-hero-left">
          <div className="pos-hero-icon" aria-hidden="true">
            <ShoppingCart size={24} strokeWidth={2} />
          </div>
          <div>
            <h1 className="pos-hero-title">Punto de venta</h1>
            <p className="pos-hero-subtitle">
              Registro de ventas de medicamentos y productos farmacéuticos
            </p>
          </div>
        </div>

        <div className="pos-hero-right">
          <div className="pos-caja-chip">
            <div className="pos-caja-icon" aria-hidden="true">
              <Store size={19} strokeWidth={1.9} />
            </div>
            <div className="pos-caja-meta">
              <span className="pos-caja-title">Caja: Principal</span>
              <span className="pos-caja-status">
                <span className="pos-caja-dot" aria-hidden="true" />
                Activa
              </span>
            </div>
          </div>
        </div>

        {/* Curva decorativa corporativa inferior derecha */}
        <svg
          className="pos-hero-curve"
          viewBox="0 0 180 76"
          preserveAspectRatio="none"
          aria-hidden="true"
        >
          <path d="M22 76 C84 68, 138 46, 180 12 L180 76 Z" fill="#E60026" />
          <path
            d="M18 76 C82 67, 136 44, 180 8"
            fill="none"
            stroke="#FFDC00"
            strokeWidth="4.5"
            strokeLinecap="round"
          />
        </svg>
      </header>

      {/* INDICADOR DE PASOS DEL FLUJO DE VENTA */}
      <nav className="pos-stepper" aria-label="Pasos del proceso de venta">
        <div
          className={`pos-step ${
            pasoActual === 1 ? 'is-active' : pasoActual > 1 ? 'is-done' : ''
          }`}
        >
          <span className="pos-step-num">1</span>
          <span className="pos-step-label">Buscar y seleccionar productos</span>
        </div>

        <ChevronRight size={16} className="pos-step-arrow" aria-hidden="true" />

        <div
          className={`pos-step ${
            pasoActual === 2 ? 'is-active' : pasoActual > 2 ? 'is-done' : ''
          }`}
        >
          <span className="pos-step-num">2</span>
          <span className="pos-step-label">Revisar venta</span>
        </div>

        <ChevronRight size={16} className="pos-step-arrow" aria-hidden="true" />

        <div className={`pos-step ${pasoActual === 3 ? 'is-active' : ''}`}>
          <span className="pos-step-num">3</span>
          <span className="pos-step-label">Generar ticket</span>
        </div>
      </nav>

      {/* CONTENIDO PRINCIPAL: FLUJO DE BÚSQUEDA + CARRITO O ETAPA DE TICKET */}
      {!hasTicketPanel ? (
        <div className="pos-workspace">
        {/* COLUMNA IZQUIERDA: BUSCADOR + RESULTADOS PAGINADOS */}
        <div className="pos-left-col">
          <section className="pos-card pos-search-card" aria-labelledby="pos-busqueda">
            <label id="pos-busqueda" htmlFor="pos-termino" className="pos-card-heading">
              Buscar medicamento
            </label>

            <div className="pos-search-input-wrap">
              <Search size={18} className="pos-search-icon" aria-hidden="true" />
              <input
                id="pos-termino"
                ref={buscador}
                type="search"
                maxLength={150}
                placeholder="Nombre, principio activo o código..."
                aria-describedby="pos-busqueda-ayuda"
                value={termino}
                disabled={enviando}
                onChange={({ target }) => {
                  setTermino(target.value);
                  setResultados([]);
                  setPaginaActual(1);
                  setErrorBusqueda('');
                  setBuscando(Boolean(target.value.trim()));
                }}
                onKeyDown={(event) => {
                  if (
                    event.key === 'Enter' &&
                    (resultados.length === 1 || (termino.includes(',') && resultados.length))
                  ) {
                    event.preventDefault();
                    if (!event.repeat) agregar(resultados);
                  }
                }}
              />
            </div>

            <div className="pos-search-footer">
              <p id="pos-busqueda-ayuda" className="pos-search-hint">
                <Info size={14} aria-hidden="true" />
                <span>Puede pegar hasta tres códigos separados por comas.</span>
              </p>

              {termino.includes(',') && resultados.length > 1 && (
                <button
                  className="pos-add-all-btn"
                  type="button"
                  disabled={enviando}
                  onClick={() => agregar(resultados)}
                >
                  Agregar todos ({resultados.length})
                </button>
              )}
            </div>

            {errorBusqueda && (
              <p className="pos-inline-error" role="alert">
                {errorBusqueda}
              </p>
            )}
          </section>

          <section className="pos-card pos-results-card" aria-label="Resultados de búsqueda">
            <div className="pos-results-header">
              <h2>Resultados de búsqueda</h2>
              <span className="pos-count-pill">
                {totalRegistros} {totalRegistros === 1 ? 'producto encontrado' : 'productos encontrados'}
              </span>
            </div>

            {buscando || (cargandoInicial && !termino.trim()) ? (
              <p className="pos-empty-state" role="status">
                Buscando medicamentos disponibles…
              </p>
            ) : medicamentosPaginados.length === 0 ? (
              <p className="pos-empty-state">
                {termino.trim()
                  ? 'No se encontraron medicamentos que coincidan con la búsqueda.'
                  : 'No hay medicamentos activos disponibles.'}
              </p>
            ) : (
              <>
                <div className="pos-table-wrap">
                  <table className="pos-table">
                    <thead>
                      <tr>
                        <th>Producto</th>
                        <th>Presentación</th>
                        <th className="is-center">Stock</th>
                        <th className="is-right">Precio (S/)</th>
                        <th className="is-right">Acción</th>
                      </tr>
                    </thead>
                    <tbody>
                      {medicamentosPaginados.map((medicamento) => {
                        const stock = Number(medicamento.stockActual) || 0;
                        const stockClass =
                          stock <= 0 ? 'is-empty' : stock <= 10 ? 'is-low' : 'is-ok';

                        return (
                          <tr key={medicamento.idProducto}>
                            <td>
                              <div className="pos-prod-cell">
                                <strong className="pos-prod-name">
                                  {medicamento.nombreComercial}
                                </strong>
                                <span className="pos-prod-meta">
                                  {medicamento.principioActivo || medicamento.codigoProducto}
                                  {medicamento.codigoProducto
                                    ? ` · ${medicamento.codigoProducto}`
                                    : ''}
                                </span>
                                {medicamento.requiereReceta && (
                                  <span className="pos-receta-tag">
                                    <FileWarning size={12} aria-hidden="true" /> Receta retenida
                                  </span>
                                )}
                              </div>
                            </td>
                            <td className="pos-pres-cell">{medicamento.presentacion || '—'}</td>
                            <td className="is-center">
                              <span className={`pos-stock-pill ${stockClass}`}>{stock}</span>
                            </td>
                            <td className="is-right pos-price-cell">
                              {precioNumero(medicamento.precioVenta)}
                            </td>
                            <td className="is-right">
                              <button
                                className="pos-add-btn"
                                type="button"
                                disabled={enviando || stock <= 0}
                                aria-label={`Agregar ${medicamento.nombreComercial}`}
                                onClick={() => agregar([medicamento])}
                              >
                                <ShoppingCart size={14} strokeWidth={2.2} aria-hidden="true" />
                                <span>Agregar</span>
                              </button>
                            </td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>

                {/* PAGINACIÓN DE RESULTADOS */}
                <div className="pos-pagination" aria-label="Paginación de medicamentos">
                  <span className="pos-pagination-info">
                    Mostrando {mostrandoDesde}–{mostrandoHasta} de {totalRegistros}
                  </span>
                  <div className="pos-pagination-controls">
                    <button
                      type="button"
                      className="pos-page-btn"
                      disabled={paginaSegura <= 1}
                      onClick={() => setPaginaActual((p) => Math.max(1, p - 1))}
                    >
                      <ChevronLeft size={15} aria-hidden="true" />
                      <span>Anterior</span>
                    </button>
                    <span className="pos-page-indicator">
                      Página {paginaSegura} de {totalPaginas}
                    </span>
                    <button
                      type="button"
                      className="pos-page-btn"
                      disabled={paginaSegura >= totalPaginas}
                      onClick={() => setPaginaActual((p) => Math.min(totalPaginas, p + 1))}
                    >
                      <span>Siguiente</span>
                      <ChevronRight size={15} aria-hidden="true" />
                    </button>
                  </div>
                </div>
              </>
            )}
          </section>
        </div>

        {/* COLUMNA DERECHA: CARRITO DE COMPRA */}
        <form className="pos-cart-card" onSubmit={confirmar} noValidate>
          <div className="pos-cart-header">
            <div className="pos-cart-title-wrap">
              <ShoppingCart size={20} strokeWidth={2} aria-hidden="true" />
              <h2>Carrito</h2>
            </div>
            <span className="pos-cart-badge">
              {carrito.length} {carrito.length === 1 ? 'producto' : 'productos'}
            </span>
          </div>

          <div className="pos-cart-body">
            {carrito.length === 0 ? (
              <div className="pos-cart-empty">
                <ShoppingCart size={28} strokeWidth={1.6} aria-hidden="true" />
                <p>Agregue medicamentos desde la lista para iniciar la venta.</p>
              </div>
            ) : (
              <div className="pos-cart-table-wrap">
                <table className="pos-cart-table">
                  <thead>
                    <tr>
                      <th>Producto</th>
                      <th className="is-center">Cant.</th>
                      <th className="is-right">P. Unit. (S/)</th>
                      <th className="is-right">Subtotal (S/)</th>
                      <th aria-label="Eliminar" />
                    </tr>
                  </thead>
                  <tbody>
                    {carrito.map((item) => {
                      const error = validar(item);
                      return (
                        <tr key={item.idProducto}>
                          <td>
                            <div className="pos-cart-prod">
                              <strong>{item.nombreComercial}</strong>
                              <small>{item.presentacion || item.codigoProducto}</small>
                              {item.requiereReceta && (
                                <small className="pos-cart-receta">Requiere receta retenida</small>
                              )}
                              {error && (
                                <small
                                  className="pos-inline-error"
                                  id={`pos-error-${item.idProducto}`}
                                >
                                  {error}
                                </small>
                              )}
                            </div>
                          </td>
                          <td className="is-center">
                            <div className="pos-qty-stepper">
                              <button
                                type="button"
                                className="pos-qty-btn"
                                disabled={enviando || Number(item.cantidad) <= 1}
                                aria-label={`Disminuir cantidad de ${item.nombreComercial}`}
                                onClick={() => ajustarCantidad(item, -1)}
                              >
                                <Minus size={13} />
                              </button>
                              <input
                                type="number"
                                min="1"
                                step="1"
                                max={item.stockActual}
                                disabled={enviando}
                                aria-label={`Cantidad de ${item.nombreComercial}`}
                                aria-invalid={Boolean(error)}
                                aria-describedby={
                                  error ? `pos-error-${item.idProducto}` : undefined
                                }
                                value={item.cantidad}
                                onChange={(event) =>
                                  cambiarCantidad(item.idProducto, event.target.value)
                                }
                              />
                              <button
                                type="button"
                                className="pos-qty-btn"
                                disabled={enviando || Number(item.cantidad) >= item.stockActual}
                                aria-label={`Aumentar cantidad de ${item.nombreComercial}`}
                                onClick={() => ajustarCantidad(item, 1)}
                              >
                                <Plus size={13} />
                              </button>
                            </div>
                          </td>
                          <td className="is-right pos-num-cell">
                            {precioNumero(item.precioVenta)}
                          </td>
                          <td className="is-right pos-num-cell is-bold">
                            {error ? '—' : (subtotal(item) / 100).toFixed(2)}
                          </td>
                          <td className="is-right">
                            <button
                              type="button"
                              className="pos-remove-btn"
                              disabled={enviando}
                              aria-label={`Quitar ${item.nombreComercial}`}
                              title="Quitar del carrito"
                              onClick={() => {
                                actualizarCarrito(
                                  carrito.filter((p) => p.idProducto !== item.idProducto)
                                );
                                setErrorVenta('');
                              }}
                            >
                              <Trash2 size={16} />
                            </button>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            )}

            {requiereReceta && (
              <fieldset className="pos-constancia" disabled={enviando}>
                <legend>Constancia de receta retenida</legend>
                <label htmlFor="pos-codigo-receta">Código o número de receta</label>
                <input
                  id="pos-codigo-receta"
                  maxLength={50}
                  required
                  value={codigoReceta}
                  onChange={(event) => setCodigoReceta(event.target.value)}
                />
                <label htmlFor="pos-observacion-receta">
                  Observación del documento físico retenido
                </label>
                <textarea
                  id="pos-observacion-receta"
                  maxLength={255}
                  rows={2}
                  required
                  value={observacionReceta}
                  onChange={(event) => setObservacionReceta(event.target.value)}
                />
              </fieldset>
            )}

            {errorVenta && (
              <p className="pos-error-banner" role="alert">
                {errorVenta}
              </p>
            )}
          </div>

          <div className="pos-cart-footer">
            <div className="pos-subtotal-row">
              <span>Subtotal</span>
              <strong>{dinero(total)}</strong>
            </div>

            <div className="pos-total-box" aria-live="polite">
              <span>Total</span>
              <strong>{dinero(total)}</strong>
            </div>

            <div className="pos-cart-actions">
              <button
                type="button"
                className="pos-clear-btn"
                disabled={enviando || !carrito.length}
                onClick={vaciarCarrito}
              >
                <Trash2 size={16} aria-hidden="true" />
                <span>Vaciar carrito</span>
              </button>

              <button
                className="pos-confirm-btn"
                type="submit"
                disabled={enviando || !carrito.length || carrito.some(validar)}
              >
                <Check size={17} strokeWidth={2.4} aria-hidden="true" />
                <span>{enviando ? 'Registrando…' : 'Confirmar venta'}</span>
              </button>
            </div>
          </div>
        </form>
        </div>
      ) : (
        <div className="pos-ticket-stage">
          <aside className="pos-ticket-panel" aria-label="Ticket de venta generado">
            <div className="pos-ticket-panel-head">
              <div className="pos-ticket-panel-title">
                <Receipt size={18} strokeWidth={2.1} aria-hidden="true" />
                <span>Ticket de venta</span>
              </div>
              {venta && <span className="pos-ticket-folio">{venta.numeroTicket}</span>}
            </div>

            <div className="pos-ticket-panel-body">
              {venta && (
                <p className="pos-ticket-ok-strip" role="status">
                  Venta registrada por{' '}
                  <strong>{dinero(precioEnCentimos(venta.total))}</strong>
                </p>
              )}

              {cargandoTicket && (
                <p className="pos-info-banner" role="status">
                  Generando ticket de la venta confirmada…
                </p>
              )}

              {errorTicket && (
                <div className="pos-error-banner" role="alert">
                  <span>{errorTicket}</span>
                  {venta?.idVenta && (
                    <button
                      type="button"
                      className="pos-retry-btn"
                      disabled={cargandoTicket}
                      onClick={() => cargarTicket(venta.idVenta)}
                    >
                      Reintentar consulta del ticket
                    </button>
                  )}
                </div>
              )}

              {ticket && (
                <TicketTermico
                  ticket={ticket}
                  onCerrar={() => {
                    setTicket(null);
                    setVenta(null);
                    setErrorTicket('');
                  }}
                />
              )}

              <button
                type="button"
                className="pos-new-sale-btn"
                onClick={() => {
                  setTicket(null);
                  setVenta(null);
                  setErrorTicket('');
                  setTimeout(() => buscador.current?.focus(), 40);
                }}
              >
                <Plus size={16} strokeWidth={2.2} aria-hidden="true" />
                <span>Nueva venta</span>
              </button>
            </div>
          </aside>
        </div>
      )}
    </div>
  );
}
