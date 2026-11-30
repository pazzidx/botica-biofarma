import { useEffect, useRef, useState } from 'react';
import { FileWarning, ShoppingCart } from 'lucide-react';
import { buscarDisponibilidadVenta, obtenerTicketVenta, registrarVenta } from '../../api/ventasApi';
import TicketTermico from '../../components/TicketTermico.jsx';
import '../inventario/ConsultaStockPage.css';
import './PuntoVentaPage.css';

const dinero = centimos => `S/ ${(centimos / 100).toFixed(2)}`;
const precioEnCentimos = precio => Math.round(Number(precio) * 100);
const cantidadValida = cantidad => Number.isInteger(Number(cantidad)) && Number(cantidad) > 0;
const codigosBusqueda = termino => termino.split(',').map(codigo => codigo.trim()).filter(Boolean);

export default function PuntoVentaPage() {
  const [termino, setTermino] = useState('');
  const [resultados, setResultados] = useState([]);
  const [carrito, setCarrito] = useState([]);
  const [codigoReceta, setCodigoReceta] = useState('');
  const [observacionReceta, setObservacionReceta] = useState('');
  const requiereReceta = carrito.some(item => item.requiereReceta);
  const [buscando, setBuscando] = useState(false);
  const [errorBusqueda, setErrorBusqueda] = useState('');
  const [errorVenta, setErrorVenta] = useState('');
  const [errorTicket, setErrorTicket] = useState('');
  const [venta, setVenta] = useState(null);
  const [ticket, setTicket] = useState(null);
  const [cargandoTicket, setCargandoTicket] = useState(false);
  const [enviando, setEnviando] = useState(false);
  const envio = useRef(false);
  const buscador = useRef(null);

  useEffect(() => {
    const buscar = event => {
      if (event.key === 'F2') {
        event.preventDefault();
        buscador.current?.focus();
      }
    };
    buscador.current?.focus();
    window.addEventListener('keydown', buscar);
    return () => window.removeEventListener('keydown', buscar);
  }, []);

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
          const grupos = await Promise.all(codigos.map(codigo => buscarDisponibilidadVenta(codigo, controller.signal)));
          if (controller.signal.aborted) return;
          const encontrados = grupos.map((grupo, indice) => grupo.find(
            item => item.codigoProducto.toLowerCase() === codigos[indice].toLowerCase(),
          ));
          if (encontrados.some(item => !item)) {
            setErrorBusqueda('Revise los códigos. Al menos uno no corresponde a un medicamento activo.');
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

  function actualizarCarrito(items) {
    setCarrito(items);
    if (!items.some(item => item.requiereReceta)) {
      setCodigoReceta('');
      setObservacionReceta('');
    }
  }

  function agregar(medicamentos) {
    const actualizado = new Map(carrito.map(item => [item.idProducto, item]));
    for (const medicamento of medicamentos) {
      const actual = actualizado.get(medicamento.idProducto);
      const cantidad = (actual && cantidadValida(actual.cantidad) ? Number(actual.cantidad) : 0) + 1;
      if (cantidad > medicamento.stockActual) {
        setErrorVenta(`${medicamento.nombreComercial}. Cantidad disponible: ${medicamento.stockActual}.`);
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
    setCarrito(carrito.map(item => item.idProducto === id ? { ...item, cantidad } : item));
    setErrorVenta('');
  }

  function validar(item) {
    if (!cantidadValida(item.cantidad)) return 'Ingrese una cantidad entera mayor que cero.';
    if (Number(item.cantidad) > item.stockActual) return `Cantidad disponible: ${item.stockActual}.`;
    return '';
  }

  function subtotal(item) {
    return validar(item) ? 0 : precioEnCentimos(item.precioVenta) * Number(item.cantidad);
  }

  async function confirmar(event) {
    event.preventDefault();
    if (envio.current || !carrito.length || carrito.some(validar)) return;

    const constancia = requiereReceta ? {
      codigoReceta: codigoReceta.trim(),
      observacionReceta: observacionReceta.trim(),
    } : undefined;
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
      const registrada = await registrarVenta(carrito.map(({ idProducto, cantidad }) => ({
        idProducto, cantidad: Number(cantidad),
      })), constancia);
      setVenta(registrada);
      actualizarCarrito([]);
      setResultados([]);
      setTermino('');
      setBuscando(false);
      await cargarTicket(registrada.idVenta);
    } catch (error) {
      const detalle = Object.entries(error.fieldErrors || {})
        .find(([campo]) => campo.endsWith('.cantidad'))?.[1];
      const mensaje = detalle || error.message || 'No se pudo confirmar la venta.';
      setErrorVenta(!error.status || error.status >= 500
        ? `${mensaje} Verifique el historial antes de reintentar.`
        : mensaje);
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
      setErrorTicket(error.message || 'La venta se registró, pero no se pudo consultar su ticket.');
    } finally {
      setCargandoTicket(false);
    }
  }

  const total = carrito.reduce((suma, item) => suma + subtotal(item), 0);

  return (
    <div className="consulta-stock-shell">
      <header className="consulta-header">
        <div className="consulta-brand">
          <div className="consulta-badge" aria-hidden="true"><ShoppingCart size={24} /></div>
          <div><h1>Punto de venta</h1><p className="consulta-subtitle">Registro de ventas</p></div>
        </div>
      </header>
      {venta && <p className="consulta-status-box" role="status">
        Venta {venta.numeroTicket} registrada por {dinero(precioEnCentimos(venta.total))}.
      </p>}
      {cargandoTicket && <p role="status">Generando ticket de la venta confirmada…</p>}
      {errorTicket && <div className="consulta-alert-error" role="alert">
        <span>{errorTicket}</span>
        {venta?.idVenta && (
          <button type="button" disabled={cargandoTicket} onClick={() => cargarTicket(venta.idVenta)}>
            Reintentar consulta del ticket
          </button>
        )}
      </div>}
      {ticket && <TicketTermico ticket={ticket} />}
      <div className="pos-grid">
        <section className="consulta-search-card" aria-labelledby="pos-busqueda">
          <label id="pos-busqueda" htmlFor="pos-termino">Buscar medicamento (F2)</label>
          <input
            id="pos-termino"
            ref={buscador}
            type="search"
            maxLength={150}
            placeholder="Nombre, principio activo o código"
            aria-describedby="pos-busqueda-ayuda"
            value={termino}
            disabled={enviando}
            onChange={({ target }) => {
              setTermino(target.value);
              setResultados([]);
              setErrorBusqueda('');
              setBuscando(Boolean(target.value.trim()));
            }}
            onKeyDown={event => {
              if (event.key === 'Enter' && (resultados.length === 1 || (termino.includes(',') && resultados.length))) {
                event.preventDefault();
                if (!event.repeat) agregar(resultados);
              }
            }}
          />
          <p id="pos-busqueda-ayuda">Puede pegar hasta tres códigos separados por comas.</p>
          {buscando && <p role="status">Buscando…</p>}
          {termino.includes(',') && resultados.length > 1 && (
            <button className="consulta-submit-btn" type="button" disabled={enviando}
              onClick={() => agregar(resultados)}>Agregar todos</button>
          )}
          {errorBusqueda && <p className="consulta-validation-msg" role="alert">{errorBusqueda}</p>}
          {!buscando && termino.trim() && !resultados.length && !errorBusqueda && <p>No hay resultados.</p>}
          <ul className="pos-resultados">
            {[...new Map(resultados.map(item => [item.idProducto, item])).values()].map(medicamento => (
              <li key={medicamento.idProducto}>
                <div>
                  <strong>{medicamento.nombreComercial}</strong>
                  <small>{medicamento.codigoProducto} · {medicamento.presentacion} · Stock {medicamento.stockActual}</small>
                  {medicamento.requiereReceta && (
                    <span className="receta-tag">
                      <FileWarning size={12} aria-hidden="true" /> Receta retenida
                    </span>
                  )}
                </div>
                <button className="consulta-submit-btn" type="button" disabled={enviando || medicamento.stockActual <= 0}
                  aria-label={`Agregar ${medicamento.nombreComercial}`}
                  onClick={() => agregar([medicamento])}>
                  {dinero(precioEnCentimos(medicamento.precioVenta))} · Agregar
                </button>
              </li>
            ))}
          </ul>
        </section>
        <form className="consulta-search-card pos-carrito" onSubmit={confirmar} noValidate>
          <h2>Carrito</h2>
          {carrito.length === 0 && <p>Agregue medicamentos para iniciar la venta.</p>}
          <ul className="pos-resultados">
            {carrito.map(item => {
              const error = validar(item);
              return (
                <li key={item.idProducto}>
                  <div>
                    <strong>{item.nombreComercial}</strong>
                    <small>{dinero(precioEnCentimos(item.precioVenta))} por unidad</small>
                    {item.requiereReceta && <small className="consulta-validation-msg">Requiere receta retenida</small>}
                    {error && <small className="consulta-validation-msg" id={`pos-error-${item.idProducto}`}>{error}</small>}
                  </div>
                  <input type="number" min="1" step="1" max={item.stockActual} disabled={enviando}
                    aria-label={`Cantidad de ${item.nombreComercial}`}
                    aria-invalid={Boolean(error)}
                    aria-describedby={error ? `pos-error-${item.idProducto}` : undefined}
                    value={item.cantidad} onChange={event => cambiarCantidad(item.idProducto, event.target.value)} />
                  <strong>{error ? '—' : dinero(subtotal(item))}</strong>
                  <button type="button" className="pos-quitar" disabled={enviando}
                    aria-label={`Quitar ${item.nombreComercial}`}
                    onClick={() => {
                      actualizarCarrito(carrito.filter(producto => producto.idProducto !== item.idProducto));
                      setErrorVenta('');
                    }}>Quitar</button>
                </li>
              );
            })}
          </ul>
          {requiereReceta && (
            <fieldset className="pos-constancia" disabled={enviando}>
              <legend>Constancia de receta retenida</legend>
              <label htmlFor="pos-codigo-receta">Código o número de receta</label>
              <input id="pos-codigo-receta" maxLength={50} required value={codigoReceta}
                onChange={event => setCodigoReceta(event.target.value)} />
              <label htmlFor="pos-observacion-receta">Observación del documento físico retenido</label>
              <textarea id="pos-observacion-receta" maxLength={255} rows={2} required value={observacionReceta}
                onChange={event => setObservacionReceta(event.target.value)} />
            </fieldset>
          )}
          {errorVenta && <p className="consulta-alert-error" role="alert">{errorVenta}</p>}
          <div className="pos-total" aria-live="polite">Total <strong>{dinero(total)}</strong></div>
          <button className="consulta-submit-btn" type="submit" disabled={enviando || !carrito.length || carrito.some(validar)}>
            {enviando ? 'Registrando…' : 'Confirmar venta'}
          </button>
        </form>
      </div>
    </div>
  );
}
