import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertTriangle,
  BarChart3,
  Calendar,
  Coins,
  PackageCheck,
  Printer,
  RefreshCw,
  Search,
  ShoppingBag,
  Users,
} from 'lucide-react';
import { obtenerReporteDiario } from '../../api/reportesApi';
import {
  filtrarInventarioCierre,
  formatearFechaDisplay,
  formatearMonedaSoles,
  obtenerClaseEstadoStock,
  obtenerFechaHoyIso,
} from './reporteDiarioUtils';
import './ReporteDiarioPage.css';

const ITEMS_PER_PAGE = 8;

const FILTROS_ESTADO = [
  { id: 'TODOS', label: 'Todos' },
  { id: 'Normal', label: 'Normal' },
  { id: 'Stock Bajo', label: 'Stock Bajo' },
  { id: 'Agotado', label: 'Agotado' },
];

export default function ReporteDiarioPage() {
  const fechaHoy = useMemo(() => obtenerFechaHoyIso(), []);
  const [fechaSeleccionada, setFechaSeleccionada] = useState(fechaHoy);
  const [reporte, setReporte] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [busquedaInventario, setBusquedaInventario] = useState('');
  const [filtroEstado, setFiltroEstado] = useState('TODOS');
  const [currentPage, setCurrentPage] = useState(1);

  const cargarReporte = useCallback(async (fechaConsulta) => {
    setLoading(true);
    setError('');
    try {
      const data = await obtenerReporteDiario(fechaConsulta);
      setReporte(data);
      setCurrentPage(1);
    } catch (err) {
      setError(err?.message || 'No se pudo generar el reporte diario consolidado.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let activo = true;
    obtenerReporteDiario(fechaHoy)
      .then((data) => {
        if (activo) {
          setReporte(data);
          setError('');
        }
      })
      .catch((err) => {
        if (activo) {
          setError(err?.message || 'No se pudo generar el reporte diario consolidado.');
        }
      })
      .finally(() => {
        if (activo) {
          setLoading(false);
        }
      });
    return () => {
      activo = false;
    };
  }, [fechaHoy]);

  const handleSubmit = (event) => {
    event.preventDefault();
    cargarReporte(fechaSeleccionada);
  };

  const handleConsultarHoy = () => {
    setFechaSeleccionada(fechaHoy);
    cargarReporte(fechaHoy);
  };

  const handleImprimir = () => {
    window.print();
  };

  const desgloseTrabajadoras = reporte?.desgloseTrabajadoras || [];
  const totalInventario = reporte?.inventarioCierre?.length || 0;

  const inventarioFiltrado = useMemo(
    () => filtrarInventarioCierre(reporte?.inventarioCierre, busquedaInventario, filtroEstado),
    [reporte, busquedaInventario, filtroEstado]
  );

  const totalPages = Math.max(1, Math.ceil(inventarioFiltrado.length / ITEMS_PER_PAGE));
  const safePage = Math.min(currentPage, totalPages);

  const rangoInicio = inventarioFiltrado.length === 0 ? 0 : (safePage - 1) * ITEMS_PER_PAGE + 1;
  const rangoFin = Math.min(safePage * ITEMS_PER_PAGE, inventarioFiltrado.length);

  return (
    <div className="reporte-page">
      <header className="reporte-header">
        <div className="reporte-header-brand">
          <div className="reporte-header-badge">
            <BarChart3 size={24} aria-hidden="true" />
          </div>
          <div>
            <h1 className="reporte-title">Reporte Diario Consolidado</h1>
            <p className="reporte-subtitle">
              Consolidado económico de ventas, recaudación por trabajadora y existencias vigentes al cierre.
            </p>
          </div>
        </div>

        <div className="reporte-header-actions no-print">
          <button
            type="button"
            className="reporte-secondary-btn"
            onClick={handleImprimir}
            disabled={loading || !reporte}
          >
            <Printer size={16} />
            <span>Imprimir reporte</span>
          </button>
        </div>
      </header>

      <section className="reporte-toolbar no-print" aria-label="Filtro por fecha">
        <form className="reporte-date-form" onSubmit={handleSubmit}>
          <label className="reporte-date-label" htmlFor="reporte-fecha-input">
            <Calendar size={16} />
            <span>Fecha calendario:</span>
          </label>
          <input
            id="reporte-fecha-input"
            type="date"
            className="reporte-date-input"
            value={fechaSeleccionada}
            max={fechaHoy}
            onChange={(e) => setFechaSeleccionada(e.target.value)}
            required
          />
          <button
            type="submit"
            className="reporte-primary-btn"
            disabled={loading}
          >
            <RefreshCw size={15} className={loading ? 'spin' : ''} />
            <span>{loading ? 'Consultando...' : 'Consultar'}</span>
          </button>
          <button
            type="button"
            className="reporte-secondary-btn"
            onClick={handleConsultarHoy}
            disabled={loading}
          >
            Hoy
          </button>
        </form>

        {reporte && (
          <div className="reporte-fecha-badge">
            Fecha consultada: <strong>{formatearFechaDisplay(reporte.fechaConsultada)}</strong>
          </div>
        )}
      </section>

      <div className="print-only-meta">
        Fecha consultada: <strong>{formatearFechaDisplay(reporte?.fechaConsultada || fechaSeleccionada)}</strong>
      </div>

      {error && (
        <div className="reporte-error-banner" role="alert">
          <AlertTriangle size={18} />
          <span>{error}</span>
        </div>
      )}

      {loading && !reporte ? (
        <div className="reporte-loading-card" role="status">
          <p>Consolidando ventas e inventario del día...</p>
        </div>
      ) : reporte && (
        <>
          <section className="reporte-kpi-grid" aria-label="Indicadores diarios">
            <article className="kpi-card is-ventas">
              <div className="kpi-icon">
                <Coins size={22} />
              </div>
              <div>
                <span className="kpi-label">Total Vendido (S/)</span>
                <strong className="kpi-value">
                  {formatearMonedaSoles(reporte.totalVendidoSoles)}
                </strong>
              </div>
            </article>

            <article className="kpi-card is-unidades">
              <div className="kpi-icon">
                <PackageCheck size={22} />
              </div>
              <div>
                <span className="kpi-label">Unidades Comercializadas</span>
                <strong className="kpi-value">{reporte.totalUnidadesVendidas} unid.</strong>
              </div>
            </article>

            <article className="kpi-card is-operaciones">
              <div className="kpi-icon">
                <ShoppingBag size={22} />
              </div>
              <div>
                <span className="kpi-label">Total de Ventas</span>
                <strong className="kpi-value">{reporte.cantidadVentas}</strong>
              </div>
            </article>

            <article className="kpi-card is-alertas">
              <div className="kpi-icon">
                <AlertTriangle size={22} />
              </div>
              <div>
                <span className="kpi-label">Alertas de Stock al Cierre</span>
                <strong className="kpi-value">{reporte.totalAlertasStock}</strong>
              </div>
            </article>
          </section>

          <section className="reporte-panel" aria-label="Desglose por trabajadora">
            <div className="reporte-panel-head">
              <h2>
                <Users size={18} /> Desglose de Recaudación por Trabajadora
              </h2>
              <span className="panel-count">{desgloseTrabajadoras.length} responsable(s)</span>
            </div>

            {desgloseTrabajadoras.length === 0 ? (
              <div className="reporte-empty-state" role="status">
                <BarChart3 size={30} className="empty-icon" />
                <p>No se registraron ventas en la fecha seleccionada</p>
              </div>
            ) : (
              <div className="reporte-table-scroll">
                <table className="reporte-table">
                  <thead>
                    <tr>
                      <th>Código</th>
                      <th>Trabajadora Responsable</th>
                      <th className="num-col">Cantidad de Ventas</th>
                      <th className="num-col">Monto Recaudado</th>
                    </tr>
                  </thead>
                  <tbody>
                    {desgloseTrabajadoras.map((item) => (
                      <tr key={item.idUsuario ?? item.codigoUsuario}>
                        <td>
                          <code className="codigo-chip">{item.codigoUsuario}</code>
                        </td>
                        <td className="nombre-cell">{item.nombreCompleto}</td>
                        <td className="num-col">{item.cantidadVentas}</td>
                        <td className="num-col monto-cell">
                          {formatearMonedaSoles(item.montoRecaudadoSoles)}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                  <tfoot>
                    <tr>
                      <td colSpan={2}>Total consolidado del día</td>
                      <td className="num-col">{reporte.cantidadVentas}</td>
                      <td className="num-col monto-cell">
                        {formatearMonedaSoles(reporte.totalVendidoSoles)}
                      </td>
                    </tr>
                  </tfoot>
                </table>
              </div>
            )}
          </section>

          <section className="reporte-panel" aria-label="Existencias al cierre">
            <div className="reporte-panel-head">
              <h2>
                <PackageCheck size={18} /> Existencias de Medicamentos al Cierre ({totalInventario})
              </h2>

              <div className="inventario-controls no-print">
                <div className="search-input-wrap">
                  <Search size={15} />
                  <input
                    type="search"
                    placeholder="Buscar código o medicamento..."
                    value={busquedaInventario}
                    onChange={(e) => {
                      setBusquedaInventario(e.target.value);
                      setCurrentPage(1);
                    }}
                    aria-label="Buscar medicamento en el inventario al cierre"
                  />
                </div>

                <div className="estado-pills" role="group" aria-label="Filtrar por estado de stock">
                  {FILTROS_ESTADO.map((f) => (
                    <button
                      key={f.id}
                      type="button"
                      className={`estado-pill-btn ${filtroEstado === f.id ? 'is-active' : ''}`}
                      onClick={() => {
                        setFiltroEstado(f.id);
                        setCurrentPage(1);
                      }}
                    >
                      {f.label}
                    </button>
                  ))}
                </div>
              </div>
            </div>

            {inventarioFiltrado.length === 0 ? (
              <div className="reporte-empty-state" role="status">
                <p>No hay medicamentos que coincidan con el filtro seleccionado.</p>
              </div>
            ) : (
              <div className="reporte-table-scroll">
                <table className="reporte-table">
                  <thead>
                    <tr>
                      <th>Código</th>
                      <th>Medicamento</th>
                      <th className="num-col">Precio Unitario</th>
                      <th className="num-col">Stock Actual</th>
                      <th className="num-col">Stock Mínimo</th>
                      <th>Estado</th>
                    </tr>
                  </thead>
                  <tbody>
                    {inventarioFiltrado.map((med, idx) => {
                      const inCurrentPage =
                        idx >= (safePage - 1) * ITEMS_PER_PAGE &&
                        idx < safePage * ITEMS_PER_PAGE;
                      return (
                        <tr
                          key={med.idProducto ?? med.codigo}
                          className={inCurrentPage ? '' : 'is-print-only-row'}
                        >
                          <td>
                            <code className="codigo-chip">{med.codigo}</code>
                          </td>
                          <td>
                            <div className="med-titulo">{med.nombre}</div>
                            <div className="med-sub">{med.presentacion}</div>
                          </td>
                          <td className="num-col">{formatearMonedaSoles(med.precioUnitario)}</td>
                          <td className="num-col">
                            <strong>{med.stockActual} unid.</strong>
                          </td>
                          <td className="num-col">{med.stockMinimo} unid.</td>
                          <td>
                            <span className={`estado-badge ${obtenerClaseEstadoStock(med.estado)}`}>
                              {med.estado}
                            </span>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            )}

            {inventarioFiltrado.length > 0 && (
              <div className="reporte-pagination-footer no-print">
                <span className="reporte-pagination-summary">
                  Mostrando {rangoInicio}–{rangoFin} de {inventarioFiltrado.length} medicamentos
                </span>
                <div className="reporte-pagination-controls" aria-label="Paginación de existencias">
                  <button
                    type="button"
                    className="reporte-page-btn"
                    disabled={safePage <= 1}
                    onClick={() => setCurrentPage((p) => Math.max(1, p - 1))}
                  >
                    Anterior
                  </button>
                  {Array.from({ length: totalPages }, (_, idx) => idx + 1).map((pageNum) => (
                    <button
                      key={pageNum}
                      type="button"
                      className={`reporte-page-btn reporte-page-num ${
                        pageNum === safePage ? 'is-current' : ''
                      }`}
                      onClick={() => setCurrentPage(pageNum)}
                      aria-current={pageNum === safePage ? 'page' : undefined}
                    >
                      {pageNum}
                    </button>
                  ))}
                  <button
                    type="button"
                    className="reporte-page-btn"
                    disabled={safePage >= totalPages}
                    onClick={() => setCurrentPage((p) => Math.min(totalPages, p + 1))}
                  >
                    Siguiente
                  </button>
                </div>
              </div>
            )}
          </section>
        </>
      )}
    </div>
  );
}
