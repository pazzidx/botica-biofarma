import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  AlertTriangle,
  Bell,
  CalendarClock,
  CheckCircle2,
  PackageMinus,
  Plus,
  RefreshCw,
  ShieldAlert,
} from 'lucide-react';
import { obtenerAlertasInventario } from '../../api/inventarioApi';
import './AlertasInventarioPage.css';

const FILTROS = [
  { id: 'TODAS', label: 'Todas las alertas' },
  { id: 'STOCK', label: 'Stock mínimo' },
  { id: 'VENCIMIENTO', label: 'Vencimientos' },
  { id: 'VENCIDO', label: 'Vencidos' },
  { id: 'PROXIMO_7_DIAS', label: '<= 7 días' },
  { id: 'PROXIMO_15_DIAS', label: '<= 15 días' },
  { id: 'PROXIMO_30_DIAS', label: '<= 30 días' },
];

const BADGE_POR_NIVEL = {
  VENCIDO: { clase: 'nivel-vencido', texto: 'Vencido' },
  PROXIMO_7_DIAS: { clase: 'nivel-7', texto: 'Crítico (<= 7 días)' },
  PROXIMO_15_DIAS: { clase: 'nivel-15', texto: 'Próximo (<= 15 días)' },
  PROXIMO_30_DIAS: { clase: 'nivel-30', texto: 'Preventivo (<= 30 días)' },
};

function formatearFecha(fechaIso) {
  if (!fechaIso) {
    return '—';
  }
  const [anio, mes, dia] = fechaIso.split('-');
  if (!anio || !mes || !dia) {
    return fechaIso;
  }
  return `${dia}/${mes}/${anio}`;
}

