import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  AlertCircle,
  Eye,
  EyeOff,
  Loader2,
  Lock,
  LogIn,
  User,
} from 'lucide-react';
import { useAuth } from '../../context/useAuth';
import logoBiofarma from '../../assets/logo-biofarma-transparent.png';
import logoBiofarmaNavidad from '../../assets/logo-biofarma-navidad.png';
import pharmacyShelvesBg from '../../assets/login-pharmacy-shelves.jpg';
import './LoginPage.css';

function InventoryFeatureIcon() {
  return (
    <svg className="bf-feature-svg" viewBox="0 0 36 36" fill="none" aria-hidden="true">
      <path
        d="M18 4.5L30 11.2V24.8L18 31.5L6 24.8V11.2L18 4.5Z"
        stroke="#FFFFFF"
        strokeWidth="2.1"
        strokeLinejoin="round"
      />
      <path d="M6.4 11.4L18 18L29.6 11.4" stroke="#FFFFFF" strokeWidth="2.1" strokeLinejoin="round" />
      <path d="M18 18V31.2" stroke="#FFFFFF" strokeWidth="2.1" strokeLinecap="round" />
      <path d="M12.2 7.8L23.8 14.4" stroke="#FFDC00" strokeWidth="2.2" strokeLinecap="round" />
      <circle cx="24" cy="22.5" r="2.2" fill="#FFDC00" />
    </svg>
  );
}

function SalesFeatureIcon() {
  return (
    <svg className="bf-feature-svg" viewBox="0 0 38 36" fill="none" aria-hidden="true">
      <path d="M2.5 14H8" stroke="#FFFFFF" strokeWidth="2" strokeLinecap="round" opacity="0.85" />
      <path d="M4.5 19H9" stroke="#FFDC00" strokeWidth="2" strokeLinecap="round" />
      <path
        d="M8.5 8.5H12.5L15.6 22.8H29.8L32.8 12.2H14"
        stroke="#FFFFFF"
        strokeWidth="2.1"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path d="M17.5 16.5H28.5" stroke="#FFDC00" strokeWidth="2" strokeLinecap="round" />
      <circle cx="17.8" cy="28" r="2.2" fill="#FFDC00" />
      <circle cx="27.8" cy="28" r="2.2" fill="#FFDC00" />
    </svg>
  );
}

