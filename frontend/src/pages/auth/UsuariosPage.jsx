import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertCircle,
  CheckCircle2,
  Eye,
  EyeOff,
  LogIn,
  Pencil,
  Power,
  RefreshCw,
  Search,
  ShieldCheck,
  Trash2,
  User,
  UserPlus,
  Users,
  X,
} from 'lucide-react';
import {
  activarUsuario,
  actualizarUsuario,
  eliminarUsuario,
  listarUsuarios,
  registrarUsuario,
} from '../../api/usuariosApi';
import { useAuth } from '../../context/useAuth';
import { formatearRol } from '../../utils/roleUtils';
import { formatearFechaHoraCorta } from '../../utils/dateFormatUtils';
import {
  formatearNombrePropio,
  INITIAL_USUARIO_FORM,
  validarCampoNombre,
  validarFormularioEdicion,
  validarFormularioRegistro,
} from './usuariosFormUtils';
import './UsuariosPage.css';

const ITEMS_PER_PAGE = 8;

export default function UsuariosPage() {
  const { usuario: usuarioSesion } = useAuth();

  const [activeTab, setActiveTab] = useState('listado');
  const [form, setForm] = useState(INITIAL_USUARIO_FORM);
  const [fieldErrors, setFieldErrors] = useState({});
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const [usuarios, setUsuarios] = useState([]);
  const [loadingList, setLoadingList] = useState(true);
  const [busqueda, setBusqueda] = useState('');
  const [filtroRol, setFiltroRol] = useState('TODOS');
  const [currentPage, setCurrentPage] = useState(1);

  const [editingUser, setEditingUser] = useState(null);
  const [editForm, setEditForm] = useState({ nombres: '', apellidos: '' });
  const [editErrors, setEditErrors] = useState({});
  const [savingEdit, setSavingEdit] = useState(false);

  const [confirmDeleteUser, setConfirmDeleteUser] = useState(null);
  const [processingActionId, setProcessingActionId] = useState(null);

  const [feedback, setFeedback] = useState(null);

  const fetchUsuarios = useCallback(async () => {
    const data = await listarUsuarios();
    return Array.isArray(data) ? data : [];
  }, []);

  const cargarUsuarios = useCallback(async () => {
    setLoadingList(true);
    try {
      const lista = await fetchUsuarios();
      setUsuarios(lista);
    } catch (error) {
      setFeedback({
        type: 'error',
        message: error.message || 'No se pudo cargar la lista de usuarios.',
      });
    } finally {
      setLoadingList(false);
    }
  }, [fetchUsuarios]);

  useEffect(() => {
    let active = true;
    fetchUsuarios()
      .then((lista) => {
        if (active) setUsuarios(lista);
      })
      .catch((error) => {
        if (active) {
          setFeedback({
            type: 'error',
            message: error.message || 'No se pudo cargar la lista de usuarios.',
          });
        }
      })
      .finally(() => {
        if (active) setLoadingList(false);
      });
    return () => {
      active = false;
    };
  }, [fetchUsuarios]);

  const esCuentaProtegida = useCallback(
    (user) => {
      const codigoLower = user.codigoUsuario?.toLowerCase();
      const sesionLower = usuarioSesion?.codigoUsuario?.toLowerCase();
      return (
        codigoLower === 'admin' ||
        user.rol === 'ADMINISTRADORA' ||
        Boolean(sesionLower && codigoLower === sesionLower)
      );
    },
    [usuarioSesion]
  );

  const handleChange = (event) => {
    const { name, value } = event.target;
    const esCampoNombre = name === 'nombres' || name === 'apellidos';
    const valorFinal = esCampoNombre ? formatearNombrePropio(value) : value;

    setForm((prev) => ({ ...prev, [name]: valorFinal }));

    setFieldErrors((prev) => {
      if (!prev[name]) return prev;
      const next = { ...prev };
      delete next[name];
      return next;
    });
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setFeedback(null);

    const validationErrors = validarFormularioRegistro(form);
    if (Object.keys(validationErrors).length > 0) {
      setFieldErrors(validationErrors);
      return;
    }

    setSubmitting(true);
    try {
      const creado = await registrarUsuario({
        codigoUsuario: form.codigoUsuario.trim(),
        nombres: form.nombres.trim(),
        apellidos: form.apellidos.trim(),
        password: form.password,
        rol: 'TRABAJADORA',
      });

      setForm(INITIAL_USUARIO_FORM);
      setFieldErrors({});
      setShowPassword(false);
      setUsuarios((prev) => [creado, ...prev]);
      setCurrentPage(1);
      setActiveTab('listado');
      setFeedback({
        type: 'success',
        message: `Trabajador "${creado.codigoUsuario}" registrado correctamente.`,
      });
    } catch (error) {
      if (error.fieldErrors && Object.keys(error.fieldErrors).length > 0) {
        setFieldErrors(error.fieldErrors);
      }
      setFeedback({
        type: 'error',
        message: error.message || 'No se pudo registrar el usuario.',
      });
    } finally {
      setSubmitting(false);
    }
  };

  const abrirModalEdicion = (user) => {
    setEditingUser(user);
    setEditForm({ nombres: user.nombres, apellidos: user.apellidos });
    setEditErrors({});
  };

  const cerrarModalEdicion = () => {
    if (savingEdit) return;
    setEditingUser(null);
    setEditErrors({});
  };

  const handleEditChange = (event) => {
    const { name, value } = event.target;
    const valorFinal = formatearNombrePropio(value);
    setEditForm((prev) => ({ ...prev, [name]: valorFinal }));
    const etiqueta = name === 'nombres' ? 'Los nombres' : 'Los apellidos';
    const errorMsg = validarCampoNombre(valorFinal, etiqueta);
    setEditErrors((prev) => {
      const next = { ...prev };
      if (errorMsg) {
        next[name] = errorMsg;
      } else {
        delete next[name];
      }
      return next;
    });
  };

  const handleEditSubmit = async (event) => {
    event.preventDefault();
    if (!editingUser) return;

    const validationErrors = validarFormularioEdicion(editForm);
    if (Object.keys(validationErrors).length > 0) {
      setEditErrors(validationErrors);
      return;
    }

    setSavingEdit(true);
    setFeedback(null);
    try {
      const actualizado = await actualizarUsuario(editingUser.idUsuario, {
        nombres: editForm.nombres.trim(),
        apellidos: editForm.apellidos.trim(),
      });
      setUsuarios((prev) =>
        prev.map((u) => (u.idUsuario === actualizado.idUsuario ? actualizado : u))
      );
      setEditingUser(null);
      setFeedback({
        type: 'success',
        message: `Datos personales de "${actualizado.codigoUsuario}" actualizados.`,
      });
    } catch (error) {
      if (error.fieldErrors && Object.keys(error.fieldErrors).length > 0) {
        setEditErrors(error.fieldErrors);
      }
      setFeedback({
        type: 'error',
        message: error.message || 'No se pudo actualizar el usuario.',
      });
    } finally {
      setSavingEdit(false);
    }
  };

  const confirmarEliminacion = async () => {
    if (!confirmDeleteUser) return;
    const target = confirmDeleteUser;

    setProcessingActionId(target.idUsuario);
    setFeedback(null);
    try {
      const resultado = await eliminarUsuario(target.idUsuario);
      if (resultado.eliminadoFisicamente) {
        setUsuarios((prev) => prev.filter((u) => u.idUsuario !== target.idUsuario));
      } else if (resultado.usuario) {
        setUsuarios((prev) =>
          prev.map((u) => (u.idUsuario === resultado.usuario.idUsuario ? resultado.usuario : u))
        );
      }
      setConfirmDeleteUser(null);
      setFeedback({
        type: 'success',
        message: resultado.mensaje || `Operación realizada sobre "${target.codigoUsuario}".`,
      });
    } catch (error) {
      setConfirmDeleteUser(null);
      setFeedback({
        type: 'error',
        message: error.message || 'No se pudo eliminar o desactivar el usuario.',
      });
    } finally {
      setProcessingActionId(null);
    }
  };

  const handleActivar = async (user) => {
    setProcessingActionId(user.idUsuario);
    setFeedback(null);
    try {
      const reactivado = await activarUsuario(user.idUsuario);
      setUsuarios((prev) =>
        prev.map((u) => (u.idUsuario === reactivado.idUsuario ? reactivado : u))
      );
      setFeedback({
        type: 'success',
        message: `Cuenta "${reactivado.codigoUsuario}" reactivada correctamente.`,
      });
    } catch (error) {
      setFeedback({
        type: 'error',
        message: error.message || 'No se pudo reactivar el usuario.',
      });
    } finally {
      setProcessingActionId(null);
    }
  };

  const usuariosFiltrados = useMemo(() => {
    const q = busqueda.trim().toLowerCase();
    return usuarios.filter((u) => {
      if (filtroRol !== 'TODOS' && u.rol !== filtroRol) {
        return false;
      }
      if (!q) return true;
      const fullName = `${u.nombres} ${u.apellidos}`.toLowerCase();
      return (
        u.codigoUsuario.toLowerCase().includes(q) ||
        fullName.includes(q) ||
        formatearRol(u.rol).toLowerCase().includes(q) ||
        u.rol.toLowerCase().includes(q)
      );
    });
  }, [usuarios, busqueda, filtroRol]);

  const totalPages = Math.max(1, Math.ceil(usuariosFiltrados.length / ITEMS_PER_PAGE));
  const safePage = Math.min(currentPage, totalPages);

  const usuariosPaginados = useMemo(() => {
    const start = (safePage - 1) * ITEMS_PER_PAGE;
    return usuariosFiltrados.slice(start, start + ITEMS_PER_PAGE);
  }, [usuariosFiltrados, safePage]);

  const rangoInicio = usuariosFiltrados.length === 0 ? 0 : (safePage - 1) * ITEMS_PER_PAGE + 1;
  const rangoFin = Math.min(safePage * ITEMS_PER_PAGE, usuariosFiltrados.length);

  const resumenRoles = useMemo(() => {
    return usuarios.reduce(
      (acc, u) => {
        if (u.rol === 'ADMINISTRADORA') acc.administradoras += 1;
        if (u.rol === 'TRABAJADORA') acc.trabajadoras += 1;
        return acc;
      },
      { administradoras: 0, trabajadoras: 0 }
    );
  }, [usuarios]);

  return (
    <div className="usuarios-shell">
      <header className="usuarios-header">
        <div className="brand-block">
          <div className="brand-badge">
            <Users size={24} aria-hidden="true" />
          </div>
          <div>
            <span className="brand-eyebrow">Botica Biofarma</span>
            <h1>Registro y Gestión de Usuarios</h1>
            <p className="brand-subtitle">
              Administra las cuentas del personal, sus roles y accesos al sistema.
            </p>
          </div>
        </div>

        <div className="header-stats" aria-label="Resumen de cuentas registradas">
          <div className="stat-chip stat-chip--total">
            <div className="stat-chip-icon">
              <Users size={18} aria-hidden="true" />
            </div>
            <div className="stat-chip-copy">
              <span className="stat-label">Total cuentas</span>
              <strong className="stat-value">{usuarios.length}</strong>
            </div>
          </div>

          <div className="stat-chip stat-chip--admin">
            <div className="stat-chip-icon">
              <ShieldCheck size={18} aria-hidden="true" />
            </div>
            <div className="stat-chip-copy">
              <span className="stat-label">Administradores</span>
              <strong className="stat-value">{resumenRoles.administradoras}</strong>
            </div>
          </div>

          <div className="stat-chip stat-chip--worker">
            <div className="stat-chip-icon">
              <User size={18} aria-hidden="true" />
            </div>
            <div className="stat-chip-copy">
              <span className="stat-label">Trabajadores</span>
              <strong className="stat-value">{resumenRoles.trabajadoras}</strong>
            </div>
          </div>
        </div>
      </header>

      {feedback && (
        <div
          className={`feedback-banner ${feedback.type === 'success' ? 'is-success' : 'is-error'}`}
          role={feedback.type === 'error' ? 'alert' : 'status'}
        >
          {feedback.type === 'success' ? (
            <CheckCircle2 size={20} aria-hidden="true" />
          ) : (
            <AlertCircle size={20} aria-hidden="true" />
          )}
          <span>{feedback.message}</span>
        </div>
      )}

      <div className="usuarios-tabs" role="tablist" aria-label="Vistas de gestión de usuarios">
        <button
          type="button"
          role="tab"
          aria-selected={activeTab === 'listado'}
          className={`usuarios-tab ${activeTab === 'listado' ? 'is-active' : ''}`}
          onClick={() => setActiveTab('listado')}
        >
          <Users size={16} aria-hidden="true" />
          <span>Cuentas Registradas ({usuarios.length})</span>
        </button>

        <button
          type="button"
          role="tab"
          aria-selected={activeTab === 'registro'}
          className={`usuarios-tab ${activeTab === 'registro' ? 'is-active' : ''}`}
          onClick={() => setActiveTab('registro')}
        >
          <UserPlus size={16} aria-hidden="true" />
          <span>Nueva Cuenta de Trabajador</span>
        </button>
      </div>

      {activeTab === 'listado' ? (
        <section className="panel-card" aria-labelledby="titulo-listado">
          <div className="usuarios-toolbar">
            <div className="panel-heading">
              <Users size={22} aria-hidden="true" />
              <div>
                <h2 id="titulo-listado">Cuentas Registradas</h2>
                <p>Personal autorizado en Botica Biofarma.</p>
              </div>
            </div>

            <div className="toolbar-controls">
              <div className="search-bar">
                <Search size={17} aria-hidden="true" />
                <input
                  type="search"
                  placeholder="Buscar por código, nombre o rol..."
                  value={busqueda}
                  onChange={(e) => {
                    setBusqueda(e.target.value);
                    setCurrentPage(1);
                  }}
                  aria-label="Buscar usuarios"
                />
              </div>

              <select
                className="role-filter-select"
                value={filtroRol}
                onChange={(e) => {
                  setFiltroRol(e.target.value);
                  setCurrentPage(1);
                }}
                aria-label="Filtrar por rol"
              >
                <option value="TODOS">Todos los roles</option>
                <option value="ADMINISTRADORA">Administradores</option>
                <option value="TRABAJADORA">Trabajadores</option>
              </select>

              <button
                type="button"
                className="secondary-btn"
                onClick={cargarUsuarios}
                disabled={loadingList}
              >
                <RefreshCw size={16} className={loadingList ? 'spin' : ''} aria-hidden="true" />
                Actualizar
              </button>
            </div>
          </div>

          <div className="table-scroll">
            {loadingList ? (
              <div className="empty-state">Cargando usuarios...</div>
            ) : usuariosFiltrados.length === 0 ? (
              <div className="empty-state">
                {busqueda.trim() || filtroRol !== 'TODOS'
                  ? 'No se encontraron usuarios que coincidan con el filtro.'
                  : 'Aún no hay usuarios registrados.'}
              </div>
            ) : (
              <table className="usuarios-table">
                <thead>
                  <tr>
                    <th>Código</th>
                    <th>Personal</th>
                    <th>Rol</th>
                    <th>Estado</th>
                    <th>Registro</th>
                    <th className="th-actions">Acciones</th>
                  </tr>
                </thead>
                <tbody>
                  {usuariosPaginados.map((user) => {
                    const protegido = esCuentaProtegida(user);
                    const ocupado = processingActionId === user.idUsuario;

                    return (
                      <tr key={user.idUsuario}>
                        <td>
                          <code className="code-pill">{user.codigoUsuario}</code>
                        </td>
                        <td>
                          <div className="person-cell">
                            <span className="person-name">
                              {user.nombres} {user.apellidos}
                            </span>
                            {!protegido && (
                              <button
                                type="button"
                                className="icon-edit-btn"
                                onClick={() => abrirModalEdicion(user)}
                                title={`Editar nombres y apellidos de ${user.codigoUsuario}`}
                                aria-label={`Editar datos personales de ${user.nombres} ${user.apellidos}`}
                              >
                                <Pencil size={13} aria-hidden="true" />
                              </button>
                            )}
                          </div>
                        </td>
                        <td>
                          <span
                            className={`role-badge ${
                              user.rol === 'ADMINISTRADORA' ? 'role-admin' : 'role-worker'
                            }`}
                          >
                            {formatearRol(user.rol)}
                          </span>
                        </td>
                        <td>
                          <span className={`status-dot ${user.activo ? 'is-active' : 'is-inactive'}`}>
                            {user.activo ? 'Activo' : 'Inactivo'}
                          </span>
                        </td>
                        <td className="date-cell">{formatearFechaHoraCorta(user.fechaCreacion)}</td>
                        <td className="actions-cell">
                          {protegido ? (
                            <span className="session-badge">
                              <LogIn size={14} aria-hidden="true" />
                              Sesión actual
                            </span>
                          ) : (
                            <div className="actions-group">
                              <button
                                type="button"
                                className="action-btn action-edit"
                                onClick={() => abrirModalEdicion(user)}
                                disabled={ocupado}
                              >
                                <Pencil size={14} aria-hidden="true" />
                                Editar
                              </button>
                              {user.activo ? (
                                <button
                                  type="button"
                                  className="action-btn action-delete"
                                  onClick={() => setConfirmDeleteUser(user)}
                                  disabled={ocupado}
                                >
                                  <Trash2 size={14} aria-hidden="true" />
                                  Eliminar
                                </button>
                              ) : (
                                <button
                                  type="button"
                                  className="action-btn action-activate"
                                  onClick={() => handleActivar(user)}
                                  disabled={ocupado}
                                >
                                  <Power size={14} aria-hidden="true" />
                                  Activar
                                </button>
                              )}
                            </div>
                          )}
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            )}
          </div>

          {!loadingList && usuariosFiltrados.length > 0 && (
            <div className="pagination-footer">
              <span className="pagination-summary">
                Mostrando {rangoInicio}–{rangoFin} de {usuariosFiltrados.length} cuentas
              </span>
              <div className="pagination-controls" aria-label="Paginación de usuarios">
                <button
                  type="button"
                  className="page-btn"
                  disabled={safePage <= 1}
                  onClick={() => setCurrentPage((p) => Math.max(1, p - 1))}
                >
                  Anterior
                </button>
                {Array.from({ length: totalPages }, (_, idx) => idx + 1).map((pageNum) => (
                  <button
                    key={pageNum}
                    type="button"
                    className={`page-btn page-num ${pageNum === safePage ? 'is-current' : ''}`}
                    onClick={() => setCurrentPage(pageNum)}
                    aria-current={pageNum === safePage ? 'page' : undefined}
                  >
                    {pageNum}
                  </button>
                ))}
                <button
                  type="button"
                  className="page-btn"
                  disabled={safePage >= totalPages}
                  onClick={() => setCurrentPage((p) => Math.min(totalPages, p + 1))}
                >
                  Siguiente
                </button>
              </div>
            </div>
          )}
        </section>
      ) : (
        <section className="panel-card panel-card--form" aria-labelledby="titulo-registro">
          <div className="panel-heading">
            <UserPlus size={22} aria-hidden="true" />
            <div>
              <h2 id="titulo-registro">Nueva Cuenta de Trabajador</h2>
              <p>Complete los datos para habilitar un acceso de mostrador con contraseña cifrada.</p>
            </div>
          </div>

          <form className="usuario-form" onSubmit={handleSubmit} noValidate>
            <div className="form-row-two">
              <div className="form-field">
                <label htmlFor="codigoUsuario">Código de usuario *</label>
                <input
                  id="codigoUsuario"
                  name="codigoUsuario"
                  type="text"
                  maxLength={30}
                  autoComplete="off"
                  placeholder="Ej. trab.lucia"
                  value={form.codigoUsuario}
                  onChange={handleChange}
                  aria-invalid={Boolean(fieldErrors.codigoUsuario)}
                />
                {fieldErrors.codigoUsuario && (
                  <span className="field-error">{fieldErrors.codigoUsuario}</span>
                )}
              </div>

              <div className="form-field">
                <label htmlFor="password">Contraseña temporal *</label>
                <div className="password-input-wrap">
                  <input
                    id="password"
                    name="password"
                    type={showPassword ? 'text' : 'password'}
                    maxLength={100}
                    autoComplete="new-password"
                    placeholder="Mínimo 6 caracteres"
                    value={form.password}
                    onChange={handleChange}
                    aria-invalid={Boolean(fieldErrors.password)}
                  />
                  <button
                    type="button"
                    className="toggle-password-btn"
                    onClick={() => setShowPassword((prev) => !prev)}
                    aria-label={showPassword ? 'Ocultar contraseña' : 'Mostrar contraseña'}
                  >
                    {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                  </button>
                </div>
                {fieldErrors.password && <span className="field-error">{fieldErrors.password}</span>}
              </div>
            </div>

            <div className="form-row-two">
              <div className="form-field">
                <label htmlFor="nombres">Nombres *</label>
                <input
                  id="nombres"
                  name="nombres"
                  type="text"
                  maxLength={100}
                  placeholder="Ej. Lucía"
                  value={form.nombres}
                  onChange={handleChange}
                  aria-invalid={Boolean(fieldErrors.nombres)}
                />
                {fieldErrors.nombres && <span className="field-error">{fieldErrors.nombres}</span>}
              </div>

              <div className="form-field">
                <label htmlFor="apellidos">Apellidos *</label>
                <input
                  id="apellidos"
                  name="apellidos"
                  type="text"
                  maxLength={100}
                  placeholder="Ej. Quispe Ramos"
                  value={form.apellidos}
                  onChange={handleChange}
                  aria-invalid={Boolean(fieldErrors.apellidos)}
                />
                {fieldErrors.apellidos && (
                  <span className="field-error">{fieldErrors.apellidos}</span>
                )}
              </div>
            </div>

            <div className="form-field">
              <span className="fixed-role-label">Rol asignado</span>
              <div className="fixed-role-badge" aria-label="Rol fijo asignado">
                <ShieldCheck size={16} aria-hidden="true" />
                <span>TRABAJADOR — Atención en mostrador y venta</span>
              </div>
            </div>

            <div className="form-footer-actions">
              <button
                type="button"
                className="secondary-btn"
                onClick={() => setActiveTab('listado')}
                disabled={submitting}
              >
                Volver al listado
              </button>
              <button type="submit" className="primary-btn" disabled={submitting}>
                <UserPlus size={18} aria-hidden="true" />
                {submitting ? 'Registrando cuenta...' : 'Registrar Trabajador'}
              </button>
            </div>
          </form>
        </section>
      )}

      {editingUser && (
        <div className="modal-backdrop" role="presentation" onClick={cerrarModalEdicion}>
          <div
            className="modal-card"
            role="dialog"
            aria-modal="true"
            aria-labelledby="modal-edit-title"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="modal-header">
              <div>
                <h3 id="modal-edit-title">Editar Datos Personales</h3>
                <p>
                  Cuenta: <code className="code-pill">{editingUser.codigoUsuario}</code>
                </p>
              </div>
              <button
                type="button"
                className="modal-close-btn"
                onClick={cerrarModalEdicion}
                aria-label="Cerrar modal de edición"
              >
                <X size={18} />
              </button>
            </div>

            <form className="usuario-form" onSubmit={handleEditSubmit} noValidate>
              <div className="form-field">
                <label htmlFor="edit-nombres">Nombres *</label>
                <input
                  id="edit-nombres"
                  name="nombres"
                  type="text"
                  maxLength={100}
                  value={editForm.nombres}
                  onChange={handleEditChange}
                  aria-invalid={Boolean(editErrors.nombres)}
                />
                {editErrors.nombres && <span className="field-error">{editErrors.nombres}</span>}
              </div>

              <div className="form-field">
                <label htmlFor="edit-apellidos">Apellidos *</label>
                <input
                  id="edit-apellidos"
                  name="apellidos"
                  type="text"
                  maxLength={100}
                  value={editForm.apellidos}
                  onChange={handleEditChange}
                  aria-invalid={Boolean(editErrors.apellidos)}
                />
                {editErrors.apellidos && (
                  <span className="field-error">{editErrors.apellidos}</span>
                )}
              </div>

              <div className="modal-actions">
                <button
                  type="button"
                  className="secondary-btn"
                  onClick={cerrarModalEdicion}
                  disabled={savingEdit}
                >
                  Cancelar
                </button>
                <button type="submit" className="primary-btn" disabled={savingEdit}>
                  {savingEdit ? 'Guardando...' : 'Guardar cambios'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {confirmDeleteUser && (
        <div
          className="modal-backdrop"
          role="presentation"
          onClick={() => !processingActionId && setConfirmDeleteUser(null)}
        >
          <div
            className="modal-card"
            role="dialog"
            aria-modal="true"
            aria-labelledby="modal-delete-title"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="modal-header">
              <div>
                <h3 id="modal-delete-title">Confirmar eliminación</h3>
                <p>
                  Trabajador: <code className="code-pill">{confirmDeleteUser.codigoUsuario}</code>
                </p>
              </div>
              <button
                type="button"
                className="modal-close-btn"
                onClick={() => !processingActionId && setConfirmDeleteUser(null)}
                aria-label="Cerrar confirmación"
              >
                <X size={18} />
              </button>
            </div>

            <p className="confirm-copy">
              ¿Desea eliminar a{' '}
              <strong>
                {confirmDeleteUser.nombres} {confirmDeleteUser.apellidos}
              </strong>
              ? Si no tiene ventas registradas será eliminado definitivamente; si posee ventas,
              pasará a estado <strong>Inactivo</strong> para preservar los reportes históricos.
            </p>

            <div className="modal-actions">
              <button
                type="button"
                className="secondary-btn"
                onClick={() => setConfirmDeleteUser(null)}
                disabled={Boolean(processingActionId)}
              >
                Cancelar
              </button>
              <button
                type="button"
                className="action-btn action-delete action-btn-lg"
                onClick={confirmarEliminacion}
                disabled={Boolean(processingActionId)}
              >
                <Trash2 size={16} aria-hidden="true" />
                {processingActionId ? 'Procesando...' : 'Sí, eliminar'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
