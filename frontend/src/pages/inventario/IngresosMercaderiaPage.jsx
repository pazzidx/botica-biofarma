import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  AlertCircle,
  AlertTriangle,
  Calendar,
  CheckCircle2,
  FileText,
  Layers,
  PackagePlus,
  Plus,
  RefreshCw,
  RotateCcw,
  Save,
  Search,
  Truck,
} from 'lucide-react';
import {
  listarDisponibilidadActivos,
  listarIngresos,
  listarLotesFefo,
  listarMedicamentosActivos,
  obtenerResumenIngresosHoy,
  registrarIngreso,
} from '../../api/inventarioApi';
import { useAuth } from '../../context/useAuth';
import {
  construirPayloadMedicamento,
  INITIAL_MEDICAMENTO_FORM,
  validarMedicamentoForm,
} from './medicamentoFormUtils';
import {
  coincideRangoFecha,
  extraerUnidadComercial,
  fechaMinimaVencimientoISO,
  formatearFechaHoraIngreso,
  formatearFechaSoloDia,
  INITIAL_INGRESO_FORM,
  validarFormularioIngreso,
} from './ingresosMercaderiaUtils';
import './IngresosMercaderiaPage.css';

const ITEMS_POR_PAGINA = 10;

const RANGOS_FECHA = [
  { id: 'hoy', label: 'Hoy' },
  { id: 'semana', label: 'Esta semana' },
  { id: 'mes', label: 'Este mes' },
  { id: 'todas', label: 'Todas' },
];

const ETIQUETA_VIGENCIA = {
  VERDE: 'Vigente (> 6 meses)',
  AMARILLO: 'Vigente (≤ 6 meses)',
  ROJO: 'Vencido',
};

function medAForm(med) {
  return {
    codigoProducto: med.codigoProducto || '',
    nombreComercial: med.nombreComercial || '',
    principioActivo: med.principioActivo || '',
    presentacion: med.presentacion || '',
    laboratorio: med.laboratorio || '',
    precioVenta: med.precioVenta != null ? String(med.precioVenta) : '',
    stockMinimo: med.stockMinimo != null ? String(med.stockMinimo) : '5',
    requiereReceta: Boolean(med.requiereReceta),
  };
}