function SecurityFeatureIcon() {
  return (
    <svg className="bf-feature-svg" viewBox="0 0 36 36" fill="none" aria-hidden="true">
      <path
        d="M18 4.2L29.2 8.8V17.4C29.2 24.4 24.4 29.8 18 32C11.6 29.8 6.8 24.4 6.8 17.4V8.8L18 4.2Z"
        stroke="#FFFFFF"
        strokeWidth="2.1"
        strokeLinejoin="round"
      />
      <path
        d="M13 18.2L16.5 21.7L23.4 14.4"
        stroke="#FFDC00"
        strokeWidth="2.4"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}

export default function LoginPage() {
  const { login, isAuthenticated } = useAuth();
  const navigate = useNavigate();

  const [codigoUsuario, setCodigoUsuario] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [fieldErrors, setFieldErrors] = useState({});
  const [submitting, setSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');

  // Si ya se encuentra autenticado, redirigir directamente al panel principal (/inicio)
  useEffect(() => {
    if (isAuthenticated) {
      navigate('/inicio', { replace: true });
    }
  }, [isAuthenticated, navigate]);

  const validarFormulario = () => {
    const errors = {};
    const codigo = codigoUsuario.trim();

    if (!codigo) {
      errors.codigoUsuario = 'El código de usuario es obligatorio.';
    }

    if (!password) {
      errors.password = 'La contraseña es obligatoria.';
    }

    return errors;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setErrorMessage('');

    if (submitting) return;

    const errors = validarFormulario();
    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      return;
    }

    setFieldErrors({});
    setSubmitting(true);

    try {
      await login({
        codigoUsuario: codigoUsuario.trim(),
        password,
      });

      navigate('/inicio', { replace: true });
    } catch (error) {
      setErrorMessage(
        error.message || 'Error al iniciar sesión. Verifique sus credenciales.'
      );
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="bf-login-page">
      {/* Fondo continuo corporativo con transición orgánica y curvas */}
      <div className="bf-login-backdrop" aria-hidden="true">
        <div
          className="bf-shelves-layer"
          style={{ backgroundImage: `url(${pharmacyShelvesBg})` }}
        />

        {/* Curvas corporativas izquierda (roja superior + roja/amarilla inferior + transición suave) */}
        <svg
          className="bf-bg-curves-svg"
          viewBox="0 0 1440 900"
          preserveAspectRatio="none"
        >
          <defs>
            <linearGradient id="bfRedTop" x1="0%" y1="0%" x2="100%" y2="100%">
              <stop offset="0%" stopColor="#E60026" />
              <stop offset="65%" stopColor="#CC0024" />
              <stop offset="100%" stopColor="#940020" />
            </linearGradient>
            <linearGradient id="bfRedBottom" x1="0%" y1="100%" x2="100%" y2="0%">
              <stop offset="0%" stopColor="#B80025" />
              <stop offset="48%" stopColor="#E60026" />
              <stop offset="82%" stopColor="#EC4563" stopOpacity="0.88" />
              <stop offset="100%" stopColor="#F59BAE" stopOpacity="0.18" />
            </linearGradient>
            <linearGradient id="bfYellowEdge" x1="0%" y1="100%" x2="100%" y2="0%">
              <stop offset="0%" stopColor="#FFDC00" />
              <stop offset="68%" stopColor="#FFE447" />
              <stop offset="92%" stopColor="#FFEC82" stopOpacity="0.65" />
              <stop offset="100%" stopColor="#FFDC00" stopOpacity="0" />
            </linearGradient>
            <linearGradient id="bfRightWhite" x1="0%" y1="0%" x2="100%" y2="100%">
              <stop offset="0%" stopColor="#F5F6FC" />
              <stop offset="50%" stopColor="#FAFBFD" />
              <stop offset="100%" stopColor="#FFFFFF" />
            </linearGradient>
            <linearGradient id="bfSoftWave" x1="0%" y1="0%" x2="100%" y2="100%">
              <stop offset="0%" stopColor="#DDE2F7" stopOpacity="0.58" />
              <stop offset="100%" stopColor="#F2F4FC" stopOpacity="0.12" />
            </linearGradient>
            <filter id="bfCloudBlur" x="-25%" y="-25%" width="150%" height="150%">
              <feGaussianBlur stdDeviation="68" />
            </filter>
          </defs>

          {/* Transición atmosférica 100% difuminada sin líneas duras (idéntica a la referencia) */}
          <path
            d="M735 -120 L1560 -120 L1560 1020 L620 1020 C710 860, 775 700, 780 460 C785 245, 760 80, 735 -120 Z"
            fill="#BDC3EB"
            fillOpacity="0.72"
            filter="url(#bfCloudBlur)"
          />
          <path
            d="M800 -100 L1560 -100 L1560 1000 L665 1000 C745 845, 815 685, 825 460 C832 255, 815 95, 800 -100 Z"
            fill="url(#bfRightWhite)"
            filter="url(#bfCloudBlur)"
          />

          {/* Zona blanca limpia a la derecha de la curva roja inferior */}
          <path
            d="M910 0 L1440 0 L1440 900 L678 900 C748 790, 825 685, 910 565 Z"
            fill="#FFFFFF"
            fillOpacity="0.82"
            filter="url(#bfCloudBlur)"
          />

          {/* Ondas sutiles lavanda en el panel derecho */}
          <path
            d="M1135 0 C1210 115, 1315 180, 1440 160 L1440 0 Z"
            fill="url(#bfSoftWave)"
          />
          <path
            d="M1440 500 C1305 595, 1195 725, 1145 900 L1440 900 Z"
            fill="url(#bfSoftWave)"
          />
          <path
            d="M895 900 C1050 825, 1235 795, 1440 830 L1440 900 Z"
            fill="#E6EAF9"
            fillOpacity="0.52"
          />

          {/* Curva roja dinámica superior izquierda */}
          <path
            d="M0 0 L280 0 C172 68, 76 146, 0 248 Z"
            fill="url(#bfRedTop)"
          />
          <path
            d="M0 0 L212 0 C128 54, 60 120, 0 196 Z"
            fill="#E60026"
            fillOpacity="0.45"
          />

          {/* Curva roja inferior amplia que se funde detrás de la esquina inferior izquierda de la tarjeta */}
          <path
            d="M270 900 C490 865, 695 780, 895 618 C832 745, 760 835, 682 900 Z"
            fill="url(#bfRedBottom)"
          />

          {/* Línea amarilla delgada siguiendo la curva inferior */}
          <path
            d="M265 900 C488 862, 692 776, 892 615"
            fill="none"
            stroke="url(#bfYellowEdge)"
            strokeWidth="4.8"
            strokeLinecap="round"
          />
        </svg>

        {/* Patrón molecular hexagonal y mortero farmacéutico (zona superior derecha del panel índigo) */}
        <svg
          className="bf-molecular-svg"
          viewBox="0 0 360 320"
          fill="none"
        >
          <g stroke="rgba(255,255,255,0.2)" strokeWidth="1.3">
            <polygon points="100,45 152,75 152,135 100,165 48,135 48,75" />
            <polygon points="204,45 256,75 256,135 204,165 152,135 152,75" />
            <polygon points="152,135 204,165 204,225 152,255 100,225 100,165" />
            <polygon points="256,135 308,165 308,225 256,255 204,225 204,165" />
            <line x1="100" y1="45" x2="100" y2="12" />
            <line x1="256" y1="75" x2="296" y2="52" />
            <line x1="100" y1="225" x2="62" y2="248" />
          </g>
          <g fill="rgba(255,255,255,0.34)">
            <circle cx="100" cy="45" r="3" />
            <circle cx="152" cy="75" r="3" />
            <circle cx="256" cy="75" r="3.5" />
            <circle cx="152" cy="135" r="3" />
            <circle cx="204" cy="165" r="3" />
            <circle cx="100" cy="165" r="2.8" />
            <circle cx="204" cy="225" r="3" />
            <circle cx="152" cy="255" r="3" />
          </g>
          {/* Mortero farmacéutico discreto dentro del hexágono izquierdo */}
          <g transform="translate(76, 82)" fill="rgba(255,255,255,0.22)">
            <path d="M32 2L38 6L28 19H21L32 2Z" />
            <path d="M6 21H42C42 32 34 40 24 40C14 40 6 32 6 21Z" />
            <rect x="13" y="42" width="22" height="4" rx="2" />
            <path d="M22 25H26V29H30V33H26V37H22V33H18V29H22V25Z" fill="rgba(36,28,66,0.55)" />
          </g>
        </svg>

        {/* Cruz farmacéutica translúcida con bordes redondeados en la zona inferior izquierda */}
        <svg className="bf-bottom-cross-svg" viewBox="0 0 140 140" fill="none">
          <path
            d="M54 14 H86 C90.4 14 94 17.6 94 22 V46 H118 C122.4 46 126 49.6 126 54 V86 C126 90.4 122.4 94 118 94 H94 V118 C94 122.4 90.4 126 86 126 H54 C49.6 126 46 122.4 46 118 V94 H22 C17.6 94 14 90.4 14 86 V54 C14 49.6 17.6 46 22 46 H46 V22 C46 17.6 49.6 14 54 14 Z"
            fill="rgba(255,255,255,0.16)"
            stroke="rgba(255,255,255,0.46)"
            strokeWidth="2.8"
            strokeLinejoin="round"
          />
        </svg>
      </div>

      {/* Contenido principal en dos paneles */}
      <div className="bf-login-layout">
        {/* PANEL CORPORATIVO IZQUIERDO (~55%) */}
        <section className="bf-brand-panel" aria-label="Identidad corporativa Botica Biofarma">
          <div className="bf-brand-content">
            <div className="bf-hero-logo-block">
              <img
                src={logoBiofarmaNavidad}
                alt="Logotipo oficial de Botica Biofarma"
                className="bf-hero-logo-img"
              />
              <div className="bf-hero-brand-wordmark">
                <span className="bf-wordmark-light">BOTICA</span>{' '}
                <span className="bf-wordmark-bold">BIOFARMA</span>
              </div>
              <span className="bf-hero-yellow-bar" aria-hidden="true" />
            </div>

            <div className="bf-hero-copy">
              <h1 className="bf-hero-title">
                <span className="bf-hero-title-white">Tu botica,</span>
                <span className="bf-hero-title-yellow">todo bajo control</span>
              </h1>
              <p className="bf-hero-subtitle">
                Gestiona tu inventario, ventas y operaciones
                <br />
                de forma segura, eficiente y confiable.
              </p>
            </div>

            <div className="bf-feature-grid" aria-label="Capacidades del sistema">
              <div className="bf-feature-card bf-feature-card--1">
                <InventoryFeatureIcon />
                <span className="bf-feature-text">
                  Inventario{' '}
                  <br />
                  en tiempo real
                </span>
              </div>

              <div className="bf-feature-card bf-feature-card--2">
                <SalesFeatureIcon />
                <span className="bf-feature-text">
                  Ventas{' '}
                  <br />
                  rápidas
                </span>
              </div>

              <div className="bf-feature-card bf-feature-card--3">
                <SecurityFeatureIcon />
                <span className="bf-feature-text">
                  Control{' '}
                  <br />
                  seguro
                </span>
              </div>
            </div>
          </div>
        </section>

        {/* PANEL DERECHO DE AUTENTICACIÓN (~45%) */}
        <main className="bf-auth-panel">
          <div className="bf-login-card" role="region" aria-label="Inicio de sesión">
            <header className="bf-card-header">
              <div className="bf-card-logo-box">
                <img
                  src={logoBiofarma}
                  alt="Botica Biofarma"
                  className="bf-card-logo-img"
                />
              </div>
              <span className="bf-card-brand-label">BOTICA BIOFARMA</span>
              <h2 className="bf-card-title">¡Bienvenido!</h2>
              <p className="bf-card-subtitle">
                Ingresa tus credenciales para acceder al
                <br />
                sistema de inventario y ventas.
              </p>
            </header>

            {errorMessage && (
              <div className="bf-login-alert is-error" role="alert">
                <AlertCircle size={19} className="bf-alert-icon" aria-hidden="true" />
                <span>{errorMessage}</span>
              </div>
            )}

            <form onSubmit={handleSubmit} className="bf-login-form" noValidate>
              <div className="bf-form-field">
                <label htmlFor="codigoUsuario" className="bf-field-label">
                  <User size={18} strokeWidth={1.9} className="bf-label-icon" aria-hidden="true" />
                  <span>Código de Usuario</span>
                </label>
                <div className="bf-input-wrapper">
                  <input
                    id="codigoUsuario"
                    name="codigoUsuario"
                    type="text"
                    autoComplete="username"
                    autoCapitalize="none"
                    spellCheck="false"
                    placeholder="Ej. admin o c_mendoza"
                    value={codigoUsuario}
                    disabled={submitting}
                    onChange={(e) => {
                      setCodigoUsuario(e.target.value);
                      if (fieldErrors.codigoUsuario) {
                        setFieldErrors((prev) => ({ ...prev, codigoUsuario: null }));
                      }
                    }}
                    className={fieldErrors.codigoUsuario ? 'bf-input is-error' : 'bf-input'}
                    aria-invalid={Boolean(fieldErrors.codigoUsuario)}
                    aria-describedby={
                      fieldErrors.codigoUsuario ? 'codigoUsuario-error' : undefined
                    }
                  />
                </div>
                {fieldErrors.codigoUsuario && (
                  <span id="codigoUsuario-error" className="bf-error-text" role="alert">
                    {fieldErrors.codigoUsuario}
                  </span>
                )}
              </div>

              <div className="bf-form-field">
                <label htmlFor="password" className="bf-field-label">
                  <Lock size={18} strokeWidth={1.9} className="bf-label-icon" aria-hidden="true" />
                  <span>Contraseña</span>
                </label>
                <div className="bf-input-wrapper">
                  <input
                    id="password"
                    name="password"
                    type={showPassword ? 'text' : 'password'}
                    autoComplete="current-password"
                    placeholder="••••••••"
                    value={password}
                    disabled={submitting}
                    onChange={(e) => {
                      setPassword(e.target.value);
                      if (fieldErrors.password) {
                        setFieldErrors((prev) => ({ ...prev, password: null }));
                      }
                    }}
                    className={
                      fieldErrors.password
                        ? 'bf-input bf-input-password is-error'
                        : 'bf-input bf-input-password'
                    }
                    aria-invalid={Boolean(fieldErrors.password)}
                    aria-describedby={fieldErrors.password ? 'password-error' : undefined}
                  />
                  <button
                    type="button"
                    className="bf-toggle-password-btn"
                    onClick={() => setShowPassword((prev) => !prev)}
                    aria-label={showPassword ? 'Ocultar contraseña' : 'Ver contraseña'}
                    disabled={submitting}
                    tabIndex={0}
                  >
                    {showPassword ? <EyeOff size={19} /> : <Eye size={19} />}
                  </button>
                </div>
                {fieldErrors.password && (
                  <span id="password-error" className="bf-error-text" role="alert">
                    {fieldErrors.password}
                  </span>
                )}
              </div>

              <button
                type="submit"
                className="bf-submit-btn"
                disabled={submitting}
              >
                <span className="bf-submit-btn-content">
                  {submitting ? (
                    <>
                      <Loader2 size={20} className="bf-spinner" aria-hidden="true" />
                      <span className="bf-submit-divider" aria-hidden="true" />
                      <span>Iniciando sesión...</span>
                    </>
                  ) : (
                    <>
                      <LogIn size={20} strokeWidth={2.2} aria-hidden="true" />
                      <span className="bf-submit-divider" aria-hidden="true" />
                      <span>Iniciar sesión</span>
                    </>
                  )}
                </span>

                {/* Curva roja + línea amarilla decorativa en la esquina inferior derecha */}
                <svg
                  className="bf-submit-accent-svg"
                  viewBox="0 0 130 62"
                  preserveAspectRatio="none"
                  aria-hidden="true"
                >
                  <path
                    d="M26 62 C68 57, 102 42, 130 18 L130 62 Z"
                    fill="#C90024"
                  />
                  <path
                    d="M24 62 C66 57, 100 40, 130 15"
                    fill="none"
                    stroke="#FFDC00"
                    strokeWidth="3"
                    strokeLinecap="round"
                  />
                </svg>
              </button>
            </form>
          </div>
        </main>
      </div>
    </div>
  );
}
