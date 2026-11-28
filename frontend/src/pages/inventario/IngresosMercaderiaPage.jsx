import { useCallback, useEffect, useMemo, useState } from 'react';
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

function validarFormulario(form) {
  const errors = {};

  if (!form.idProducto) {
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

  const handleChange = (event) => {
    const { name, value } = event.target;
    setForm((prev) => ({ ...prev, [name]: value }));
    setFieldErrors((prev) => ({ ...prev, [name]: undefined }));
  };

  const resetForm = () => {
    setForm(INITIAL_FORM);
    setFieldErrors({});
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setFeedback(null);

    const errors = validarFormulario(form);
    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      return;
    }

    setSubmitting(true);
    try {
      const creado = await registrarIngreso({
        idProducto: Number(form.idProducto),
        numeroLote: form.numeroLote.trim(),
        cantidadBuenEstado: Number(form.cantidadBuenEstado),
        fechaVencimiento: form.fechaVencimiento,
        cantidadFaltante: form.cantidadFaltante === '' ? null : Number(form.cantidadFaltante),
        observacionFaltantes: form.observacionFaltantes.trim() || null,
      });

      setIngresos((prev) => [creado, ...prev]);
      setFeedback({
        type: 'success',
        text: `Ingreso registrado para "${creado.nombreMedicamento}". Stock actual: ${creado.stockActualResultante} unidades.`,
      });
      resetForm();
    } catch (error) {
      setFieldErrors(error.fieldErrors || {});
      setFeedback({ type: 'error', text: error.message });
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
            <h1>Ingresos de Mercadería</h1>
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
            <div className="ingresos-form-group">
              <label htmlFor="idProducto">Medicamento activo *</label>
              <select
                id="idProducto"
                name="idProducto"
                value={form.idProducto}
                onChange={handleChange}
              >
                <option value="">Seleccione un medicamento...</option>
                {medicamentos.map((med) => (
                  <option key={med.idProducto} value={med.idProducto}>
                    {med.codigoProducto} · {med.nombreComercial}
                  </option>
                ))}
              </select>
              {fieldErrors.idProducto && (
                <span className="ingresos-field-error">{fieldErrors.idProducto}</span>
              )}
            </div>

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

            <div className="ingresos-form-row">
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

            <div className="ingresos-form-group">
              <label htmlFor="observacionFaltantes">Observaciones de faltantes / incidencias</label>
              <textarea
                id="observacionFaltantes"
                name="observacionFaltantes"
                value={form.observacionFaltantes}
                onChange={handleChange}
                rows={3}
                maxLength={255}
                placeholder="Ej. El proveedor entregó 2 cajas menos de lo esperado."
              />
              {fieldErrors.observacionFaltantes && (
                <span className="ingresos-field-error">{fieldErrors.observacionFaltantes}</span>
              )}
            </div>

            <div className="ingresos-form-actions">
              <button type="submit" className="ingresos-btn-primary" disabled={submitting}>
                {submitting ? 'Registrando...' : 'Registrar Ingreso'}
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
