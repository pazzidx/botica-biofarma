import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import ProtectedRoute from './components/ProtectedRoute';
import AppLayout from './components/layout/AppLayout';
import LoginPage from './pages/auth/LoginPage';
import InicioPage from './pages/dashboard/InicioPage';
import UsuariosPage from './pages/auth/UsuariosPage';
import CatalogoMedicamentosPage from './pages/inventario/CatalogoMedicamentosPage';
import ConsultaStockPage from './pages/inventario/ConsultaStockPage';
import IngresosMercaderiaPage from './pages/inventario/IngresosMercaderiaPage';
import AlertasInventarioPage from './pages/inventario/AlertasInventarioPage';
import HistorialVentasPage from './pages/ventas/HistorialVentasPage';
import PuntoVentaPage from './pages/ventas/PuntoVentaPage';
import ReporteDiarioPage from './pages/reportes/ReporteDiarioPage';
import AccesoDenegadoPage from './pages/error/AccesoDenegadoPage';

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          {/* Ruta pública de inicio de sesión */}
          <Route path="/login" element={<LoginPage />} />

          {/* Rutas autenticadas bajo el layout principal */}
          <Route
            element={
              <ProtectedRoute>
                <AppLayout />
              </ProtectedRoute>
            }
          >
            {/* Inicio disponible para cualquier usuario autenticado */}
            <Route path="/inicio" element={<InicioPage />} />
            <Route
              path="/ventas/nueva"
              element={
                <ProtectedRoute allowedRoles={['ADMINISTRADORA', 'TRABAJADORA']}>
                  <PuntoVentaPage />
                </ProtectedRoute>
              }
            />

            {/* Historial de ventas con restricción por trabajadora entre turnos (HU-03) */}
            <Route
              path="/ventas/historial"
              element={
                <ProtectedRoute allowedRoles={['ADMINISTRADORA', 'TRABAJADORA']}>
                  <HistorialVentasPage />
                </ProtectedRoute>
              }
            />

            {/* Gestión de usuarios exclusiva para ADMINISTRADORA */}
            <Route
              path="/usuarios"
              element={
                <ProtectedRoute allowedRoles={['ADMINISTRADORA']}>
                  <UsuariosPage />
                </ProtectedRoute>
              }
            />

            {/* Consulta de disponibilidad y stock para atención en mostrador (HU-05) */}
            <Route
              path="/medicamentos/consulta"
              element={
                <ProtectedRoute allowedRoles={['ADMINISTRADORA', 'TRABAJADORA']}>
                  <ConsultaStockPage />
                </ProtectedRoute>
              }
            />

            {/* Catálogo de medicamentos exclusivo para ADMINISTRADORA (HU-04) */}
            <Route
              path="/medicamentos"
              element={
                <ProtectedRoute allowedRoles={['ADMINISTRADORA']}>
                  <CatalogoMedicamentosPage />
                </ProtectedRoute>
              }
            />

            {/* Registro de ingresos de mercadería para ADMINISTRADORA y TRABAJADORA (HU-06) */}
            <Route
              path="/ingresos"
              element={
                <ProtectedRoute allowedRoles={['ADMINISTRADORA', 'TRABAJADORA']}>
                  <IngresosMercaderiaPage />
                </ProtectedRoute>
              }
            />

            {/* Panel de alertas preventivas de stock mínimo y vencimientos (HU-07) */}
            <Route
              path="/alertas"
              element={
                <ProtectedRoute allowedRoles={['ADMINISTRADORA', 'TRABAJADORA']}>
                  <AlertasInventarioPage />
                </ProtectedRoute>
              }
            />

            {/* Reporte diario consolidado exclusivo para ADMINISTRADORA (HU-12) */}
            <Route
              path="/reportes/diario"
              element={
                <ProtectedRoute allowedRoles={['ADMINISTRADORA']}>
                  <ReporteDiarioPage />
                </ProtectedRoute>
              }
            />

            {/* Vista amigable de acceso denegado (HTTP 403) */}
            <Route path="/acceso-denegado" element={<AccesoDenegadoPage />} />
          </Route>

          {/* Redirecciones automáticas por defecto */}
          <Route path="/" element={<Navigate to="/inicio" replace />} />
          <Route path="*" element={<Navigate to="/inicio" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
