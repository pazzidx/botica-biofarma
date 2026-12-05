import { useMemo } from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowRight,
  Calendar,
  CheckCircle2,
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
import bannerPharmacyImg from '../../assets/dashboard-banner-pharmacy.png';
import illusUsersImg from '../../assets/dashboard-illus-users.png';
import illusBellImg from '../../assets/dashboard-illus-bell.png';
import illusPosImg from '../../assets/dashboard-illus-pos.png';
import pharmacyShelvesBg from '../../assets/login-pharmacy-shelves.jpg';
import './InicioPage.css';

function obtenerFechaLimaFormateada() {
  const texto = new Intl.DateTimeFormat('es-PE', {
    timeZone: 'America/Lima',
    dateStyle: 'full',
  }).format(new Date());
  return texto.charAt(0).toUpperCase() + texto.slice(1);
}

export default function InicioPage() {
  const { usuario, rol, isAdmin } = useAuth();
  const fechaHoy = useMemo(() => obtenerFechaLimaFormateada(), []);
  const primerNombre = usuario?.nombres?.trim() || 'Usuario';

  return (
    <div className="inicio-shell">
      <section className="inicio-hero-row" aria-label="Bienvenida y rol de sesión">
        <header className="inicio-welcome-banner">
          <div
            className="bf-banner-shelves"
            style={{ backgroundImage: `url(${pharmacyShelvesBg})` }}
            aria-hidden="true"
          />

          <svg
            className="bf-banner-curves"
            viewBox="0 0 920 180"
            preserveAspectRatio="none"
            aria-hidden="true"
          >
            <defs>
              <linearGradient id="bnRedTop" x1="0%" y1="0%" x2="100%" y2="100%">
                <stop offset="0%" stopColor="#E60026" />
                <stop offset="100%" stopColor="#A60020" />
              </linearGradient>
              <linearGradient id="bnRedBottom" x1="0%" y1="100%" x2="100%" y2="0%">
                <stop offset="0%" stopColor="#B80025" />
                <stop offset="60%" stopColor="#E60026" />
                <stop offset="100%" stopColor="#FF2E54" />
              </linearGradient>
            </defs>
            <path d="M0 0 L86 0 C54 24, 24 52, 0 86 Z" fill="url(#bnRedTop)" />
            <path
              d="M625 180 C745 154, 845 112, 920 52 L920 180 Z"
              fill="url(#bnRedBottom)"
            />
            <path
              d="M620 180 C742 152, 842 108, 920 47"
              fill="none"
              stroke="#FFDC00"
              strokeWidth="4"
              strokeLinecap="round"
            />
          </svg>

          <svg
            className="bf-banner-cross"
            viewBox="0 0 110 110"
            fill="none"
            aria-hidden="true"
          >
            <path
              d="M42 12 H68 C71 12 74 15 74 18 V36 H92 C95 36 98 39 98 42 V68 C98 71 95 74 92 74 H74 V92 C74 95 71 98 68 98 H42 C39 98 36 95 36 92 V74 H18 C15 74 12 71 12 68 V42 C12 39 15 36 18 36 H36 V18 C36 15 39 12 42 12 Z"
              fill="rgba(255,255,255,0.08)"
              stroke="rgba(255,255,255,0.28)"
              strokeWidth="2.2"
            />
          </svg>

          <div className="welcome-text-block">
            <span className="welcome-date">
              <Calendar size={14} strokeWidth={2.1} aria-hidden="true" />
              <span>{fechaHoy}</span>
            </span>
            <h1 className="welcome-title">
              ¡Bienvenido al sistema,{' '}
              <span className="welcome-name">{primerNombre}!</span>
            </h1>
            <p className="welcome-subtitle">
              Sistema Web Integral de Control de Inventario y Ventas — Botica Biofarma
            </p>
          </div>

          <img
            src={bannerPharmacyImg}
            alt=""
            aria-hidden="true"
            className="bf-banner-illustration"
          />
        </header>

        <div className="welcome-chip">
          <div className="welcome-chip-inner">
            <div className="chip-icon" aria-hidden="true">
              {isAdmin ? <Shield size={23} strokeWidth={2.1} /> : <UserCheck size={23} strokeWidth={2.1} />}
            </div>
            <div className="chip-meta">
              <span className="chip-label">Rol Asignado</span>
              <span className="chip-value">{rol}</span>
            </div>
          </div>
        </div>
      </section>

      <section className="inicio-cards-grid" aria-label="Módulos del sistema">
        {isAdmin ? (
          <>
            <div className="action-card is-active-module">
              <div className="card-header">
                <div className="card-icon is-primary">
                  <Users size={23} />
                </div>
                <span className="badge-ready">
                  <CheckCircle2 size={14} strokeWidth={2.4} aria-hidden="true" />
                  <span>Módulo Habilitado</span>
                </span>
              </div>
              <div className="card-body-row">
                <div className="card-copy">
                  <h2 className="card-title">Gestión de Usuarios</h2>
                  <p className="card-desc">
                    Registro de trabajadores y administradores, supervisión de cuentas,
                    estados de acceso y asignación de roles del sistema.
                  </p>
                </div>
                <img
                  src={illusUsersImg}
                  alt=""
                  aria-hidden="true"
                  className="card-illus card-illus--users"
                />
              </div>
              <Link to="/usuarios" className="card-action-btn">
                <span>Administrar usuarios</span>
                <ArrowRight size={16} />
              </Link>
            </div>

            <div className="action-card is-active-module">
              <div className="card-header">
                <div className="card-icon is-primary">
                  <Package size={23} />
                </div>
                <span className="badge-ready">
                  <CheckCircle2 size={14} strokeWidth={2.4} aria-hidden="true" />
                  <span>Módulo Habilitado</span>
                </span>
              </div>
              <div className="card-body-row">
                <div className="card-copy">
                  <h2 className="card-title">Alertas Preventivas</h2>
                  <p className="card-desc">
                    Monitoreo de medicamentos en stock mínimo y lotes vencidos o próximos a vencer
                    (30, 15 y 7 días).
                  </p>
                </div>
                <img
                  src={illusBellImg}
                  alt=""
                  aria-hidden="true"
                  className="card-illus card-illus--bell"
                />
              </div>
              <Link to="/alertas" className="card-action-btn">
                <span>Ver alertas de inventario</span>
                <ArrowRight size={16} />
              </Link>
            </div>

            <div className="action-card is-active-module">
              <div className="card-header">
                <div className="card-icon is-primary">
                  <ShoppingBag size={23} />
                </div>
                <span className="badge-ready">
                  <CheckCircle2 size={14} strokeWidth={2.4} aria-hidden="true" />
                  <span>Módulo Habilitado</span>
                </span>
              </div>
              <div className="card-body-row">
                <div className="card-copy">
                  <h2 className="card-title">Punto de Venta (POS)</h2>
                  <p className="card-desc">
                    Busque medicamentos y confirme ventas en mostrador.
                  </p>
                </div>
                <img
                  src={illusPosImg}
                  alt=""
                  aria-hidden="true"
                  className="card-illus card-illus--pos"
                />
              </div>
              <Link to="/ventas/nueva" className="card-action-btn">
                <span>Nueva venta</span>
                <ArrowRight size={16} />
              </Link>
            </div>

            <div className="action-card is-active-module">
              <div className="card-header">
                <div className="card-icon is-primary">
                  <TrendingUp size={23} />
                </div>
                <span className="badge-ready">
                  <CheckCircle2 size={14} strokeWidth={2.4} aria-hidden="true" />
                  <span>Módulo Habilitado</span>
                </span>
              </div>
              <div className="card-body-row">
                <div className="card-copy">
                  <h2 className="card-title">Reportes y Supervisión</h2>
                  <p className="card-desc">
                    Consolidado diario de ventas, recaudación por trabajador
                    y existencias vigentes de inventario al cierre.
                  </p>
                </div>
              </div>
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
                  <Clock size={23} />
                </div>
                <span className="badge-ready">
                  <CheckCircle2 size={14} strokeWidth={2.4} aria-hidden="true" />
                  <span>Atención en Mostrador</span>
                </span>
              </div>
              <div className="card-body-row">
                <div className="card-copy">
                  <h2 className="card-title">Turno de Atención Activo</h2>
                  <p className="card-desc">
                    Su cuenta está habilitada para registrar ventas y atender al público en
                    mostrador. La trazabilidad de sus operaciones se asociará automáticamente
                    a su código de usuario.
                  </p>
                </div>
              </div>
              <span className="card-note">
                Código de trabajador: <strong>{usuario?.codigoUsuario}</strong>
              </span>
            </div>

            <div className="action-card is-active-module">
              <div className="card-header">
                <div className="card-icon is-primary">
                  <Search size={23} />
                </div>
                <span className="badge-ready">
                  <CheckCircle2 size={14} strokeWidth={2.4} aria-hidden="true" />
                  <span>Módulo Habilitado</span>
                </span>
              </div>
              <div className="card-body-row">
                <div className="card-copy">
                  <h2 className="card-title">Consulta de Stock y Precios</h2>
                  <p className="card-desc">
                    Búsqueda rápida de medicamentos activos por código o nombre para verificar
                    disponibilidad y precio en tiempo real.
                  </p>
                </div>
                <img
                  src={illusBellImg}
                  alt=""
                  aria-hidden="true"
                  className="card-illus card-illus--bell"
                />
              </div>
              <Link to="/medicamentos/consulta" className="card-action-btn">
                <span>Consultar medicamentos</span>
                <ArrowRight size={16} />
              </Link>
            </div>

            <div className="action-card is-active-module">
              <div className="card-header">
                <div className="card-icon is-primary">
                  <ShoppingBag size={23} />
                </div>
                <span className="badge-ready">
                  <CheckCircle2 size={14} strokeWidth={2.4} aria-hidden="true" />
                  <span>Módulo Habilitado</span>
                </span>
              </div>
              <div className="card-body-row">
                <div className="card-copy">
                  <h2 className="card-title">Registro de Ventas</h2>
                  <p className="card-desc">
                    Busque medicamentos y confirme ventas en mostrador.
                  </p>
                </div>
                <img
                  src={illusPosImg}
                  alt=""
                  aria-hidden="true"
                  className="card-illus card-illus--pos"
                />
              </div>
              <Link to="/ventas/nueva" className="card-action-btn">
                <span>Nueva venta</span>
                <ArrowRight size={16} />
              </Link>
            </div>

            <div className="action-card is-active-module">
              <div className="card-header">
                <div className="card-icon is-primary">
                  <Receipt size={23} />
                </div>
                <span className="badge-ready">
                  <CheckCircle2 size={14} strokeWidth={2.4} aria-hidden="true" />
                  <span>Módulo Habilitado</span>
                </span>
              </div>
              <div className="card-body-row">
                <div className="card-copy">
                  <h2 className="card-title">Recetas Médicas Retenidas</h2>
                  <p className="card-desc">
                    Constancia obligatoria de código y observación física al vender medicamentos bajo
                    prescripción médica.
                  </p>
                </div>
              </div>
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