export default function AlertasInventarioPage() {
  const [reporte, setReporte] = useState(null);
  const [filtro, setFiltro] = useState('TODAS');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const cargarAlertas = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await obtenerAlertasInventario();
      setReporte(data);
    } catch (err) {
      setError(err?.message || 'No se pudieron cargar las alertas preventivas de inventario.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let activo = true;
    obtenerAlertasInventario()
      .then((data) => {
        if (activo) {
          setReporte(data);
          setError('');
        }
      })
      .catch((err) => {
        if (activo) {
          setError(err?.message || 'No se pudieron cargar las alertas preventivas de inventario.');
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
  }, []);

  const alertasStock = reporte?.alertasStockMinimo || [];
  const alertasVencimiento = reporte?.alertasVencimiento || [];

  const mostrarStock = filtro === 'TODAS' || filtro === 'STOCK';
  const vencimientosFiltrados = alertasVencimiento.filter((item) => {
    if (filtro === 'TODAS' || filtro === 'VENCIMIENTO') {
      return true;
    }
    if (filtro === 'STOCK') {
      return false;
    }
    return item.nivelAlerta === filtro;
  });

  const hayResultadosVisibles =
    (mostrarStock && alertasStock.length > 0) || vencimientosFiltrados.length > 0;

  return (
    <div className="alertas-page">
      <header className="alertas-header">
        <div className="alertas-brand">
          <div className="alertas-brand-badge" aria-hidden="true">
            <Bell size={24} strokeWidth={2} />
          </div>
          <div className="alertas-brand-copy">
            <span className="alertas-eyebrow">Épica 02 · HU-07</span>
            <h1 className="alertas-title">Alertas Preventivas de Inventario</h1>
            <p className="alertas-subtitle">
              Monitoreo de medicamentos en stock mínimo y lotes vencidos o próximos a vencer (30, 15 y 7 días).
            </p>
          </div>
        </div>

        <div className="alertas-header-actions">
          <Link to="/ingresos" className="alertas-secondary-link">
            <Plus size={16} strokeWidth={2.2} aria-hidden="true" />
            <span>Registrar ingreso</span>
          </Link>
          <button
            type="button"
            className="alertas-refresh-btn"
            onClick={cargarAlertas}
            disabled={loading}
          >
            <RefreshCw size={16} className={loading ? 'spin' : ''} />
            <span>{loading ? 'Actualizando...' : 'Actualizar'}</span>
          </button>
        </div>
      </header>

      {error && (
        <div className="alertas-error-banner" role="alert">
          <AlertTriangle size={18} />
          <span>{error}</span>
        </div>
      )}

      {reporte && (
        <section className="alertas-summary-grid" aria-label="Resumen de alertas">
          <article className="summary-card is-stock">
            <div className="summary-icon">
              <PackageMinus size={20} />
            </div>
            <div>
              <span className="summary-label">Stock mínimo</span>
              <strong className="summary-value">{reporte.totalStockMinimo}</strong>
            </div>
          </article>

          <article className="summary-card is-vencido">
            <div className="summary-icon">
              <ShieldAlert size={20} />
            </div>
            <div>
              <span className="summary-label">Lotes vencidos</span>
              <strong className="summary-value">{reporte.totalLotesVencidos}</strong>
            </div>
          </article>

          <article className="summary-card is-7dias">
            <div className="summary-icon">
              <CalendarClock size={20} />
            </div>
            <div>
              <span className="summary-label">Vencen &lt;= 7 días</span>
              <strong className="summary-value">{reporte.totalPorVencer7Dias}</strong>
            </div>
          </article>

          <article className="summary-card is-15dias">
            <div className="summary-icon">
              <CalendarClock size={20} />
            </div>
            <div>
              <span className="summary-label">Vencen &lt;= 15 días</span>
              <strong className="summary-value">{reporte.totalPorVencer15Dias}</strong>
            </div>
          </article>

          <article className="summary-card is-30dias">
            <div className="summary-icon">
              <CalendarClock size={20} />
            </div>
            <div>
              <span className="summary-label">Vencen &lt;= 30 días</span>
              <strong className="summary-value">{reporte.totalPorVencer30Dias}</strong>
            </div>
          </article>
        </section>
      )}

      <nav className="alertas-filtros" aria-label="Filtrar alertas">
        {FILTROS.map((f) => (
          <button
            key={f.id}
            type="button"
            className={`filtro-pill ${filtro === f.id ? 'is-active' : ''}`}
            onClick={() => setFiltro(f.id)}
          >
            {f.label}
          </button>
        ))}
      </nav>

      {loading && !reporte ? (
        <div className="alertas-empty-card" role="status">
          <p>Evaluando existencias mínimas y fechas de vencimiento...</p>
        </div>
      ) : !hayResultadosVisibles ? (
        <div className="alertas-empty-card is-clean" role="status">
          <CheckCircle2 size={34} className="empty-ok-icon" />
          <h2>Sin alertas activas en esta vista</h2>
          <p>
            No hay medicamentos o lotes que cumplan con los criterios de alerta seleccionados.
          </p>
        </div>
      ) : (
        <div className="alertas-sections">
          {mostrarStock && alertasStock.length > 0 && (
            <section className="alerta-panel">
              <div className="alerta-panel-head">
                <h2>
                  <PackageMinus size={18} strokeWidth={2} /> Alertas de Reposición por Stock Mínimo ({alertasStock.length})
                </h2>
              </div>
              <div className="alerta-table-scroll">
                <table className="alerta-table">
                  <thead>
                    <tr>
                      <th>Código</th>
                      <th>Medicamento</th>
                      <th>Stock Actual</th>
                      <th>Stock Mínimo</th>
                      <th>Prioridad</th>
                      <th>Motivo</th>
                    </tr>
                  </thead>
                  <tbody>
                    {alertasStock.map((item) => (
                      <tr key={item.idProducto}>
                        <td>
                          <code className="codigo-chip">{item.codigoProducto}</code>
                        </td>
                        <td>
                          <div className="med-titulo">{item.nombreComercial}</div>
                          <div className="med-sub">{item.presentacion}</div>
                        </td>
                        <td className="num-cell">
                          <strong>{item.stockActual} unid.</strong>
                        </td>
                        <td className="num-cell">{item.stockMinimo} unid.</td>
                        <td>
                          <span
                            className={`nivel-pill ${
                              item.agotado ? 'nivel-vencido' : 'nivel-15'
                            }`}
                          >
                            <AlertTriangle size={13} aria-hidden="true" />
                            <span>{item.agotado ? 'Agotado' : 'Stock bajo'}</span>
                          </span>
                        </td>
                        <td className="motivo-cell">{item.motivo}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </section>
          )}

          {vencimientosFiltrados.length > 0 && (
            <section className="alerta-panel">
              <div className="alerta-panel-head">
                <h2>
                  <CalendarClock size={18} strokeWidth={2} /> Alertas de Vencimiento de Lotes ({vencimientosFiltrados.length})
                </h2>
              </div>
              <div className="alerta-table-scroll">
                <table className="alerta-table">
                  <thead>
                    <tr>
                      <th>Lote</th>
                      <th>Medicamento</th>
                      <th>Vencimiento</th>
                      <th>Cantidad</th>
                      <th>Estado</th>
                      <th>Motivo</th>
                    </tr>
                  </thead>
                  <tbody>
                    {vencimientosFiltrados.map((item) => {
                      const badge = BADGE_POR_NIVEL[item.nivelAlerta] || {
                        clase: 'nivel-30',
                        texto: item.etiquetaNivel,
                      };
                      return (
                        <tr key={item.idLote}>
                          <td>
                            <code className="codigo-chip">{item.numeroLote}</code>
                          </td>
                          <td>
                            <div className="med-titulo">{item.nombreComercial}</div>
                            <div className="med-sub">
                              {item.codigoProducto} · {item.presentacion}
                            </div>
                          </td>
                          <td className="fecha-cell">{formatearFecha(item.fechaVencimiento)}</td>
                          <td className="num-cell">
                            <strong>{item.cantidadActual} unid.</strong>
                          </td>
                          <td>
                            <span className={`nivel-pill ${badge.clase}`}>
                              <CalendarClock size={13} aria-hidden="true" />
                              <span>{badge.texto}</span>
                            </span>
                          </td>
                          <td className="motivo-cell">{item.motivo}</td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            </section>
          )}
        </div>
      )}
    </div>
  );
}