export default function IngresosMercaderiaPage() {
  const { rol } = useAuth();
  const esAdministradora = rol === 'ADMINISTRADORA';

  const [medicamentos, setMedicamentos] = useState([]);
  const [stockPorProducto, setStockPorProducto] = useState({});
  const [ingresos, setIngresos] = useState([]);
  const [lotesFefo, setLotesFefo] = useState([]);
  const [resumenHoy, setResumenHoy] = useState({
    ingresosRegistradosHoy: 0,
    unidadesBuenEstadoHoy: 0,
    unidadesFaltantesHoy: 0,
  });
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);

  const [modoNuevoMed, setModoNuevoMed] = useState(false);
  const [busquedaMed, setBusquedaMed] = useState('');
  const [mostrarSugerencias, setMostrarSugerencias] = useState(false);
  const sugRef = useRef(null);

  const [form, setForm] = useState(INITIAL_INGRESO_FORM);
  const [fieldErrors, setFieldErrors] = useState({});
  const [nuevoMedForm, setNuevoMedForm] = useState(INITIAL_MEDICAMENTO_FORM);
  const [nuevoMedErrors, setNuevoMedErrors] = useState({});
  const [feedback, setFeedback] = useState(null);

  const [tabActiva, setTabActiva] = useState('historial');
  const [filtroTexto, setFiltroTexto] = useState('');
  const [filtroRango, setFiltroRango] = useState('todas');
  const [paginaHistorial, setPaginaHistorial] = useState(1);
  const [paginaLotes, setPaginaLotes] = useState(1);

  useEffect(() => {
    const handleOutsideClick = (event) => {
      if (sugRef.current && !sugRef.current.contains(event.target)) {
        setMostrarSugerencias(false);
      }
    };
    document.addEventListener('mousedown', handleOutsideClick);
    return () => document.removeEventListener('mousedown', handleOutsideClick);
  }, []);

  const recargarDatos = useCallback(async () => {
    setLoading(true);
    try {
      const [catalogo, disponibilidad, historial, resumen, fefo] = await Promise.all([
        listarMedicamentosActivos(),
        listarDisponibilidadActivos().catch(() => []),
        listarIngresos(),
        obtenerResumenIngresosHoy(),
        listarLotesFefo(),
      ]);
      setMedicamentos(Array.isArray(catalogo) ? catalogo : []);
      const stockMap = {};
      if (Array.isArray(disponibilidad)) {
        disponibilidad.forEach((item) => {
          stockMap[item.idProducto] = item.stockActual;
        });
      }
      setStockPorProducto(stockMap);
      setIngresos(Array.isArray(historial) ? historial : []);
      if (resumen) {
        setResumenHoy(resumen);
      }
      setLotesFefo(Array.isArray(fefo) ? fefo : []);
    } catch (error) {
      setFeedback({ type: 'error', text: error.message });
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let active = true;
    Promise.all([
      listarMedicamentosActivos(),
      listarDisponibilidadActivos().catch(() => []),
      listarIngresos(),
      obtenerResumenIngresosHoy(),
      listarLotesFefo(),
    ])
      .then(([catalogo, disponibilidad, historial, resumen, fefo]) => {
        if (!active) return;
        setMedicamentos(Array.isArray(catalogo) ? catalogo : []);
        const stockMap = {};
        if (Array.isArray(disponibilidad)) {
          disponibilidad.forEach((item) => {
            stockMap[item.idProducto] = item.stockActual;
          });
        }
        setStockPorProducto(stockMap);
        setIngresos(Array.isArray(historial) ? historial : []);
        if (resumen) {
          setResumenHoy(resumen);
        }
        setLotesFefo(Array.isArray(fefo) ? fefo : []);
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

  const presentacionPorProducto = useMemo(() => {
    const map = {};
    medicamentos.forEach((med) => {
      map[med.idProducto] = med.presentacion;
    });
    return map;
  }, [medicamentos]);

  const sugerenciasMed = useMemo(() => {
    if (!mostrarSugerencias) return [];
    const q = busquedaMed.trim().toLowerCase();
    if (!q) return medicamentos.slice(0, 15);
    return medicamentos
      .filter((med) =>
        [med.codigoProducto, med.nombreComercial, med.principioActivo]
          .filter(Boolean)
          .some((campo) => campo.toLowerCase().includes(q))
      )
      .slice(0, 15);
  }, [mostrarSugerencias, busquedaMed, medicamentos]);

  const registrandoNuevoMed = esAdministradora && modoNuevoMed;
  const camposMedicamentoBloqueados = !registrandoNuevoMed;

  const presentacionActiva = registrandoNuevoMed
    ? nuevoMedForm.presentacion
    : presentacionPorProducto[Number(form.idProducto)] || nuevoMedForm.presentacion;
  const unidadComercial = extraerUnidadComercial(presentacionActiva);
  const stockSeleccionado = form.idProducto ? stockPorProducto[Number(form.idProducto)] : undefined;

  const seleccionarMedicamento = (med) => {
    setModoNuevoMed(false);
    setForm((prev) => ({ ...prev, idProducto: String(med.idProducto) }));
    setNuevoMedForm(medAForm(med));
    setBusquedaMed(`${med.codigoProducto} · ${med.nombreComercial}`);
    setNuevoMedErrors({});
    setFieldErrors((prev) => ({ ...prev, idProducto: undefined }));
    setMostrarSugerencias(false);
  };

  const activarModoExistente = () => {
    setModoNuevoMed(false);
    setForm((prev) => ({ ...prev, idProducto: '' }));
    setNuevoMedForm(INITIAL_MEDICAMENTO_FORM);
    setBusquedaMed('');
    setNuevoMedErrors({});
    setFieldErrors((prev) => ({ ...prev, idProducto: undefined }));
  };

  const activarModoNuevo = () => {
    if (!esAdministradora) return;
    setModoNuevoMed(true);
    setForm((prev) => ({ ...prev, idProducto: '' }));
    setNuevoMedForm(INITIAL_MEDICAMENTO_FORM);
    setBusquedaMed('');
    setMostrarSugerencias(false);
    setNuevoMedErrors({});
    setFieldErrors((prev) => ({ ...prev, idProducto: undefined }));
  };

  const handleNuevoMedChange = (event) => {
    if (camposMedicamentoBloqueados) return;
    const { name, value, type, checked } = event.target;
    setNuevoMedForm((prev) => ({
      ...prev,
      [name]: type === 'checkbox' ? checked : value,
    }));
    setNuevoMedErrors((prev) => ({ ...prev, [name]: undefined }));
  };

  const handleChange = (event) => {
    const { name, value } = event.target;
    setForm((prev) => ({ ...prev, [name]: value }));
    setFieldErrors((prev) => ({ ...prev, [name]: undefined }));
  };

  const resetForm = () => {
    setForm(INITIAL_INGRESO_FORM);
    setModoNuevoMed(false);
    setBusquedaMed('');
    setMostrarSugerencias(false);
    setFieldErrors({});
    setNuevoMedForm(INITIAL_MEDICAMENTO_FORM);
    setNuevoMedErrors({});
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (submitting) return;
    setFeedback(null);

    const errorsIngreso = validarFormularioIngreso(form, {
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
    try {
      const payload = {
        idProducto: registrandoNuevoMed ? null : Number(form.idProducto),
        numeroLote: form.numeroLote.trim(),
        cantidadBuenEstado: Number(form.cantidadBuenEstado),
        fechaVencimiento: form.fechaVencimiento,
        cantidadFaltante: form.cantidadFaltante === '' ? 0 : Number(form.cantidadFaltante),
        observacionFaltantes: form.observacionFaltantes.trim() || null,
        nuevoMedicamento: registrandoNuevoMed
          ? construirPayloadMedicamento(nuevoMedForm, { includeCodigo: true })
          : null,
      };

      const ingresoCreado = await registrarIngreso(payload);

      setFeedback({
        type: 'success',
        text: registrandoNuevoMed
          ? `Medicamento "${ingresoCreado.nombreMedicamento}" (${ingresoCreado.codigoProducto}) e ingreso registrados correctamente. Stock actual: ${ingresoCreado.stockActualResultante} ${unidadComercial.toLowerCase()}.`
          : `Ingreso registrado para "${ingresoCreado.nombreMedicamento}". Stock actual: ${ingresoCreado.stockActualResultante} ${unidadComercial.toLowerCase()}.`,
      });
      resetForm();
      setPaginaHistorial(1);
      setPaginaLotes(1);
      await recargarDatos();
    } catch (error) {
      setFieldErrors(error.fieldErrors || {});
      if (registrandoNuevoMed) {
        setNuevoMedErrors(error.fieldErrors || {});
      }
      setFeedback({ type: 'error', text: error.message });
    } finally {
      setSubmitting(false);
    }
  };

  const ingresosFiltrados = useMemo(() => {
    const q = filtroTexto.trim().toLowerCase();
    return ingresos.filter((item) => {
      if (!coincideRangoFecha(item.fechaRegistro, filtroRango)) {
        return false;
      }
      if (!q) return true;
      return [item.nombreMedicamento, item.codigoProducto, item.numeroLote]
        .filter(Boolean)
        .some((campo) => campo.toLowerCase().includes(q));
    });
  }, [ingresos, filtroTexto, filtroRango]);

  const lotesFiltrados = useMemo(() => {
    const q = filtroTexto.trim().toLowerCase();
    return lotesFefo.filter((lote) => {
      if (!q) return true;
      return [lote.nombreMedicamento, lote.codigoProducto, lote.numeroLote]
        .filter(Boolean)
        .some((campo) => campo.toLowerCase().includes(q));
    });
  }, [lotesFefo, filtroTexto]);

  const totalPaginasHist = Math.max(1, Math.ceil(ingresosFiltrados.length / ITEMS_POR_PAGINA));
  const inicioHist = (paginaHistorial - 1) * ITEMS_POR_PAGINA;
  const ingresosPaginados = ingresosFiltrados.slice(inicioHist, inicioHist + ITEMS_POR_PAGINA);

  const totalPaginasLotes = Math.max(1, Math.ceil(lotesFiltrados.length / ITEMS_POR_PAGINA));
  const inicioLotes = (paginaLotes - 1) * ITEMS_POR_PAGINA;
  const lotesPaginados = lotesFiltrados.slice(inicioLotes, inicioLotes + ITEMS_POR_PAGINA);

  const fechaMinima = fechaMinimaVencimientoISO();

  return (
    <div className="ingresos-shell">
      <header className="ingresos-header">
        <div className="ingresos-brand">
          <div className="ingresos-brand-badge" aria-hidden="true">
            <Truck size={24} strokeWidth={2} />
          </div>
          <div className="ingresos-brand-copy">
            <span className="ingresos-eyebrow">Botica Biofarma · HU-06</span>
            <h1>Registro de Ingreso de Mercadería</h1>
            <p className="ingresos-subtitle">
              Controla los ingresos, lotes y vencimientos de los medicamentos.
            </p>
          </div>
        </div>
        <div className="ingresos-stats">
          <div className="ingresos-stat">
            <div className="ingresos-stat-icon is-blue" aria-hidden="true">
              <Calendar size={18} strokeWidth={2} />
            </div>
            <div className="ingresos-stat-meta">
              <span>Ingresos hoy</span>
              <strong>{resumenHoy.ingresosRegistradosHoy}</strong>
            </div>
          </div>
          <div className="ingresos-stat ingresos-stat--accent">
            <div className="ingresos-stat-icon is-green" aria-hidden="true">
              <CheckCircle2 size={18} strokeWidth={2} />
            </div>
            <div className="ingresos-stat-meta">
              <span>Unidades en buen estado</span>
              <strong>{resumenHoy.unidadesBuenEstadoHoy}</strong>
            </div>
          </div>
          <div className="ingresos-stat ingresos-stat--warn">
            <div className="ingresos-stat-icon is-amber" aria-hidden="true">
              <AlertTriangle size={18} strokeWidth={2} />
            </div>
            <div className="ingresos-stat-meta">
              <span>Unidades faltantes/dañadas</span>
              <strong>{resumenHoy.unidadesFaltantesHoy}</strong>
            </div>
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
            <PackagePlus size={20} strokeWidth={2} />
            <h2>Registrar Ingreso de Mercadería</h2>
            {stockSeleccionado !== undefined && !registrandoNuevoMed && (
              <span className="ingresos-stock-pill">
                Stock actual: <strong>{stockSeleccionado}</strong> {unidadComercial.toLowerCase()}
              </span>
            )}
          </div>

          <form onSubmit={handleSubmit} noValidate className="ingresos-form">
            <div className="ingresos-search-row" ref={sugRef}>
              <div className="ingresos-form-group ingresos-combo ingresos-search-row-input">
                <label htmlFor="buscar-medicamento-activo">
                  {registrandoNuevoMed
                    ? 'Registrando nuevo medicamento en catálogo y stock'
                    : 'Buscar medicamento activo (código, nombre comercial o principio activo) *'}
                </label>
                {!registrandoNuevoMed && (
                  <>
                    <div className="ingresos-search-input-wrap">
                      <Search size={16} className="ingresos-search-icon" aria-hidden="true" />
                      <input
                        id="buscar-medicamento-activo"
                        type="text"
                        autoComplete="off"
                        value={busquedaMed}
                        onFocus={() => setMostrarSugerencias(true)}
                        onChange={(e) => {
                          setBusquedaMed(e.target.value);
                          setMostrarSugerencias(true);
                          if (form.idProducto) {
                            setForm((prev) => ({ ...prev, idProducto: '' }));
                            setNuevoMedForm(INITIAL_MEDICAMENTO_FORM);
                          }
                        }}
                        onKeyDown={(e) => e.key === 'Escape' && setMostrarSugerencias(false)}
                        placeholder="Ej. MED-001, Paracetamol, Ibuprofeno..."
                      />
                    </div>
                    {mostrarSugerencias && sugerenciasMed.length > 0 && (
                      <div className="ingresos-combo-dropdown" role="listbox">
                        <ul className="ingresos-combo-list">
                          {sugerenciasMed.map((med) => (
                            <li key={med.idProducto}>
                              <button
                                type="button"
                                role="option"
                                aria-selected={String(med.idProducto) === form.idProducto}
                                className="ingresos-combo-option"
                                onClick={() => seleccionarMedicamento(med)}
                              >
                                <span className="ingresos-combo-option-title">
                                  <code>{med.codigoProducto}</code> · {med.nombreComercial}
                                </span>
                                <span className="ingresos-combo-option-meta">
                                  {med.principioActivo} · {med.presentacion} · Stock:{' '}
                                  {stockPorProducto[med.idProducto] ?? 0}
                                </span>
                              </button>
                            </li>
                          ))}
                        </ul>
                      </div>
                    )}
                    {fieldErrors.idProducto && (
                      <span className="ingresos-field-error">{fieldErrors.idProducto}</span>
                    )}
                  </>
                )}
              </div>

              {esAdministradora && (
                <button
                  type="button"
                  className={`ingresos-new-med-btn${registrandoNuevoMed ? ' is-active' : ''}`}
                  onClick={registrandoNuevoMed ? activarModoExistente : activarModoNuevo}
                >
                  {!registrandoNuevoMed && <Plus size={15} strokeWidth={2.3} aria-hidden="true" />}
                  <span>
                    {registrandoNuevoMed ? 'Usar medicamento existente' : 'Nuevo medicamento'}
                  </span>
                </button>
              )}
            </div>

            <div className="ingresos-horizontal-grid">
                <div className="ingresos-form-group">
                  <label htmlFor="nuevo-codigoProducto">Código único *</label>
                  <input
                    id="nuevo-codigoProducto"
                    name="codigoProducto"
                    autoComplete="off"
                    value={nuevoMedForm.codigoProducto}
                    onChange={handleNuevoMedChange}
                    disabled={camposMedicamentoBloqueados}
                    placeholder="Ej. MED-036"
                    maxLength={30}
                  />
                  {nuevoMedErrors.codigoProducto && (
                    <span className="ingresos-field-error">{nuevoMedErrors.codigoProducto}</span>
                  )}
                </div>

                <div className="ingresos-form-group">
                  <label htmlFor="nuevo-nombreComercial">Nombre comercial *</label>
                  <input
                    id="nuevo-nombreComercial"
                    name="nombreComercial"
                    autoComplete="off"
                    value={nuevoMedForm.nombreComercial}
                    onChange={handleNuevoMedChange}
                    disabled={camposMedicamentoBloqueados}
                    placeholder="Ej. Paracetamol 500mg"
                    maxLength={150}
                  />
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
                    disabled={camposMedicamentoBloqueados}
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
                    disabled={camposMedicamentoBloqueados}
                    placeholder="Ej. Caja x 100 tabletas"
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
                    disabled={camposMedicamentoBloqueados}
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
                    disabled={camposMedicamentoBloqueados}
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
                    disabled={camposMedicamentoBloqueados}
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
                      disabled={camposMedicamentoBloqueados}
                    />
                    <span>Requiere receta médica retenida</span>
                  </label>
                </div>
              </div>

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
                <label htmlFor="cantidadBuenEstado">
                  Cantidad en buen estado ({unidadComercial}) *
                </label>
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
                  min={fechaMinima}
                  value={form.fechaVencimiento}
                  onChange={handleChange}
                />
                <small>Mínimo 6 meses completos de vigencia desde hoy.</small>
                {fieldErrors.fechaVencimiento && (
                  <span className="ingresos-field-error">{fieldErrors.fechaVencimiento}</span>
                )}
              </div>

              <div className="ingresos-form-group">
                <label htmlFor="cantidadFaltante">
                  Unidades faltantes / dañadas ({unidadComercial})
                </label>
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
                <small>No se suman al stock; si es mayor a 0, la observación es obligatoria.</small>
                {fieldErrors.cantidadFaltante && (
                  <span className="ingresos-field-error">{fieldErrors.cantidadFaltante}</span>
                )}
              </div>
            </div>

            <div className="ingresos-form-group">
              <label htmlFor="observacionFaltantes">
                Observaciones de faltantes / incidencias
                {Number(form.cantidadFaltante) > 0 ? ' *' : ''}
              </label>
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

            <div className="ingresos-form-actions">
              <button type="button" className="ingresos-btn-secondary" onClick={resetForm}>
                <RotateCcw size={15} aria-hidden="true" />
                <span>Limpiar</span>
              </button>
              <button type="submit" className="ingresos-btn-primary" disabled={submitting}>
                <Save size={15} aria-hidden="true" />
                <span>
                  {submitting
                    ? 'Registrando...'
                    : registrandoNuevoMed
                      ? 'Registrar Medicamento e Ingreso'
                      : 'Registrar Ingreso de Stock'}
                </span>
              </button>
            </div>
          </form>
        </section>

        <section className="ingresos-panel">
          <div className="ingresos-list-header">
            <div className="ingresos-tabs" role="tablist" aria-label="Vistas de inventario">
              <button
                type="button"
                role="tab"
                aria-selected={tabActiva === 'historial'}
                className={`ingresos-tab-btn${tabActiva === 'historial' ? ' is-active' : ''}`}
                onClick={() => setTabActiva('historial')}
              >
                <FileText size={15} aria-hidden="true" />
                <span>Historial de Ingresos ({ingresosFiltrados.length})</span>
              </button>
              <button
                type="button"
                role="tab"
                aria-selected={tabActiva === 'lotes'}
                className={`ingresos-tab-btn${tabActiva === 'lotes' ? ' is-active' : ''}`}
                onClick={() => setTabActiva('lotes')}
              >
                <Layers size={15} aria-hidden="true" />
                <span>Control por Lotes FEFO ({lotesFiltrados.length})</span>
              </button>
            </div>
          </div>

          <div className="ingresos-filters-bar">
            <div className="ingresos-search-input-wrap ingresos-filter-search">
              <Search size={15} className="ingresos-search-icon" aria-hidden="true" />
              <input
                type="text"
                value={filtroTexto}
                onChange={(e) => {
                  setFiltroTexto(e.target.value);
                  setPaginaHistorial(1);
                  setPaginaLotes(1);
                }}
                placeholder="Filtrar por medicamento, código o número de lote..."
              />
            </div>

            {tabActiva === 'historial' && (
              <div className="ingresos-date-pills" role="group" aria-label="Filtro por rango de fecha">
                {RANGOS_FECHA.map((rango) => (
                  <button
                    key={rango.id}
                    type="button"
                    className={`ingresos-date-pill${filtroRango === rango.id ? ' is-active' : ''}`}
                    onClick={() => {
                      setFiltroRango(rango.id);
                      setPaginaHistorial(1);
                    }}
                  >
                    {rango.label}
                  </button>
                ))}
              </div>
            )}

            <button
              type="button"
              className="ingresos-refresh-btn"
              onClick={recargarDatos}
              title="Actualizar información"
            >
              <RefreshCw size={15} aria-hidden="true" />
              <span>Actualizar</span>
            </button>
          </div>

          {loading ? (
            <p className="ingresos-empty">Cargando información de ingresos y lotes...</p>
          ) : tabActiva === 'historial' ? (
            ingresosFiltrados.length === 0 ? (
              <p className="ingresos-empty">No se encontraron ingresos para los filtros seleccionados.</p>
            ) : (
              <>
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
                      {ingresosPaginados.map((ingreso) => {
                        const unidad = extraerUnidadComercial(
                          presentacionPorProducto[ingreso.idProducto]
                        ).toLowerCase();
                        return (
                          <tr key={ingreso.idIngreso}>
                            <td>{formatearFechaHoraIngreso(ingreso.fechaRegistro)}</td>
                            <td>
                              <strong>{ingreso.nombreMedicamento}</strong>
                              <div className="ingresos-subtext">{ingreso.codigoProducto}</div>
                            </td>
                            <td>
                              <code>{ingreso.numeroLote}</code>
                            </td>
                            <td>{formatearFechaSoloDia(ingreso.fechaVencimiento)}</td>
                            <td>
                              <strong>{ingreso.cantidadIngresada}</strong> {unidad}
                            </td>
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
                        );
                      })}
                    </tbody>
                  </table>
                </div>

                <div className="ingresos-pagination" role="navigation" aria-label="Paginación de ingresos">
                  <span className="ingresos-pagination-info">
                    Mostrando {inicioHist + 1}–{Math.min(inicioHist + ITEMS_POR_PAGINA, ingresosFiltrados.length)} de{' '}
                    {ingresosFiltrados.length} ingresos
                  </span>
                  <div className="ingresos-pagination-controls">
                    <button
                      type="button"
                      className="ingresos-page-btn"
                      onClick={() => setPaginaHistorial((p) => Math.max(1, p - 1))}
                      disabled={paginaHistorial === 1}
                    >
                      Anterior
                    </button>
                    {Array.from({ length: totalPaginasHist }, (_, idx) => idx + 1).map((num) => (
                      <button
                        key={num}
                        type="button"
                        className={`ingresos-page-btn is-number${num === paginaHistorial ? ' is-active' : ''}`}
                        onClick={() => setPaginaHistorial(num)}
                      >
                        {num}
                      </button>
                    ))}
                    <button
                      type="button"
                      className="ingresos-page-btn"
                      onClick={() => setPaginaHistorial((p) => Math.min(totalPaginasHist, p + 1))}
                      disabled={paginaHistorial === totalPaginasHist}
                    >
                      Siguiente
                    </button>
                  </div>
                </div>
              </>
            )
          ) : lotesFiltrados.length === 0 ? (
            <p className="ingresos-empty">No se encontraron lotes con stock disponible.</p>
          ) : (
            <>
              <div className="ingresos-table-scroll">
                <table className="ingresos-table">
                  <thead>
                    <tr>
                      <th>Medicamento</th>
                      <th>N.º Lote</th>
                      <th>Vencimiento</th>
                      <th>Stock disponible</th>
                      <th>Estado de vigencia</th>
                    </tr>
                  </thead>
                  <tbody>
                    {lotesPaginados.map((lote) => {
                      const unidad = extraerUnidadComercial(lote.presentacion).toLowerCase();
                      const claseEstado =
                        lote.estadoVigencia === 'ROJO'
                          ? 'is-rojo'
                          : lote.estadoVigencia === 'AMARILLO'
                            ? 'is-amarillo'
                            : 'is-verde';
                      return (
                        <tr key={lote.idLote}>
                          <td>
                            <strong>{lote.nombreMedicamento}</strong>
                            <div className="ingresos-subtext">{lote.codigoProducto}</div>
                          </td>
                          <td>
                            <code>{lote.numeroLote}</code>
                          </td>
                          <td>{formatearFechaSoloDia(lote.fechaVencimiento)}</td>
                          <td>
                            <strong>{lote.cantidadActual}</strong> {unidad}
                          </td>
                          <td>
                            <span className={`ingresos-vigencia-pill ${claseEstado}`}>
                              {ETIQUETA_VIGENCIA[lote.estadoVigencia] || lote.estadoVigencia}
                            </span>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>

              <div className="ingresos-pagination" role="navigation" aria-label="Paginación de lotes FEFO">
                <span className="ingresos-pagination-info">
                  Mostrando {inicioLotes + 1}–{Math.min(inicioLotes + ITEMS_POR_PAGINA, lotesFiltrados.length)} de{' '}
                  {lotesFiltrados.length} lotes
                </span>
                <div className="ingresos-pagination-controls">
                  <button
                    type="button"
                    className="ingresos-page-btn"
                    onClick={() => setPaginaLotes((p) => Math.max(1, p - 1))}
                    disabled={paginaLotes === 1}
                  >
                    Anterior
                  </button>
                  {Array.from({ length: totalPaginasLotes }, (_, idx) => idx + 1).map((num) => (
                    <button
                      key={num}
                      type="button"
                      className={`ingresos-page-btn is-number${num === paginaLotes ? ' is-active' : ''}`}
                      onClick={() => setPaginaLotes(num)}
                    >
                      {num}
                    </button>
                  ))}
                  <button
                    type="button"
                    className="ingresos-page-btn"
                    onClick={() => setPaginaLotes((p) => Math.min(totalPaginasLotes, p + 1))}
                    disabled={paginaLotes === totalPaginasLotes}
                  >
                    Siguiente
                  </button>
                </div>
              </div>
            </>
          )}
        </section>
      </div>
    </div>
  );
}
