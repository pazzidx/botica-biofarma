import { Link } from 'react-router-dom';
import {
  ArrowRight,
  Clock,
  Package,
  Receipt,
  Search,
  Shield,
  ShoppingBag,
  TrendingUp,
  UserCheck,
  Users,
} from 'lucide-react';
import { useAuth } from '../../context/useAuth';
import './InicioPage.css';

const FECHA_HOY = new Intl.DateTimeFormat('es-PE', {
  dateStyle: 'full',
}).format(new Date());

export default function InicioPage() {
  const { usuario, rol, isAdmin } = useAuth();

  return (
    <div className="inicio-shell">
      <header className="inicio-welcome-banner">
        <div className="welcome-text-block">
          <span className="welcome-date">{FECHA_HOY}</span>
          <h1 className="welcome-title">
            ¡Bienvenido al sistema, {usuario?.nombres || 'Usuario'}!
          </h1>
          <p className="welcome-subtitle">
            Sistema Web Integral de Control de Inventario y Ventas — Botica Biofarma
          </p>
        </div>

        <div className="welcome-chip">
          <div className="chip-icon">
            {isAdmin ? <Shield size={20} /> : <UserCheck size={20} />}
          </div>
          <div className="chip-meta">
            <span className="chip-label">Rol Asignado</span>
            <span className="chip-value">{rol}</span>
          </div>
        </div>
      </header>

      <section className="inicio-cards-grid">
        {isAdmin ? (
          <>
            <div className="action-card is-active-module">
              <div className="card-header">
                <div className="card-icon is-primary">
                  <Users size={24} />
                </div>
                <span className="badge-ready">Módulo Habilitado</span>
              </div>
              <h2 className="card-title">Gestión de Usuarios</h2>
              <p className="card-desc">
                Registro de trabajadores y administradores, supervisión de cuentas,
                estados de acceso y asignación de roles del sistema.
              </p>
              <Link to="/usuarios" className="card-action-btn">
                <span>Administrar usuarios</span>
                <ArrowRight size={16} />
              </Link>
            </div>

            <div className="action-card is-active-module">
              <div className="card-header">
                <div className="card-icon is-primary">
                  <Package size={24} />
                </div>
                <span className="badge-ready">Módulo Habilitado</span>
              </div>
              <h2 className="card-title">Alertas Preventivas</h2>
              <p className="card-desc">
                Monitoreo de medicamentos en stock mínimo y lotes vencidos o próximos a vencer
                (30, 15 y 7 días).
              </p>
              <Link to="/alertas" className="card-action-btn">
                <span>Ver alertas de inventario</span>
                <ArrowRight size={16} />
              </Link>
            </div>

            <div className="action-card is-active-module">
              <div className="card-header">
                <div className="card-icon is-primary">
                  <ShoppingBag size={24} />
                </div>
                <span className="badge-ready">Módulo habilitado</span>
              </div>
              <h2 className="card-title">Punto de Venta (POS)</h2>
              <p className="card-desc">Busque medicamentos y confirme ventas en mostrador.</p>
              <Link to="/ventas/nueva" className="card-action-btn">Nueva venta</Link>
            </div>

            <div className="action-card is-active-module">
              <div className="card-header">
                <div className="card-icon is-primary">
                  <TrendingUp size={24} />
                </div>
                <span className="badge-ready">Módulo Habilitado</span>
              </div>
              <h2 className="card-title">Reportes y Supervisión</h2>
              <p className="card-desc">
                Consolidado diario de ventas, recaudación por trabajador
                y existencias vigentes de inventario al cierre.
              </p>
              <Link to="/reportes/diario" className="card-action-btn">
                <span>Ver reporte diario</span>
                <ArrowRight size={16} />
              </Link>
            </div>
          </>
        ) : (
          <>
            <div className="action-card is-info-card">
              <div className="card-header">
                <div className="card-icon is-primary">
                  <Clock size={24} />
                </div>
                <span className="badge-ready">Atención en Mostrador</span>
              </div>
              <h2 className="card-title">Turno de Atención Activo</h2>
              <p className="card-desc">
                Su cuenta está habilitada para registrar ventas y atender al público en
                mostrador. La trazabilidad de sus operaciones se asociará automáticamente
                a su código de usuario.
              </p>
              <span className="card-note">
                Código de trabajador: <strong>{usuario?.codigoUsuario}</strong>
              </span>
            </div>

            <div className="action-card is-active-module">
              <div className="card-header">
                <div className="card-icon is-primary">
                  <Search size={24} />
                </div>
                <span className="badge-ready">Módulo Habilitado</span>
              </div>
              <h2 className="card-title">Consulta de Stock y Precios</h2>
              <p className="card-desc">
                Búsqueda rápida de medicamentos activos por código o nombre para verificar
                disponibilidad y precio en tiempo real.
              </p>
              <Link to="/medicamentos/consulta" className="card-action-btn">
                <span>Consultar medicamentos</span>
                <ArrowRight size={16} />
              </Link>
            </div>

            <div className="action-card is-active-module">
              <div className="card-header">
                <div className="card-icon is-primary">
                  <ShoppingBag size={24} />
                </div>
                <span className="badge-ready">Módulo habilitado</span>
              </div>
              <h2 className="card-title">Registro de Ventas</h2>
              <p className="card-desc">Busque medicamentos y confirme ventas en mostrador.</p>
              <Link to="/ventas/nueva" className="card-action-btn">Nueva venta</Link>
            </div>

            <div className="action-card is-active-module">
              <div className="card-header">
                <div className="card-icon is-primary">
                  <Receipt size={24} />
                </div>
                <span className="badge-ready">Módulo Habilitado</span>
              </div>
              <h2 className="card-title">Recetas Médicas Retenidas</h2>
              <p className="card-desc">
                Constancia obligatoria de código y observación física al vender medicamentos bajo
                prescripción médica.
              </p>
              <Link to="/ventas/nueva" className="card-action-btn">
                <span>Registrar venta con receta</span>
                <ArrowRight size={16} />
              </Link>
            </div>
          </>
        )}
      </section>
    </div>
  );
}
