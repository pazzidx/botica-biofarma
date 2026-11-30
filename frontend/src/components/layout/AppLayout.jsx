import { useEffect, useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import {
  BarChart3,
  Bell,
  BellRing,
  Home,
  LogOut,
  Menu,
  PackagePlus,
  Pill,
  Receipt,
  Search,
  Shield,
  ShoppingCart,
  User,
  Users,
  X,
} from 'lucide-react';
import { obtenerAlertasInventario } from '../../api/inventarioApi';
import { useAuth } from '../../context/useAuth';
import { formatearRol } from '../../utils/roleUtils';
import logoBiofarma from '../../assets/logo-biofarma.png';
import './AppLayout.css';

export default function AppLayout() {
  const { usuario, rol, isAdmin, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [menuAbierto, setMenuAbierto] = useState(false);
  const [totalAlertas, setTotalAlertas] = useState(0);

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

  const handleLogout = async () => {
    await logout();
    navigate('/login', { replace: true });
  };

  const cerrarMenu = () => setMenuAbierto(false);

  const nombreCompleto = usuario
    ? `${usuario.nombres} ${usuario.apellidos}`
    : 'Usuario';

  return (
    <div className="layout-shell">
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
                  src={logoBiofarma}
                  alt="Logo Botica Biofarma"
                  className="brand-logo-img"
                />
              </div>
              <div className="nav-brand-text">
                <span className="brand-name">Botica Biofarma</span>
                <span className="brand-app">Sistema POS &amp; Inventario</span>
              </div>
            </div>
          </div>

          <div className="nav-user-section">
            <div className="user-profile-chip" title={`Usuario: ${usuario?.codigoUsuario || ''}`}>
              <div className="user-avatar" aria-hidden="true">
                <User size={16} />
              </div>
              <div className="user-info">
                <span className="user-name">{nombreCompleto}</span>
                <span className={`role-badge ${isAdmin ? 'role-admin' : 'role-trabajadora'}`}>
                  {isAdmin ? <Shield size={11} /> : null}
                  {formatearRol(rol)}
                </span>
              </div>
            </div>

            <button
              type="button"
              className="logout-btn"
              onClick={handleLogout}
              title="Cerrar sesión en el sistema"
              aria-label="Cerrar sesión"
            >
              <LogOut size={16} />
              <span className="logout-text">Cerrar sesión</span>
            </button>
          </div>
        </div>
      </header>

      <div className="layout-body">
        {menuAbierto && (
          <div
            className="sidebar-backdrop"
            onClick={cerrarMenu}
            aria-hidden="true"
          />
        )}

        <aside
          className={`layout-sidebar ${menuAbierto ? 'is-open' : ''}`}
          aria-label="Menú lateral de navegación"
        >
          <nav className="sidebar-nav" aria-label="Navegación principal">
            <NavLink
              to="/inicio"
              onClick={cerrarMenu}
              className={({ isActive }) => `sidebar-item ${isActive ? 'is-active' : ''}`}
            >
              <Home size={21} />
              <span>Inicio</span>
            </NavLink>

            <NavLink
              to="/ventas/nueva"
              onClick={cerrarMenu}
              className={({ isActive }) => `sidebar-item ${isActive ? 'is-active' : ''}`}
            >
              <ShoppingCart size={21} />
              <span>Punto de Venta</span>
            </NavLink>

            <NavLink
              to="/medicamentos/consulta"
              onClick={cerrarMenu}
              className={({ isActive }) => `sidebar-item ${isActive ? 'is-active' : ''}`}
            >
              <Search size={21} />
              <span>Consulta de Stock</span>
            </NavLink>

            <NavLink
              to="/ventas/historial"
              onClick={cerrarMenu}
              className={({ isActive }) => `sidebar-item ${isActive ? 'is-active' : ''}`}
            >
              <Receipt size={21} />
              <span>Historial de Ventas</span>
            </NavLink>

            <NavLink
              to="/ingresos"
              onClick={cerrarMenu}
              title="Ingresos de Mercadería"
              className={({ isActive }) => `sidebar-item ${isActive ? 'is-active' : ''}`}
            >
              <PackagePlus size={21} />
              <span>Ingresos de Mercadería</span>
            </NavLink>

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
                {totalAlertas > 0 ? <BellRing size={21} /> : <Bell size={21} />}
                {totalAlertas > 0 && (
                  <span
                    className="sidebar-alert-badge"
                    aria-label={`${totalAlertas} alertas activas`}
                  >
                    {totalAlertas > 99 ? '99+' : totalAlertas}
                  </span>
                )}
              </span>
              <span>Alertas</span>
            </NavLink>

            {isAdmin && (
              <>
                <div className="sidebar-divider" aria-hidden="true" />

                <NavLink
                  to="/usuarios"
                  onClick={cerrarMenu}
                  title="Gestión de Usuarios"
                  className={({ isActive }) => `sidebar-item ${isActive ? 'is-active' : ''}`}
                >
                  <Users size={21} />
                  <span>Gestión de Usuarios</span>
                </NavLink>

                <NavLink
                  to="/medicamentos"
                  end
                  onClick={cerrarMenu}
                  title="Catálogo de Medicamentos"
                  className={({ isActive }) => `sidebar-item ${isActive ? 'is-active' : ''}`}
                >
                  <Pill size={21} />
                  <span>Catálogo</span>
                </NavLink>

                <NavLink
                  to="/reportes/diario"
                  onClick={cerrarMenu}
                  className={({ isActive }) => `sidebar-item ${isActive ? 'is-active' : ''}`}
                >
                  <BarChart3 size={21} />
                  <span>Reporte Diario</span>
                </NavLink>
              </>
            )}
          </nav>
        </aside>

        <main className="layout-main">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
