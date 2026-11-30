import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  AlertCircle,
  CheckCircle2,
  PackagePlus,
  RefreshCw,
  Truck,
} from 'lucide-react';
import {
  listarIngresos,
  listarMedicamentosActivos,
  registrarIngreso,
} from '../../api/inventarioApi';
import { registrarMedicamento } from '../../api/medicamentosApi';
import {
  construirPayloadMedicamento,
  INITIAL_MEDICAMENTO_FORM,
  validarMedicamentoForm,
} from './medicamentoFormUtils';
import './IngresosMercaderiaPage.css';

const INITIAL_FORM = {
  idProducto: '',
  numeroLote: '',
  cantidadBuenEstado: '',
  fechaVencimiento: '',
  cantidadFaltante: '',
  observacionFaltantes: '',
};

function fechaHoyISO() {
  const hoy = new Date();
  const offset = hoy.getTimezoneOffset();
  return new Date(hoy.getTime() - offset * 60000).toISOString().slice(0, 10);
}

function validarFormulario(form, { requerirProducto = true } = {}) {
  const errors = {};

  if (requerirProducto && !form.idProducto) {
    errors.idProducto = 'Seleccione un medicamento activo.';
  }

  const numeroLote = form.numeroLote.trim();
  if (!numeroLote) {
    errors.numeroLote = 'El número de lote es obligatorio.';
  } else if (numeroLote.length > 50) {
    errors.numeroLote = 'Máximo 50 caracteres.';
  }

  const cantidad = Number(form.cantidadBuenEstado);
  if (form.cantidadBuenEstado === '' || !Number.isInteger(cantidad) || cantidad <= 0) {
    errors.cantidadBuenEstado = 'Ingrese una cantidad entera mayor a 0.';
  }

  if (!form.fechaVencimiento) {
    errors.fechaVencimiento = 'La fecha de vencimiento es obligatoria.';
  } else if (form.fechaVencimiento <= fechaHoyISO()) {
    errors.fechaVencimiento = 'Debe ser posterior a la fecha actual.';
  }

  if (form.cantidadFaltante !== '') {
    const faltante = Number(form.cantidadFaltante);
    if (!Number.isInteger(faltante) || faltante < 0) {
      errors.cantidadFaltante = 'Ingrese un entero mayor o igual a 0.';
    }
  }

  if (form.observacionFaltantes.trim().length > 255) {
    errors.observacionFaltantes = 'Máximo 255 caracteres.';
  }

  return errors;
}

function formatearFecha(valor) {
  if (!valor) return '—';
  const [anio, mes, dia] = String(valor).split('-');
  if (!anio || !mes || !dia) return valor;
  return `${dia}/${mes}/${anio}`;
}

