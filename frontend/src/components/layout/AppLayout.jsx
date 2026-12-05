import { useEffect, useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import {
  BarChart3,
  Bell,
  BellRing,
  Crown,
  Home,
  LogOut,
  Menu,
  PackagePlus,
  PanelLeftClose,
  PanelLeftOpen,
  Receipt,
  Search,
  ShoppingCart,
  Tag,
  UserCheck,
  Users,
  X,
} from 'lucide-react';
import { obtenerAlertasInventario } from '../../api/inventarioApi';
import { useAuth } from '../../context/useAuth';
import { formatearRol } from '../../utils/roleUtils';
import logoBiofarmaNavidad from '../../assets/logo-biofarma-navidad.png';
import './AppLayout.css';

export default function AppLayout() {
  const { usuario, rol, isAdmin, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [menuAbierto, setMenuAbierto] = useState(false);
  const [sidebarColapsado, setSidebarColapsado] = useState(false);
  const [totalAlertas, setTotalAlertas] = useState(0);
  const [confirmLogoutOpen, setConfirmLogoutOpen] = useState(false);
  const [cerrandoSesion, setCerrandoSesion] = useState(false);

  useEffect(() => {
    let active = true;
    obtenerAlertasInventario()
      .then((data) => {
        if (active) {
          setTotalAlertas(Number(data?.totalAlertas) || 0);
        }
      })
      .catch(() => {
        // Silencioso para no bloquear la navegación si falla el conteo preventivo.
      });
    return () => {
      active = false;
    };
  }, [location.pathname]);

  useEffect(() => {
    if (!confirmLogoutOpen) return undefined;
    const handleKeyDown = (event) => {
      if (event.key === 'Escape' && !cerrandoSesion) {
        setConfirmLogoutOpen(false);
      }
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [confirmLogoutOpen, cerrandoSesion]);

  const handleConfirmLogout = async () => {
    if (cerrandoSesion) return;
    setCerrandoSesion(true);
    try {
      await logout();
      setConfirmLogoutOpen(false);
      navigate('/login', { replace: true });
    } finally {
      setCerrandoSesion(false);
    }
  };

  const cerrarMenu = () => setMenuAbierto(false);

  const nombreCompleto = usuario
    ? `${usuario.nombres} ${usuario.apellidos}`.trim()
    : 'Usuario';

  return (
    <div className="layout-shell">
      <div className="layout-navbar-sticky">
        <header className="layout-navbar">
        <div className="nav-container">
          <div className="nav-left-group">
            <button
              type="button"
              className="sidebar-toggle-btn"
              onClick={() => setMenuAbierto((prev) => !prev)}
              aria-label={menuAbierto ? 'Cerrar menú lateral' : 'Abrir menú lateral'}
              aria-expanded={menuAbierto}
            >
              {menuAbierto ? <X size={20} /> : <Menu size={20} />}
            </button>

            <div className="nav-brand-section">
              <div className="nav-brand-badge">
                <img
                  src={logoBiofarmaNavidad}
                  alt="Logo Botica Biofarma"
                  className="brand-logo-img"
                />
              </div>
              <div className="nav-brand-text">
                <span className="brand-name">Botica Biofarma</span>
                <span className="brand-app">SISTEMA POS &amp; INVENTARIO</span>
              </div>
            </div>
          </div>

          <div className="nav-user-section">
            <div className="user-profile-chip" title={`Usuario: ${usuario?.codigoUsuario || ''}`}>
              <div className="user-info">
                <span className="user-name">{nombreCompleto}</span>
                <span className={`role-badge ${isAdmin ? 'role-admin' : 'role-trabajadora'}`}>
                  {isAdmin ? (
                    <Crown size={11} strokeWidth={2.3} aria-hidden="true" />
                  ) : (
                    <UserCheck size={11} strokeWidth={2.3} aria-hidden="true" />
                  )}
                  <span>{formatearRol(rol)}</span>
                </span>
              </div>
            </div>

            <span className="nav-user-divider" aria-hidden="true" />

            <button
              type="button"
              className="logout-btn"
              onClick={() => setConfirmLogoutOpen(true)}
              title="Cerrar sesión en el sistema"
              aria-label="Cerrar sesión"
            >
              <LogOut size={16} strokeWidth={2.1} />
              <span className="logout-text">Cerrar sesión</span>
            </button>
          </div>
        </div>
        </header>
      </div>

      <div className="layout-body">
        {menuAbierto && (
          <div
            className="sidebar-backdrop"
            onClick={cerrarMenu}
            aria-hidden="true"
          />
        )}

        <aside
          className={`layout-sidebar ${menuAbierto ? 'is-open' : ''} ${
            sidebarColapsado ? 'is-collapsed' : ''
          }`}
          aria-label="Menú lateral de navegación"
        >
          <nav className="sidebar-nav" aria-label="Navegación principal">
            <div className="sidebar-group">
              <span className="sidebar-group-label">Operaciones</span>

              <NavLink
                to="/inicio"
                onClick={cerrarMenu}
                title="Inicio"
                className={({ isActive }) => `sidebar-item ${isActive ? 'is-active' : ''}`}
              >
                <span className="sidebar-icon-wrap">
                  <Home size={19} strokeWidth={1.9} />
                </span>
                <span className="sidebar-item-label">Inicio</span>
              </NavLink>

              <NavLink
                to="/ventas/nueva"
                onClick={cerrarMenu}
                title="Punto de Venta"
                className={({ isActive }) => `sidebar-item ${isActive ? 'is-active' : ''}`}
              >
                <span className="sidebar-icon-wrap">
                  <ShoppingCart size={19} strokeWidth={1.9} />
                </span>
                <span className="sidebar-item-label">Punto de Venta</span>
              </NavLink>

              <NavLink
                to="/medicamentos/consulta"
                onClick={cerrarMenu}
                title="Consulta de Stock"
                className={({ isActive }) => `sidebar-item ${isActive ? 'is-active' : ''}`}
              >
                <span className="sidebar-icon-wrap">
                  <Search size={19} strokeWidth={1.9} />
                </span>
                <span className="sidebar-item-label">Consulta de Stock</span>
              </NavLink>

              <NavLink
                to="/ventas/historial"
                onClick={cerrarMenu}
                title="Historial de Ventas"
                className={({ isActive }) => `sidebar-item ${isActive ? 'is-active' : ''}`}
              >
                <span className="sidebar-icon-wrap">
                  <Receipt size={19} strokeWidth={1.9} />
                </span>
                <span className="sidebar-item-label">Historial de Ventas</span>
              </NavLink>

              <NavLink
                to="/ingresos"
                onClick={cerrarMenu}
                title="Ingresos de Mercadería"
                className={({ isActive }) => `sidebar-item ${isActive ? 'is-active' : ''}`}
              >
                <span className="sidebar-icon-wrap">
                  <PackagePlus size={19} strokeWidth={1.9} />
                </span>
                <span className="sidebar-item-label">Ingresos de Mercadería</span>
              </NavLink>
            </div>

            <div className="sidebar-divider" aria-hidden="true" />

            <div className="sidebar-group">
              <span className="sidebar-group-label">Control de inventario</span>

              <NavLink
                to="/alertas"
                onClick={cerrarMenu}
                title={
                  totalAlertas > 0
                    ? `Alertas (${totalAlertas} activas por stock o vencimiento)`
                    : 'Alertas'
                }
                className={({ isActive }) => `sidebar-item ${isActive ? 'is-active' : ''}`}
              >
                <span className="sidebar-icon-wrap">
                  {totalAlertas > 0 ? (
                    <BellRing size={19} strokeWidth={1.9} />
                  ) : (
                    <Bell size={19} strokeWidth={1.9} />
                  )}
                  {totalAlertas > 0 && (
                    <span
                      className="sidebar-alert-badge"
                      aria-label={`${totalAlertas} alertas activas`}
                    >
                      {totalAlertas > 99 ? '99+' : totalAlertas}
                    </span>
                  )}
                </span>
                <span className="sidebar-item-label">Alertas</span>
              </NavLink>

              {isAdmin && (
                <NavLink
                  to="/medicamentos"
                  end
                  onClick={cerrarMenu}
                  title="Catálogos"
                  className={({ isActive }) => `sidebar-item ${isActive ? 'is-active' : ''}`}
                >
                  <span className="sidebar-icon-wrap">
                    <Tag size={19} strokeWidth={1.9} />
                  </span>
                  <span className="sidebar-item-label">Catálogos</span>
                </NavLink>
              )}
            </div>

            {isAdmin && (
              <>
                <div className="sidebar-divider" aria-hidden="true" />

                <div className="sidebar-group">
                  <span className="sidebar-group-label">Administración</span>

                  <NavLink
                    to="/usuarios"
                    onClick={cerrarMenu}
                    title="Gestión de Usuarios"
                    className={({ isActive }) => `sidebar-item ${isActive ? 'is-active' : ''}`}
                  >
                    <span className="sidebar-icon-wrap">
                      <Users size={19} strokeWidth={1.9} />
                    </span>
                    <span className="sidebar-item-label">Gestión de Usuarios</span>
                  </NavLink>

                  <NavLink
                    to="/reportes/diario"
                    onClick={cerrarMenu}
                    title="Reportes y Supervisión"
                    className={({ isActive }) => `sidebar-item ${isActive ? 'is-active' : ''}`}
                  >
                    <span className="sidebar-icon-wrap">
                      <BarChart3 size={19} strokeWidth={1.9} />
                    </span>
                    <span className="sidebar-item-label">Reportes y Supervisión</span>
                  </NavLink>
                </div>
              </>
            )}
          </nav>

          <button
            type="button"
            className="sidebar-collapse-btn"
            onClick={() => setSidebarColapsado((prev) => !prev)}
            title={sidebarColapsado ? 'Expandir menú lateral' : 'Colapsar menú lateral'}
            aria-label={sidebarColapsado ? 'Expandir menú lateral' : 'Colapsar menú lateral'}
          >
            {sidebarColapsado ? <PanelLeftOpen size={17} /> : <PanelLeftClose size={17} />}
          </button>

          {/* Curvas corporativas inferiores roja y amarilla (identidad del login) */}
          <svg
            className="sidebar-bottom-curves"
            viewBox="0 0 230 120"
            preserveAspectRatio="none"
            aria-hidden="true"
          >
            <defs>
              <linearGradient id="sbRedCurve" x1="0%" y1="100%" x2="100%" y2="0%">
                <stop offset="0%" stopColor="#B80025" />
                <stop offset="55%" stopColor="#E60026" />
                <stop offset="100%" stopColor="#FF3355" stopOpacity="0.9" />
              </linearGradient>
              <linearGradient id="sbYellowLine" x1="0%" y1="100%" x2="100%" y2="0%">
                <stop offset="0%" stopColor="#FFDC00" />
                <stop offset="85%" stopColor="#FFE95C" />
                <stop offset="100%" stopColor="#FFDC00" stopOpacity="0.2" />
              </linearGradient>
            </defs>
            <path d="M0 120 C75 102, 165 72, 230 16 L230 120 Z" fill="url(#sbRedCurve)" />
            <path
              d="M0 116 C75 98, 165 68, 230 12"
              fill="none"
              stroke="url(#sbYellowLine)"
              strokeWidth="4"
              strokeLinecap="round"
            />
          </svg>
        </aside>

        <main className="layout-main">
          <Outlet />
        </main>
      </div>

      {confirmLogoutOpen && (
        <div
          className="logout-modal-backdrop"
          role="presentation"
          onClick={() => !cerrandoSesion && setConfirmLogoutOpen(false)}
        >
          <div
            className="logout-modal-card"
            role="dialog"
            aria-modal="true"
            aria-labelledby="modal-logout-title"
            onClick={(e) => e.stopPropagation()}
          >
            <svg
              className="logout-modal-corner"
              viewBox="0 0 140 54"
              preserveAspectRatio="none"
              aria-hidden="true"
            >
              <path d="M0 10 C42 28, 92 42, 138 54 L0 54 Z" fill="#1d2353" />
              <path d="M0 16 C40 32, 88 45, 132 54" fill="none" stroke="#FFDC00" strokeWidth="4" strokeLinecap="round" />
              <path d="M0 22 C36 37, 82 47, 124 54 L0 54 Z" fill="#E60026" />
            </svg>

            <div className="logout-modal-topbar">
              <div className="logout-modal-brand">
                <img
                  src={logoBiofarmaNavidad}
                  alt=""
                  aria-hidden="true"
                  className="logout-modal-logo"
                />
                <div className="logout-modal-brand-text">
                  <strong>Botica Biofarma</strong>
                  <span>SISTEMA POS &amp; INVENTARIO</span>
                </div>
              </div>
              <button
                type="button"
                className="logout-modal-close"
                onClick={() => !cerrandoSesion && setConfirmLogoutOpen(false)}
                disabled={cerrandoSesion}
                aria-label="Cancelar cierre de sesión"
              >
                <X size={17} />
              </button>
            </div>

            <div className="logout-modal-header">
              <div className="logout-modal-icon" aria-hidden="true">
                <LogOut size={22} strokeWidth={2} />
              </div>
              <div className="logout-modal-title-copy">
                <h3 id="modal-logout-title">Confirmar cierre de sesión</h3>
                <p>{nombreCompleto}</p>
              </div>
            </div>

            <p className="logout-modal-copy">
              ¿Está seguro de que desea cerrar su sesión actual en <strong>Botica Biofarma</strong>?
              Tendrá que iniciar sesión nuevamente para acceder al sistema.
            </p>

            <div className="logout-modal-actions">
              <button
                type="button"
                className="logout-modal-btn-cancel"
                onClick={() => setConfirmLogoutOpen(false)}
                disabled={cerrandoSesion}
              >
                <X size={15} aria-hidden="true" />
                Cancelar
              </button>
              <button
                type="button"
                className="logout-modal-btn-confirm"
                onClick={handleConfirmLogout}
                disabled={cerrandoSesion}
              >
                <LogOut size={15} aria-hidden="true" />
                {cerrandoSesion ? 'Cerrando sesión...' : 'Sí, cerrar sesión'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
