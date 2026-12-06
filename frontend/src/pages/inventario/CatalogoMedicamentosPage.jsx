import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertCircle,
  Ban,
  CheckCircle2,
  ClipboardList,
  Edit3,
  FileText,
  Layers,
  Pill,
  Power,
  RefreshCw,
  Search,
  X,
} from 'lucide-react';
import {
  activarMedicamento,
  actualizarMedicamento,
  desactivarMedicamento,
  listarMedicamentos,
} from '../../api/medicamentosApi';
import {
  construirPayloadMedicamento,
  filtrarMedicamentos,
  INITIAL_MEDICAMENTO_FORM,
  mapearMedicamentoAFormulario,
  validarMedicamentoForm,
} from './medicamentoFormUtils';
import './CatalogoMedicamentosPage.css';

const ITEMS_POR_PAGINA = 10;

export default function CatalogoMedicamentosPage() {
  const [medicamentos, setMedicamentos] = useState([]);
  const [loadingList, setLoadingList] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(INITIAL_MEDICAMENTO_FORM);
  const [fieldErrors, setFieldErrors] = useState({});
  const [feedback, setFeedback] = useState(null);
  const [searchTerm, setSearchTerm] = useState('');
  const [soloActivos, setSoloActivos] = useState(false);
  const [paginaActual, setPaginaActual] = useState(1);
  const [confirmDesactivarMed, setConfirmDesactivarMed] = useState(null);
  const [desactivando, setDesactivando] = useState(false);
  const [editingWasInactive, setEditingWasInactive] = useState(false);
  const [reactivarAlGuardar, setReactivarAlGuardar] = useState(true);
  const [activandoId, setActivandoId] = useState(null);

  const cargarCatalogo = useCallback(async () => {
    setLoadingList(true);
    try {
      const data = await listarMedicamentos(soloActivos ? true : undefined);
      setMedicamentos(data);
      setPaginaActual(1);
    } catch (error) {
      setFeedback({ type: 'error', text: error.message });
    } finally {
      setLoadingList(false);
    }
  }, [soloActivos]);

  useEffect(() => {
    let active = true;
    listarMedicamentos(soloActivos ? true : undefined)
      .then((data) => {
        if (active) setMedicamentos(data);
      })
      .catch((error) => {
        if (active) setFeedback({ type: 'error', text: error.message });
      })
      .finally(() => {
        if (active) setLoadingList(false);
      });
    return () => {
      active = false;
    };
  }, [soloActivos]);

  const filtrados = useMemo(
    () => filtrarMedicamentos(medicamentos, searchTerm),
    [medicamentos, searchTerm]
  );

  const totalRegistros = filtrados.length;
  const totalPaginas = Math.max(1, Math.ceil(totalRegistros / ITEMS_POR_PAGINA));
  const paginaSegura = Math.min(paginaActual, totalPaginas);
  const inicioIndice = (paginaSegura - 1) * ITEMS_POR_PAGINA;
  const medicamentosPaginados = filtrados.slice(inicioIndice, inicioIndice + ITEMS_POR_PAGINA);
  const inicioMostrado = totalRegistros === 0 ? 0 : inicioIndice + 1;
  const finMostrado = Math.min(inicioIndice + ITEMS_POR_PAGINA, totalRegistros);
  const paginas = Array.from({ length: totalPaginas }, (_, idx) => idx + 1);

  const handleChange = (event) => {
    const { name, value, type, checked } = event.target;
    setForm((prev) => ({
      ...prev,
      [name]: type === 'checkbox' ? checked : value,
    }));
    setFieldErrors((prev) => ({ ...prev, [name]: undefined }));
  };

  const resetForm = () => {
    setEditingId(null);
    setEditingWasInactive(false);
    setReactivarAlGuardar(true);
    setForm(INITIAL_MEDICAMENTO_FORM);
    setFieldErrors({});
  };

  const handleEdit = (med) => {
    setEditingId(med.idProducto);
    setEditingWasInactive(!med.activo);
    setReactivarAlGuardar(true);
    setForm(mapearMedicamentoAFormulario(med));
    setFieldErrors({});
    setFeedback(null);
  };

  const handleActivar = async (med) => {
    if (activandoId !== null) return;
    setActivandoId(med.idProducto);
    setFeedback(null);
    try {
      const actualizado = await activarMedicamento(med.idProducto);
      setMedicamentos((prev) =>
        prev.map((item) => (item.idProducto === actualizado.idProducto ? actualizado : item))
      );
      setFeedback({
        type: 'success',
        text: `El medicamento "${actualizado.nombreComercial}" fue reactivado correctamente.`,
      });
    } catch (error) {
      setFeedback({ type: 'error', text: error.message });
    } finally {
      setActivandoId(null);
    }
  };

  const confirmarDesactivacion = async () => {
    if (!confirmDesactivarMed || desactivando) return;
    const med = confirmDesactivarMed;
    setDesactivando(true);
    setFeedback(null);
    try {
      const actualizado = await desactivarMedicamento(med.idProducto);
      setMedicamentos((prev) =>
        prev.map((item) => (item.idProducto === actualizado.idProducto ? actualizado : item))
      );
      setConfirmDesactivarMed(null);
      setFeedback({
        type: 'success',
        text: `El medicamento "${actualizado.nombreComercial}" fue desactivado correctamente.`,
      });
    } catch (error) {
      setConfirmDesactivarMed(null);
      setFeedback({ type: 'error', text: error.message });
    } finally {
      setDesactivando(false);
    }
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (editingId === null) return;
    setFeedback(null);

    const errors = validarMedicamentoForm(form, true);
    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      return;
    }

    setSubmitting(true);
    try {
      const payload = construirPayloadMedicamento(form, { includeCodigo: false });
      let actualizado = await actualizarMedicamento(editingId, payload);
      if (editingWasInactive && reactivarAlGuardar) {
        actualizado = await activarMedicamento(editingId);
      }
      setMedicamentos((prev) =>
        prev.map((item) => (item.idProducto === actualizado.idProducto ? actualizado : item))
      );
      setFeedback({
        type: 'success',
        text:
          editingWasInactive && reactivarAlGuardar
            ? `Medicamento "${actualizado.nombreComercial}" actualizado y reactivado correctamente.`
            : `Medicamento "${actualizado.nombreComercial}" actualizado correctamente.`,
      });
      resetForm();
    } catch (error) {
      setFieldErrors(error.fieldErrors || {});
      setFeedback({ type: 'error', text: error.message });
    } finally {
      setSubmitting(false);
    }
  };

  const totalActivos = medicamentos.filter((m) => m.activo).length;

  return (
    <div className="catalogo-shell">
      <header className="catalogo-header">
        <div className="brand-block">
          <div className="brand-badge" aria-hidden="true">
            <Pill size={24} strokeWidth={2} />
          </div>
          <div className="brand-copy">
            <span className="brand-eyebrow">Botica Biofarma</span>
            <h1>Catálogo de Medicamentos</h1>
          </div>
        </div>
        <div className="header-stats">
          <div className="stat-chip">
            <div className="stat-chip-icon" aria-hidden="true">
              <ClipboardList size={20} strokeWidth={2} />
            </div>
            <div className="stat-chip-meta">
              <span>Total registrados</span>
              <strong>{medicamentos.length}</strong>
            </div>
          </div>
          <div className="stat-chip stat-chip--active">
            <div className="stat-chip-icon" aria-hidden="true">
              <Layers size={20} strokeWidth={2} />
            </div>
            <div className="stat-chip-meta">
              <span>Activos</span>
              <strong>{totalActivos}</strong>
            </div>
          </div>
        </div>
      </header>

      {feedback && (
        <div className={`alert-banner alert-banner--${feedback.type}`} role="alert">
          {feedback.type === 'success' ? <CheckCircle2 size={18} /> : <AlertCircle size={18} />}
          <span>{feedback.text}</span>
        </div>
      )}

      <div className={`catalogo-grid${editingId !== null ? '' : ' catalogo-grid--solo-tabla'}`}>
        {editingId !== null && (
          <section className="panel-card">
            <div className="panel-header">
              <Edit3 size={20} />
              <h2>Editar Medicamento</h2>
            </div>

            <form onSubmit={handleSubmit} noValidate className="catalogo-form">
              <div className="form-group">
                <label htmlFor="codigoProducto">Código único *</label>
                <input
                  id="codigoProducto"
                  name="codigoProducto"
                  value={form.codigoProducto}
                  onChange={handleChange}
                  disabled
                  placeholder="Ej. MED-001"
                />
                {fieldErrors.codigoProducto && (
                  <span className="field-error">{fieldErrors.codigoProducto}</span>
                )}
              </div>

              <div className="form-group">
                <label htmlFor="nombreComercial">Nombre comercial *</label>
                <input
                  id="nombreComercial"
                  name="nombreComercial"
                  value={form.nombreComercial}
                  onChange={handleChange}
                  placeholder="Ej. Paracetamol 500mg"
                />
                {fieldErrors.nombreComercial && (
                  <span className="field-error">{fieldErrors.nombreComercial}</span>
                )}
              </div>

              <div className="form-group">
                <label htmlFor="principioActivo">Principio activo / genérico *</label>
                <input
                  id="principioActivo"
                  name="principioActivo"
                  value={form.principioActivo}
                  onChange={handleChange}
                  placeholder="Ej. Paracetamol"
                />
                {fieldErrors.principioActivo && (
                  <span className="field-error">{fieldErrors.principioActivo}</span>
                )}
              </div>

              <div className="form-row">
                <div className="form-group">
                  <label htmlFor="presentacion">Presentación *</label>
                  <input
                    id="presentacion"
                    name="presentacion"
                    value={form.presentacion}
                    onChange={handleChange}
                    placeholder="Ej. Caja x 100 tab."
                  />
                  {fieldErrors.presentacion && (
                    <span className="field-error">{fieldErrors.presentacion}</span>
                  )}
                </div>

                <div className="form-group">
                  <label htmlFor="laboratorio">Laboratorio</label>
                  <input
                    id="laboratorio"
                    name="laboratorio"
                    value={form.laboratorio}
                    onChange={handleChange}
                    placeholder="Ej. Genfar"
                  />
                  {fieldErrors.laboratorio && (
                    <span className="field-error">{fieldErrors.laboratorio}</span>
                  )}
                </div>
              </div>

              <div className="form-row">
                <div className="form-group">
                  <label htmlFor="precioVenta">Precio unitario (S/) *</label>
                  <input
                    id="precioVenta"
                    name="precioVenta"
                    type="number"
                    step="0.01"
                    min="0.01"
                    value={form.precioVenta}
                    onChange={handleChange}
                    placeholder="0.00"
                  />
                  {fieldErrors.precioVenta && (
                    <span className="field-error">{fieldErrors.precioVenta}</span>
                  )}
                </div>

                <div className="form-group">
                  <label htmlFor="stockMinimo">Stock mínimo *</label>
                  <input
                    id="stockMinimo"
                    name="stockMinimo"
                    type="number"
                    min="0"
                    step="1"
                    value={form.stockMinimo}
                    onChange={handleChange}
                  />
                  {fieldErrors.stockMinimo && (
                    <span className="field-error">{fieldErrors.stockMinimo}</span>
                  )}
                </div>
              </div>

              <label className="checkbox-row" htmlFor="requiereReceta">
                <input
                  id="requiereReceta"
                  name="requiereReceta"
                  type="checkbox"
                  checked={form.requiereReceta}
                  onChange={handleChange}
                />
                <span>Requiere receta médica retenida</span>
              </label>

              {editingWasInactive && (
                <label className="checkbox-row" htmlFor="reactivarAlGuardar">
                  <input
                    id="reactivarAlGuardar"
                    name="reactivarAlGuardar"
                    type="checkbox"
                    checked={reactivarAlGuardar}
                    onChange={(e) => setReactivarAlGuardar(e.target.checked)}
                  />
                  <span>Reactivar medicamento (cambiar estado a Activo al guardar)</span>
                </label>
              )}

              <div className="form-actions">
                <button type="submit" className="btn-primary" disabled={submitting}>
                  {submitting ? 'Guardando...' : 'Actualizar Medicamento'}
                </button>
                <button type="button" className="btn-secondary" onClick={resetForm}>
                  Cancelar
                </button>
              </div>
            </form>
          </section>
        )}

        <section className="panel-card">
          <div className="list-toolbar">
            <div className="search-box">
              <Search size={16} />
              <input
                type="text"
                value={searchTerm}
                onChange={(e) => {
                  setSearchTerm(e.target.value);
                  setPaginaActual(1);
                }}
                placeholder="Buscar por código, nombre o principio activo..."
              />
            </div>

            <label className="filter-toggle">
              <input
                type="checkbox"
                checked={soloActivos}
                onChange={(e) => {
                  setSoloActivos(e.target.checked);
                  setPaginaActual(1);
                }}
              />
              <span>Solo activos</span>
            </label>

            <button
              type="button"
              className="btn-refresh"
              onClick={cargarCatalogo}
              title="Actualizar lista"
            >
              <RefreshCw size={15} aria-hidden="true" />
              <span>Actualizar</span>
            </button>
          </div>

          {loadingList ? (
            <p className="empty-state">Cargando catálogo de medicamentos...</p>
          ) : filtrados.length === 0 ? (
            <p className="empty-state">No hay medicamentos que coincidan con la búsqueda.</p>
          ) : (
            <div className="table-scroll">
              <table className="catalogo-table">
                <thead>
                  <tr>
                    <th>Código</th>
                    <th>Medicamento</th>
                    <th>Presentación</th>
                    <th>Precio (S/)</th>
                    <th>Stock Mín.</th>
                    <th>Estado</th>
                    <th>Acciones</th>
                  </tr>
                </thead>
                <tbody>
                  {medicamentosPaginados.map((med) => (
                    <tr key={med.idProducto} className={!med.activo ? 'row-inactive' : ''}>
                      <td>
                        <code className="cat-code">{med.codigoProducto}</code>
                      </td>
                      <td>
                        <div className="med-main-row">
                          <div className="med-main-copy">
                            <strong>{med.nombreComercial}</strong>
                            <div className="subtext">
                              {med.principioActivo}
                              {med.laboratorio ? ` · ${med.laboratorio}` : ''}
                            </div>
                          </div>
                          {med.requiereReceta && (
                            <span className="badge badge--warn">
                              <FileText size={12} aria-hidden="true" /> Receta retenida
                            </span>
                          )}
                        </div>
                      </td>
                      <td>{med.presentacion}</td>
                      <td className="cat-price">S/ {Number(med.precioVenta).toFixed(2)}</td>
                      <td className="cat-min">{med.stockMinimo}</td>
                      <td>
                        <span className={`badge ${med.activo ? 'badge--ok' : 'badge--off'}`}>
                          {med.activo && <CheckCircle2 size={12} aria-hidden="true" />}
                          {med.activo ? 'Activo' : 'Inactivo'}
                        </span>
                      </td>
                      <td>
                        <div className="row-actions">
                          <button
                            type="button"
                            className="btn-action"
                            onClick={() => handleEdit(med)}
                            title="Editar medicamento"
                          >
                            <Edit3 size={15} />
                          </button>
                          {med.activo ? (
                            <button
                              type="button"
                              className="btn-action btn-action--danger"
                              onClick={() => setConfirmDesactivarMed(med)}
                              title="Desactivar medicamento"
                            >
                              <Ban size={15} />
                            </button>
                          ) : (
                            <button
                              type="button"
                              className="btn-action btn-action--success"
                              onClick={() => handleActivar(med)}
                              disabled={activandoId === med.idProducto}
                              title="Activar medicamento"
                            >
                              <Power size={15} />
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}

          {!loadingList && (
            <div className="catalogo-pagination" role="navigation" aria-label="Paginación del catálogo">
              <span className="catalogo-pagination-info">
                {totalRegistros > 0
                  ? `Mostrando ${inicioMostrado}–${finMostrado} de ${totalRegistros} medicamentos`
                  : 'Mostrando 0 de 0 medicamentos'}
              </span>

              <div className="catalogo-pagination-controls">
                <button
                  type="button"
                  className="catalogo-page-btn"
                  onClick={() => setPaginaActual(Math.max(1, paginaSegura - 1))}
                  disabled={paginaSegura === 1}
                >
                  Anterior
                </button>

                {paginas.map((num) => (
                  <button
                    key={num}
                    type="button"
                    className={`catalogo-page-btn is-number${num === paginaSegura ? ' is-active' : ''}`}
                    onClick={() => setPaginaActual(num)}
                    aria-current={num === paginaSegura ? 'page' : undefined}
                  >
                    {num}
                  </button>
                ))}

                <button
                  type="button"
                  className="catalogo-page-btn"
                  onClick={() => setPaginaActual(Math.min(totalPaginas, paginaSegura + 1))}
                  disabled={paginaSegura === totalPaginas}
                >
                  Siguiente
                </button>
              </div>
            </div>
          )}
        </section>
      </div>

      {confirmDesactivarMed && (
        <div
          className="catalogo-modal-backdrop"
          role="presentation"
          onClick={() => !desactivando && setConfirmDesactivarMed(null)}
        >
          <div
            className="catalogo-modal-card"
            role="dialog"
            aria-modal="true"
            aria-labelledby="modal-desactivar-med-title"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="catalogo-modal-header">
              <div>
                <h3 id="modal-desactivar-med-title">Confirmar desactivación</h3>
                <p>
                  Código: <code>{confirmDesactivarMed.codigoProducto}</code>
                </p>
              </div>
              <button
                type="button"
                className="catalogo-modal-close"
                onClick={() => !desactivando && setConfirmDesactivarMed(null)}
                disabled={desactivando}
                aria-label="Cerrar confirmación"
              >
                <X size={18} />
              </button>
            </div>

            <p className="catalogo-confirm-copy">
              ¿Desea desactivar el medicamento{' '}
              <strong>{confirmDesactivarMed.nombreComercial}</strong>? Dejará de mostrarse para
              nuevas ventas e ingresos, manteniendo su historial registrado.
            </p>

            <div className="catalogo-modal-actions">
              <button
                type="button"
                className="btn-secondary"
                onClick={() => setConfirmDesactivarMed(null)}
                disabled={desactivando}
              >
                Cancelar
              </button>
              <button
                type="button"
                className="btn-danger"
                onClick={confirmarDesactivacion}
                disabled={desactivando}
              >
                <Ban size={16} aria-hidden="true" />
                {desactivando ? 'Desactivando...' : 'Sí, desactivar'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