function formatearFechaHora(valor) {
  if (!valor) return '—';
  const fecha = new Date(valor);
  if (Number.isNaN(fecha.getTime())) return valor;
  return fecha.toLocaleString('es-PE', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export default function IngresosMercaderiaPage() {
  const [medicamentos, setMedicamentos] = useState([]);
  const [ingresos, setIngresos] = useState([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [form, setForm] = useState(INITIAL_FORM);
  const [fieldErrors, setFieldErrors] = useState({});
  const [feedback, setFeedback] = useState(null);

  const [campoSugerencia, setCampoSugerencia] = useState(null);
  const sugRef = useRef(null);

  const [nuevoMedForm, setNuevoMedForm] = useState(INITIAL_MEDICAMENTO_FORM);
  const [nuevoMedErrors, setNuevoMedErrors] = useState({});

  useEffect(() => {
    const handleOutsideClick = (event) => {
      if (sugRef.current && !sugRef.current.contains(event.target)) {
        setCampoSugerencia(null);
      }
    };
    document.addEventListener('mousedown', handleOutsideClick);
    return () => document.removeEventListener('mousedown', handleOutsideClick);
  }, []);

  const cargarHistorial = useCallback(async () => {
    setLoading(true);
    try {
      const data = await listarIngresos();
      setIngresos(data);
    } catch (error) {
      setFeedback({ type: 'error', text: error.message });
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let active = true;
    Promise.all([listarMedicamentosActivos(), listarIngresos()])
      .then(([catalogo, historial]) => {
        if (!active) return;
        setMedicamentos(catalogo);
        setIngresos(historial);
      })
      .catch((error) => {
        if (active) setFeedback({ type: 'error', text: error.message });
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const totalUnidades = useMemo(
    () => ingresos.reduce((acumulado, ingreso) => acumulado + (ingreso.cantidadIngresada || 0), 0),
    [ingresos]
  );

  const sugerenciasMed = useMemo(() => {
    if (!campoSugerencia || form.idProducto) return [];
    const valor = (
      campoSugerencia === 'codigoProducto'
        ? nuevoMedForm.codigoProducto
        : nuevoMedForm.nombreComercial
    )
      .trim()
      .toLowerCase();
    if (!valor) return medicamentos;
    return medicamentos.filter((med) =>
      [med.codigoProducto, med.nombreComercial, med.principioActivo]
        .filter(Boolean)
        .some((campo) => campo.toLowerCase().includes(valor))
    );
  }, [campoSugerencia, form.idProducto, medicamentos, nuevoMedForm.codigoProducto, nuevoMedForm.nombreComercial]);

  const registrandoNuevoMed = !form.idProducto;

  const medAForm = (med) => ({
    codigoProducto: med.codigoProducto || '',
    nombreComercial: med.nombreComercial || '',
    principioActivo: med.principioActivo || '',
    presentacion: med.presentacion || '',
    laboratorio: med.laboratorio || '',
    precioVenta: med.precioVenta != null ? String(med.precioVenta) : '',
    stockMinimo: med.stockMinimo != null ? String(med.stockMinimo) : '5',
    requiereReceta: Boolean(med.requiereReceta),
  });

  const seleccionarMedicamento = (med) => {
    setForm((prev) => ({ ...prev, idProducto: String(med.idProducto) }));
    setNuevoMedForm(medAForm(med));
    setNuevoMedErrors({});
    setFieldErrors((prev) => ({ ...prev, idProducto: undefined }));
    setCampoSugerencia(null);
  };

  const limpiarMedicamento = () => {
    setForm((prev) => ({ ...prev, idProducto: '' }));
    setNuevoMedForm(INITIAL_MEDICAMENTO_FORM);
    setNuevoMedErrors({});
    setFieldErrors((prev) => ({ ...prev, idProducto: undefined }));
    setCampoSugerencia(null);
  };

  const handleNuevoMedChange = (event) => {
    if (form.idProducto) return;
    const { name, value, type, checked } = event.target;
    setNuevoMedForm((prev) => ({
      ...prev,
      [name]: type === 'checkbox' ? checked : value,
    }));
    setNuevoMedErrors((prev) => ({ ...prev, [name]: undefined }));
    if (name === 'codigoProducto' || name === 'nombreComercial') {
      setCampoSugerencia(name);
    }
  };

  const handleChange = (event) => {
    const { name, value } = event.target;
    setForm((prev) => ({ ...prev, [name]: value }));
    setFieldErrors((prev) => ({ ...prev, [name]: undefined }));
  };

  const resetForm = () => {
    setForm(INITIAL_FORM);
    setCampoSugerencia(null);
    setFieldErrors({});
    setNuevoMedForm(INITIAL_MEDICAMENTO_FORM);
    setNuevoMedErrors({});
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setFeedback(null);

    const errorsIngreso = validarFormulario(form, {
      requerirProducto: !registrandoNuevoMed,
    });
    const errorsNuevoMed = registrandoNuevoMed
      ? validarMedicamentoForm(nuevoMedForm, false)
      : {};

    if (Object.keys(errorsIngreso).length > 0 || Object.keys(errorsNuevoMed).length > 0) {
      setFieldErrors(errorsIngreso);
      setNuevoMedErrors(errorsNuevoMed);
      return;
    }

    setSubmitting(true);
    let medicamentoCreado = null;
    try {
      let idProductoObjetivo = Number(form.idProducto);

      if (registrandoNuevoMed) {
        medicamentoCreado = await registrarMedicamento(
          construirPayloadMedicamento(nuevoMedForm, { includeCodigo: true })
        );
        idProductoObjetivo = medicamentoCreado.idProducto;
        setMedicamentos((prev) =>
          [medicamentoCreado, ...prev].sort((a, b) =>
            a.nombreComercial.localeCompare(b.nombreComercial)
          )
        );
      }

      const ingresoCreado = await registrarIngreso({
        idProducto: idProductoObjetivo,
        numeroLote: form.numeroLote.trim(),
        cantidadBuenEstado: Number(form.cantidadBuenEstado),
        fechaVencimiento: form.fechaVencimiento,
        cantidadFaltante: form.cantidadFaltante === '' ? null : Number(form.cantidadFaltante),
        observacionFaltantes: form.observacionFaltantes.trim() || null,
      });

      setIngresos((prev) => [ingresoCreado, ...prev]);
      setFeedback({
        type: 'success',
        text: medicamentoCreado
          ? `Medicamento "${medicamentoCreado.nombreComercial}" (${medicamentoCreado.codigoProducto}) e ingreso registrados correctamente. Stock actual: ${ingresoCreado.stockActualResultante} unidades.`
          : `Ingreso registrado para "${ingresoCreado.nombreMedicamento}". Stock actual: ${ingresoCreado.stockActualResultante} unidades.`,
      });
      resetForm();
    } catch (error) {
      if (medicamentoCreado) {
        // El medicamento ya se creó en catálogo: seleccionarlo para no duplicar si corrige el lote.
        seleccionarMedicamento(medicamentoCreado);
        setFieldErrors(error.fieldErrors || {});
        setFeedback({
          type: 'error',
          text: `El medicamento "${medicamentoCreado.nombreComercial}" ya quedó registrado, pero el ingreso falló: ${error.message}`,
        });
      } else if (registrandoNuevoMed) {
        setNuevoMedErrors(error.fieldErrors || {});
        setFieldErrors(error.fieldErrors || {});
        setFeedback({ type: 'error', text: error.message });
      } else {
        setFieldErrors(error.fieldErrors || {});
        setFeedback({ type: 'error', text: error.message });
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="ingresos-shell">
      <header className="ingresos-header">
        <div className="ingresos-brand">
          <div className="ingresos-brand-badge">
            <Truck size={24} />
          </div>
          <div>
            <span className="ingresos-eyebrow">Botica Biofarma · HU-06</span>
            <h1>Registro de Ingreso de Mercadería</h1>
          </div>
        </div>
        <div className="ingresos-stats">
          <div className="ingresos-stat">
            <span>Ingresos registrados</span>
            <strong>{ingresos.length}</strong>
          </div>
          <div className="ingresos-stat ingresos-stat--accent">
            <span>Unidades en buen estado</span>
            <strong>{totalUnidades}</strong>
          </div>
        </div>
      </header>

      {feedback && (
        <div className={`ingresos-alert ingresos-alert--${feedback.type}`} role="alert">
          {feedback.type === 'success' ? <CheckCircle2 size={18} /> : <AlertCircle size={18} />}
          <span>{feedback.text}</span>
        </div>
      )}

      <div className="ingresos-grid">
        <section className="ingresos-panel">
          <div className="ingresos-panel-header">
            <PackagePlus size={20} />
            <h2>Registrar Ingreso</h2>
          </div>

          <form onSubmit={handleSubmit} noValidate className="ingresos-form">
            <div className="ingresos-horizontal-grid">
              <div className="ingresos-form-group">
                <label htmlFor="numeroLote">Número de lote *</label>
                <input
                  id="numeroLote"
                  name="numeroLote"
                  value={form.numeroLote}
                  onChange={handleChange}
                  placeholder="Ej. LOT-2027-A"
                  maxLength={50}
                />
                {fieldErrors.numeroLote && (
                  <span className="ingresos-field-error">{fieldErrors.numeroLote}</span>
                )}
              </div>

              <div className="ingresos-form-group">
                <label htmlFor="cantidadBuenEstado">Cantidad en buen estado *</label>
                <input
                  id="cantidadBuenEstado"
                  name="cantidadBuenEstado"
                  type="number"
                  min="1"
                  step="1"
                  value={form.cantidadBuenEstado}
                  onChange={handleChange}
                  placeholder="0"
                />
                {fieldErrors.cantidadBuenEstado && (
                  <span className="ingresos-field-error">{fieldErrors.cantidadBuenEstado}</span>
                )}
              </div>

              <div className="ingresos-form-group">
                <label htmlFor="fechaVencimiento">Fecha de vencimiento *</label>
                <input
                  id="fechaVencimiento"
                  name="fechaVencimiento"
                  type="date"
                  min={fechaHoyISO()}
                  value={form.fechaVencimiento}
                  onChange={handleChange}
                />
                {fieldErrors.fechaVencimiento && (
                  <span className="ingresos-field-error">{fieldErrors.fechaVencimiento}</span>
                )}
              </div>

              <div className="ingresos-form-group">
                <label htmlFor="cantidadFaltante">Unidades faltantes</label>
                <input
                  id="cantidadFaltante"
                  name="cantidadFaltante"
                  type="number"
                  min="0"
                  step="1"
                  value={form.cantidadFaltante}
                  onChange={handleChange}
                  placeholder="0"
                />
                <small>No se suman al stock; solo quedan registradas como incidencia.</small>
                {fieldErrors.cantidadFaltante && (
                  <span className="ingresos-field-error">{fieldErrors.cantidadFaltante}</span>
                )}
              </div>
            </div>

            <div className="ingresos-form-group">
              <label htmlFor="observacionFaltantes">Observaciones de faltantes / incidencias</label>
              <textarea
                id="observacionFaltantes"
                name="observacionFaltantes"
                value={form.observacionFaltantes}
                onChange={handleChange}
                rows={2}
                maxLength={255}
                placeholder="Ej. El proveedor entregó 2 cajas menos de lo esperado."
              />
              {fieldErrors.observacionFaltantes && (
                <span className="ingresos-field-error">{fieldErrors.observacionFaltantes}</span>
              )}
            </div>

            <div className="ingresos-nuevo-med-box" ref={sugRef}>
              <div className="ingresos-nuevo-med-header">
                <strong>
                  {form.idProducto ? 'Datos del medicamento seleccionado' : 'Datos del medicamento'}
                </strong>
                {form.idProducto && (
                  <button
                    type="button"
                    className="ingresos-inline-create-btn"
                    onClick={limpiarMedicamento}
                  >
                    Registrar uno nuevo
                  </button>
                )}
              </div>

              <div className="ingresos-horizontal-grid">
                <div className="ingresos-form-group ingresos-combo">
                  <label htmlFor="nuevo-codigoProducto">Código único *</label>
                  <input
                    id="nuevo-codigoProducto"
                    name="codigoProducto"
                    autoComplete="off"
                    value={nuevoMedForm.codigoProducto}
                    onChange={handleNuevoMedChange}
                    onFocus={() => !form.idProducto && setCampoSugerencia('codigoProducto')}
                    onKeyDown={(event) => event.key === 'Escape' && setCampoSugerencia(null)}
                    disabled={Boolean(form.idProducto)}
                    placeholder="Ej. MED-001"
                    maxLength={30}
                  />
                  {campoSugerencia === 'codigoProducto' && sugerenciasMed.length > 0 && (
                    <div className="ingresos-combo-dropdown" role="listbox">
                      <ul className="ingresos-combo-list">
                        {sugerenciasMed.map((med) => (
                          <li key={med.idProducto}>
                            <button
                              type="button"
                              role="option"
                              aria-selected={false}
                              className="ingresos-combo-option"
                              onClick={() => seleccionarMedicamento(med)}
                            >
                              <span className="ingresos-combo-option-title">
                                <code>{med.codigoProducto}</code> · {med.nombreComercial}
                              </span>
                              <span className="ingresos-combo-option-meta">
                                {med.principioActivo} · {med.presentacion}
                              </span>
                            </button>
                          </li>
                        ))}
                      </ul>
                    </div>
                  )}
                  {nuevoMedErrors.codigoProducto && (
                    <span className="ingresos-field-error">{nuevoMedErrors.codigoProducto}</span>
                  )}
                </div>

                <div className="ingresos-form-group ingresos-combo">
                  <label htmlFor="nuevo-nombreComercial">Nombre comercial *</label>
                  <input
                    id="nuevo-nombreComercial"
                    name="nombreComercial"
                    autoComplete="off"
                    value={nuevoMedForm.nombreComercial}
                    onChange={handleNuevoMedChange}
                    onFocus={() => !form.idProducto && setCampoSugerencia('nombreComercial')}
                    onKeyDown={(event) => event.key === 'Escape' && setCampoSugerencia(null)}
                    disabled={Boolean(form.idProducto)}
                    placeholder="Ej. Paracetamol 500mg"
                    maxLength={150}
                  />
                  {campoSugerencia === 'nombreComercial' && sugerenciasMed.length > 0 && (
                    <div className="ingresos-combo-dropdown" role="listbox">
                      <ul className="ingresos-combo-list">
                        {sugerenciasMed.map((med) => (
                          <li key={med.idProducto}>
                            <button
                              type="button"
                              role="option"
                              aria-selected={false}
                              className="ingresos-combo-option"
                              onClick={() => seleccionarMedicamento(med)}
                            >
                              <span className="ingresos-combo-option-title">
                                <code>{med.codigoProducto}</code> · {med.nombreComercial}
                              </span>
                              <span className="ingresos-combo-option-meta">
                                {med.principioActivo} · {med.presentacion}
                              </span>
                            </button>
                          </li>
                        ))}
                      </ul>
                    </div>
                  )}
                  {nuevoMedErrors.nombreComercial && (
                    <span className="ingresos-field-error">{nuevoMedErrors.nombreComercial}</span>
                  )}
                </div>

                  <div className="ingresos-form-group">
                    <label htmlFor="nuevo-principioActivo">Principio activo / genérico *</label>
                    <input
                      id="nuevo-principioActivo"
                      name="principioActivo"
                      value={nuevoMedForm.principioActivo}
                      onChange={handleNuevoMedChange}
                      disabled={Boolean(form.idProducto)}
                      placeholder="Ej. Paracetamol"
                      maxLength={150}
                    />
                    {nuevoMedErrors.principioActivo && (
                      <span className="ingresos-field-error">{nuevoMedErrors.principioActivo}</span>
                    )}
                  </div>

                  <div className="ingresos-form-group">
                    <label htmlFor="nuevo-presentacion">Presentación *</label>
                    <input
                      id="nuevo-presentacion"
                      name="presentacion"
                      value={nuevoMedForm.presentacion}
                      onChange={handleNuevoMedChange}
                      disabled={Boolean(form.idProducto)}
                      placeholder="Ej. Caja x 100 tab."
                      maxLength={80}
                    />
                    {nuevoMedErrors.presentacion && (
                      <span className="ingresos-field-error">{nuevoMedErrors.presentacion}</span>
                    )}
                  </div>

                  <div className="ingresos-form-group">
                    <label htmlFor="nuevo-laboratorio">Laboratorio</label>
                    <input
                      id="nuevo-laboratorio"
                      name="laboratorio"
                      value={nuevoMedForm.laboratorio}
                      onChange={handleNuevoMedChange}
                      disabled={Boolean(form.idProducto)}
                      placeholder="Ej. Genfar"
                      maxLength={100}
                    />
                    {nuevoMedErrors.laboratorio && (
                      <span className="ingresos-field-error">{nuevoMedErrors.laboratorio}</span>
                    )}
                  </div>

                  <div className="ingresos-form-group">
                    <label htmlFor="nuevo-precioVenta">Precio unitario (S/) *</label>
                    <input
                      id="nuevo-precioVenta"
                      name="precioVenta"
                      type="number"
                      step="0.01"
                      min="0.01"
                      value={nuevoMedForm.precioVenta}
                      onChange={handleNuevoMedChange}
                      disabled={Boolean(form.idProducto)}
                      placeholder="0.00"
                    />
                    {nuevoMedErrors.precioVenta && (
                      <span className="ingresos-field-error">{nuevoMedErrors.precioVenta}</span>
                    )}
                  </div>

                  <div className="ingresos-form-group">
                    <label htmlFor="nuevo-stockMinimo">Stock mínimo *</label>
                    <input
                      id="nuevo-stockMinimo"
                      name="stockMinimo"
                      type="number"
                      step="1"
                      min="0"
                      value={nuevoMedForm.stockMinimo}
                      onChange={handleNuevoMedChange}
                      disabled={Boolean(form.idProducto)}
                    />
                    {nuevoMedErrors.stockMinimo && (
                      <span className="ingresos-field-error">{nuevoMedErrors.stockMinimo}</span>
                    )}
                  </div>

                  <div className="ingresos-form-group ingresos-checkbox-cell">
                    <label className="ingresos-checkbox-row" htmlFor="nuevo-requiereReceta">
                      <input
                        id="nuevo-requiereReceta"
                        name="requiereReceta"
                        type="checkbox"
                        checked={nuevoMedForm.requiereReceta}
                        onChange={handleNuevoMedChange}
                        disabled={Boolean(form.idProducto)}
                      />
                      <span>Requiere receta médica retenida</span>
                    </label>
                  </div>
                </div>
              </div>

            <div className="ingresos-form-actions">
              <button type="submit" className="ingresos-btn-primary" disabled={submitting}>
                {submitting
                  ? 'Registrando...'
                  : registrandoNuevoMed
                    ? 'Registrar Medicamento e Ingreso'
                    : 'Registrar Ingreso'}
              </button>
              <button type="button" className="ingresos-btn-secondary" onClick={resetForm}>
                Limpiar
              </button>
            </div>
          </form>
        </section>

        <section className="ingresos-panel">
          <div className="ingresos-list-header">
            <h2>Historial de Ingresos</h2>
            <button
              type="button"
              className="ingresos-btn-icon"
              onClick={cargarHistorial}
              title="Actualizar historial"
            >
              <RefreshCw size={16} />
            </button>
          </div>

          {loading ? (
            <p className="ingresos-empty">Cargando historial de ingresos...</p>
          ) : ingresos.length === 0 ? (
            <p className="ingresos-empty">Aún no se registraron ingresos de mercadería.</p>
          ) : (
            <div className="ingresos-table-scroll">
              <table className="ingresos-table">
                <thead>
                  <tr>
                    <th>Fecha</th>
                    <th>Medicamento</th>
                    <th>Lote</th>
                    <th>Vencimiento</th>
                    <th>Cantidad</th>
                    <th>Faltantes</th>
                    <th>Observación</th>
                    <th>Usuario</th>
                  </tr>
                </thead>
                <tbody>
                  {ingresos.map((ingreso) => (
                    <tr key={ingreso.idIngreso}>
                      <td>{formatearFechaHora(ingreso.fechaRegistro)}</td>
                      <td>
                        <strong>{ingreso.nombreMedicamento}</strong>
                        <div className="ingresos-subtext">{ingreso.codigoProducto}</div>
                      </td>
                      <td>
                        <code>{ingreso.numeroLote}</code>
                      </td>
                      <td>{formatearFecha(ingreso.fechaVencimiento)}</td>
                      <td>{ingreso.cantidadIngresada}</td>
                      <td>
                        {ingreso.cantidadFaltante ? (
                          <span className="ingresos-badge ingresos-badge--warn">
                            {ingreso.cantidadFaltante}
                          </span>
                        ) : (
                          '—'
                        )}
                      </td>
                      <td className="ingresos-observacion">{ingreso.observacion || '—'}</td>
                      <td>{ingreso.usuarioRegistro}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
