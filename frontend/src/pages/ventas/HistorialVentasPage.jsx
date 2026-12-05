import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertCircle,
  Calendar,
  CheckCircle2,
  Eye,
  Layers,
  Lock,
  Printer,
  Receipt,
  RefreshCw,
  Search,
  ShieldCheck,
  User,
  Users,
  X,
} from 'lucide-react';
import { listarHistorialVentas, obtenerDetalleVenta, obtenerTicketVenta } from '../../api/ventasApi';
import { listarUsuarios } from '../../api/usuariosApi';
import { useAuth } from '../../context/useAuth';
import TicketTermico from '../../components/TicketTermico.jsx';
import { formatearFechaHoraCorta } from '../../utils/dateFormatUtils';
import './HistorialVentasPage.css';

function formatearMoneda(monto) {
  const valor = Number(monto ?? 0);
  return `S/ ${valor.toFixed(2)}`;
}

export default function HistorialVentasPage() {
  const { rol, usuario } = useAuth();
  const esAdministradora = rol === 'ADMINISTRADORA';

  const [ventas, setVentas] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [busqueda, setBusqueda] = useState('');
  const [filtroUsuarioId, setFiltroUsuarioId] = useState('');
  const [usuariosFiltro, setUsuariosFiltro] = useState([]);

  const [detalleSeleccionado, setDetalleSeleccionado] = useState(null);
  const [loadingDetalle, setLoadingDetalle] = useState(false);
  const [errorDetalle, setErrorDetalle] = useState('');
  const [ticketSeleccionado, setTicketSeleccionado] = useState(null);
  const [loadingTicket, setLoadingTicket] = useState(false);
  const [errorTicket, setErrorTicket] = useState('');

  const cargarHistorial = useCallback(async (idUsuario = filtroUsuarioId) => {
    setLoading(true);
    setError('');
    try {
      const data = await listarHistorialVentas(idUsuario ? Number(idUsuario) : null);
      setVentas(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err.message || 'No se pudo cargar el historial de ventas.');
    } finally {
      setLoading(false);
    }
  }, [filtroUsuarioId]);

  useEffect(() => {
    let active = true;
    const promesas = [listarHistorialVentas(null)];
    if (esAdministradora) {
      promesas.push(listarUsuarios().catch(() => []));
    }

    Promise.all(promesas)
      .then(([dataVentas, dataUsuarios]) => {
        if (!active) return;
        setVentas(Array.isArray(dataVentas) ? dataVentas : []);
        if (esAdministradora && Array.isArray(dataUsuarios)) {
          setUsuariosFiltro(dataUsuarios);
        }
        setError('');
      })
      .catch((err) => {
        if (active) {
          setError(err.message || 'No se pudo cargar el historial de ventas.');
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [esAdministradora]);

  const handleFiltroUsuarioChange = (event) => {
    const nuevoId = event.target.value;
    setFiltroUsuarioId(nuevoId);
    cargarHistorial(nuevoId);
  };

  const handleVerDetalle = async (idVenta) => {
    setLoadingDetalle(true);
    setErrorDetalle('');
    setDetalleSeleccionado(null);
    try {
      const detalle = await obtenerDetalleVenta(idVenta);
      setDetalleSeleccionado(detalle);
    } catch (err) {
      setErrorDetalle(err.message || 'No se pudo obtener el detalle de la venta.');
    } finally {
      setLoadingDetalle(false);
    }
  };

  const handleVerTicket = async (idVenta) => {
    setLoadingTicket(true);
    setErrorTicket('');
    setTicketSeleccionado(null);
    try {
      setTicketSeleccionado(await obtenerTicketVenta(idVenta));
    } catch (err) {
      setErrorTicket(err.message || 'No se pudo consultar el ticket de la venta.');
    } finally {
      setLoadingTicket(false);
    }
  };

  const cerrarModal = () => {
    setDetalleSeleccionado(null);
    setErrorDetalle('');
  };

  const ventasFiltradas = useMemo(() => {
    const termino = busqueda.trim().toLowerCase();
    if (!termino) return ventas;
    return ventas.filter((venta) => {
      const coincideTicket = venta.numeroTicket?.toLowerCase().includes(termino);
      const coincideEstado = venta.estado?.toLowerCase().includes(termino);
      const coincideTrabajadora =
        esAdministradora &&
        (venta.nombreUsuario?.toLowerCase().includes(termino) ||
          venta.codigoUsuario?.toLowerCase().includes(termino));
      return coincideTicket || coincideEstado || coincideTrabajadora;
    });
  }, [ventas, busqueda, esAdministradora]);

  const totalAcumulado = useMemo(
    () => ventasFiltradas.reduce((acc, item) => acc + Number(item.total ?? 0), 0),
    [ventasFiltradas]
  );

  return (
    <main className="ventas-shell">
      <header className="ventas-header">
        <div className="ventas-brand-block">
          <div className="ventas-brand-badge" aria-hidden="true">
            <Receipt size={24} strokeWidth={2} />
          </div>
          <div className="ventas-brand-copy">
            <span className="ventas-eyebrow">
              {esAdministradora ? 'Supervisión Administrativa' : 'Privacidad entre Turnos'}
            </span>
            <h1>
              {esAdministradora ? 'Historial Global de Ventas' : 'Mi Historial de Ventas'}
            </h1>
            <p className="ventas-subtitle">
              {esAdministradora
                ? 'Visualizando las operaciones registradas por todo el personal de la botica.'
                : `Mostrando únicamente las ventas registradas con tu cuenta (${usuario?.codigoUsuario || 'actual'}).`}
            </p>
          </div>
        </div>

        <div className="ventas-stats">
          <div className="ventas-stat-chip">
            <div className="ventas-stat-icon is-indigo" aria-hidden="true">
              <Layers size={19} strokeWidth={2} />
            </div>
            <div className="ventas-stat-meta">
              <span className="ventas-stat-label">Operaciones</span>
              <strong className="ventas-stat-value">{ventasFiltradas.length}</strong>
            </div>
          </div>
          <div className="ventas-stat-chip is-total">
            <div className="ventas-stat-icon is-green" aria-hidden="true">
              <Receipt size={19} strokeWidth={2} />
            </div>
            <div className="ventas-stat-meta">
              <span className="ventas-stat-label">Total mostrado</span>
              <strong className="ventas-stat-value">{formatearMoneda(totalAcumulado)}</strong>
            </div>
          </div>
        </div>

        <svg
          className="ventas-header-curve"
          viewBox="0 0 180 76"
          preserveAspectRatio="none"
          aria-hidden="true"
        >
          <path d="M26 76 C88 68, 140 46, 180 12 L180 76 Z" fill="#E60026" />
          <path
            d="M22 76 C86 67, 138 44, 180 8"
            fill="none"
            stroke="#FFDC00"
            strokeWidth="4.5"
            strokeLinecap="round"
          />
        </svg>
      </header>

      <section
        className={`ventas-scope-banner ${esAdministradora ? 'scope-admin' : 'scope-worker'}`}
        role="status"
      >
        {esAdministradora ? (
          <>
            <ShieldCheck size={18} />
            <span>
              <strong>Acceso completo (ADMINISTRADOR):</strong> Puedes auditar ventas y detalles de
              todos los trabajadores.
            </span>
          </>
        ) : (
          <>
            <Lock size={18} />
            <span>
              <strong>Vista restringida (TRABAJADOR):</strong> Por seguridad operativa, solo tienes
              acceso a tus propias ventas.
            </span>
          </>
        )}
      </section>

      {error && (
        <div className="ventas-alert ventas-alert-error" role="alert">
          <AlertCircle size={18} />
          <span>{error}</span>
        </div>
      )}

      {errorDetalle && (
        <div className="ventas-alert ventas-alert-error" role="alert">
          <AlertCircle size={18} />
          <span>{errorDetalle}</span>
        </div>
      )}

      {errorTicket && (
        <div className="ventas-alert ventas-alert-error" role="alert">
          <AlertCircle size={18} />
          <span>{errorTicket}</span>
        </div>
      )}

      <section className="ventas-card">
        <div className="ventas-toolbar">
          <div className="ventas-search-box">
            <Search size={16} />
            <input
              type="search"
              value={busqueda}
              onChange={(e) => setBusqueda(e.target.value)}
              placeholder={
                esAdministradora
                  ? 'Buscar por ticket, estado o trabajador...'
                  : 'Buscar por número de ticket o estado...'
              }
              aria-label="Buscar en historial de ventas"
            />
          </div>
          {esAdministradora && (
            <>
              <div className="ventas-toolbar-sep" aria-hidden="true" />
              <div className="ventas-user-filter-wrap">
                <Users size={16} className="ventas-filter-icon" aria-hidden="true" />
                <select
                  className="ventas-user-filter"
                  aria-label="Filtrar por trabajador responsable"
                  value={filtroUsuarioId}
                  onChange={handleFiltroUsuarioChange}
                  disabled={loading}
                >
                  <option value="">Todos los trabajadores</option>
                  {usuariosFiltro.map((u) => (
                    <option key={u.idUsuario} value={String(u.idUsuario)}>
                      {u.nombres} {u.apellidos} ({u.codigoUsuario})
                      {u.activo ? '' : ' · Inactivo'}
                    </option>
                  ))}
                </select>
              </div>
            </>
          )}
          <button
            type="button"
            className="ventas-btn-refresh"
            onClick={() => cargarHistorial(filtroUsuarioId)}
            disabled={loading}
          >
            <RefreshCw size={15} className={loading ? 'spin' : ''} />
            <span>Actualizar</span>
          </button>
        </div>

        {loading ? (
          <div className="ventas-empty-state">Cargando historial de ventas...</div>
        ) : ventasFiltradas.length === 0 ? (
          <div className="ventas-empty-state">
            No se encontraron ventas registradas para mostrar.
          </div>
        ) : (
          <div className="ventas-table-wrap">
            <table className="ventas-table">
              <thead>
                <tr>
                  <th>Ticket</th>
                  <th>Fecha y hora</th>
                  {esAdministradora && <th>Trabajador</th>}
                  <th>Ítems</th>
                  <th>Total</th>
                  <th>Estado</th>
                  <th className="col-actions">Acciones</th>
                </tr>
              </thead>
              <tbody>
                {ventasFiltradas.map((venta) => (
                  <tr key={venta.idVenta}>
                    <td>
                      <code className="ticket-code">{venta.numeroTicket}</code>
                    </td>
                    <td>
                      <span className="fecha-cell">
                        <Calendar size={14} aria-hidden="true" />
                        <span>{formatearFechaHoraCorta(venta.fechaVenta)}</span>
                      </span>
                    </td>
                    {esAdministradora && (
                      <td>
                        <div className="worker-row">
                          <span className="worker-avatar" aria-hidden="true">
                            <User size={15} strokeWidth={2} />
                          </span>
                          <div className="worker-cell">
                            <strong>{venta.nombreUsuario}</strong>
                            <span>{venta.codigoUsuario}</span>
                          </div>
                        </div>
                      </td>
                    )}
                    <td className="items-cell">{venta.cantidadItems}</td>
                    <td className="amount-cell">{formatearMoneda(venta.total)}</td>
                    <td>
                      <span className="estado-badge">
                        <CheckCircle2 size={13} strokeWidth={2.3} aria-hidden="true" />
                        <span>{venta.estado}</span>
                      </span>
                    </td>
                    <td className="col-actions">
                      <div className="ventas-actions-group">
                        <button
                          type="button"
                          className="ventas-btn-detail"
                          onClick={() => handleVerDetalle(venta.idVenta)}
                        >
                          <Eye size={15} />
                          <span>Ver detalle</span>
                        </button>
                        <button
                          type="button"
                          className="ventas-btn-ticket"
                          onClick={() => handleVerTicket(venta.idVenta)}
                          title="Ver o reimprimir ticket"
                        >
                          <Printer size={15} />
                          <span>Ticket</span>
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {(loadingDetalle || detalleSeleccionado) && (
        <div className="ventas-modal-backdrop" role="dialog" aria-modal="true">
          <div className="ventas-modal">
            <div className="ventas-modal-header">
              <div>
                <span className="ventas-eyebrow">Comprobante Interno</span>
                <h2>
                  {loadingDetalle
                    ? 'Cargando detalle...'
                    : `Ticket ${detalleSeleccionado.numeroTicket}`}
                </h2>
              </div>
              <button
                type="button"
                className="ventas-modal-close"
                onClick={cerrarModal}
                aria-label="Cerrar detalle"
              >
                <X size={18} />
              </button>
            </div>

            {loadingDetalle ? (
              <div className="ventas-empty-state">Consultando información de la venta...</div>
            ) : (
              detalleSeleccionado && (
                <div className="ventas-modal-body">
                  <div className="ventas-meta-grid">
                    <div>
                      <span className="meta-label">Fecha de venta</span>
                      <strong>{formatearFechaHoraCorta(detalleSeleccionado.fechaVenta)}</strong>
                    </div>
                    <div>
                      <span className="meta-label">Responsable</span>
                      <strong>
                        {detalleSeleccionado.nombreUsuario} ({detalleSeleccionado.codigoUsuario})
                      </strong>
                    </div>
                    <div>
                      <span className="meta-label">Estado</span>
                      <strong>{detalleSeleccionado.estado}</strong>
                    </div>
                    <div>
                      <span className="meta-label">Total</span>
                      <strong className="amount-cell">
                        {formatearMoneda(detalleSeleccionado.total)}
                      </strong>
                    </div>
                  </div>

                  {detalleSeleccionado.codigoReceta && (
                    <section aria-labelledby="ventas-constancia">
                      <h3 id="ventas-constancia">Constancia de receta retenida</h3>
                      <div className="ventas-meta-grid">
                        <div>
                          <span className="meta-label">Código o número de receta</span>
                          <strong>{detalleSeleccionado.codigoReceta}</strong>
                        </div>
                        <div>
                          <span className="meta-label">Observación del documento físico retenido</span>
                          <strong>{detalleSeleccionado.observacionReceta}</strong>
                        </div>
                      </div>
                    </section>
                  )}

                  <div className="ventas-table-wrap">
                    <table className="ventas-table">
                      <thead>
                        <tr>
                          <th>Producto</th>
                          <th>Lote</th>
                          <th>Cant.</th>
                          <th>P. Unit.</th>
                          <th>Subtotal</th>
                        </tr>
                      </thead>
                      <tbody>
                        {(detalleSeleccionado.detalles || []).map((item) => (
                          <tr key={item.idDetalle}>
                            <td>{item.nombreProducto}</td>
                            <td>
                              <code className="ticket-code">{item.numeroLote}</code>
                            </td>
                            <td>{item.cantidad}</td>
                            <td>{formatearMoneda(item.precioUnitario)}</td>
                            <td className="amount-cell">{formatearMoneda(item.subtotal)}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </div>
              )
            )}
          </div>
        </div>
      )}
      {(loadingTicket || ticketSeleccionado) && (
        <div className="ventas-modal-backdrop" role="dialog" aria-modal="true" aria-label="Ticket de venta">
          <div className="ventas-modal">
            <div className="ventas-modal-header">
              <div>
                <span className="ventas-eyebrow">Copia de ticket interno</span>
                <h2>{loadingTicket ? 'Consultando ticket…' : ticketSeleccionado.numeroOperacion}</h2>
              </div>
              <button
                type="button"
                className="ventas-modal-close"
                onClick={() => setTicketSeleccionado(null)}
                disabled={loadingTicket}
                aria-label="Cerrar ticket"
              >
                <X size={18} />
              </button>
            </div>
            {loadingTicket ? (
              <div className="ventas-empty-state">Consultando la venta sin modificar su inventario…</div>
            ) : (
              <div className="ventas-modal-body">
                <TicketTermico ticket={ticketSeleccionado} onCerrar={() => setTicketSeleccionado(null)} />
              </div>
            )}
          </div>
        </div>
      )}
    </main>
  );
}
