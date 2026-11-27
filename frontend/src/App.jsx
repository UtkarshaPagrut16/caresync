import { Navigate, Route, Routes } from 'react-router-dom';
import ProtectedRoute from './components/ProtectedRoute.jsx';
import AppLayout from './layouts/AppLayout.jsx';
import LoginPage from './pages/LoginPage.jsx';
import RegisterPage from './pages/RegisterPage.jsx';
import DashboardPage from './pages/DashboardPage.jsx';
import PatientsPage from './pages/PatientsPage.jsx';
import PatientFormPage from './pages/PatientFormPage.jsx';
import PatientDetailsPage from './pages/PatientDetailsPage.jsx';
import DoctorsPage from './pages/DoctorsPage.jsx';
import DoctorFormPage from './pages/DoctorFormPage.jsx';
import DoctorDetailsPage from './pages/DoctorDetailsPage.jsx';
import AppointmentsPage from './pages/AppointmentsPage.jsx';
import BookAppointmentPage from './pages/BookAppointmentPage.jsx';
import AvailabilityPage from './pages/AvailabilityPage.jsx';
import MedicalRecordsPage from './pages/MedicalRecordsPage.jsx';
import UserManagementPage from './pages/UserManagementPage.jsx';
import ProfilePage from './pages/ProfilePage.jsx';
import SystemStatusPage from './pages/SystemStatusPage.jsx';
import NotFoundPage from './pages/NotFoundPage.jsx';

const ALL = ['ADMIN', 'RECEPTIONIST', 'DOCTOR'];
const FRONT_DESK = ['ADMIN', 'RECEPTIONIST'];

export default function App() {
  return (
    <Routes>
      {/* Public pages */}
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />
      <Route path="/system-status" element={<SystemStatusPage />} />

      {/* Pages inside the sidebar layout; all require login */}
      <Route
        element={
          <ProtectedRoute roles={ALL}>
            <AppLayout />
          </ProtectedRoute>
        }
      >
        <Route path="/" element={<Navigate to="/dashboard" replace />} />
        <Route path="/dashboard" element={<DashboardPage />} />

        <Route path="/patients" element={<PatientsPage />} />
        <Route path="/patients/new" element={<ProtectedRoute roles={FRONT_DESK}><PatientFormPage /></ProtectedRoute>} />
        <Route path="/patients/:id" element={<PatientDetailsPage />} />
        <Route path="/patients/:id/edit" element={<ProtectedRoute roles={FRONT_DESK}><PatientFormPage /></ProtectedRoute>} />

        <Route path="/doctors" element={<DoctorsPage />} />
        <Route path="/doctors/new" element={<ProtectedRoute roles={['ADMIN']}><DoctorFormPage /></ProtectedRoute>} />
        <Route path="/doctors/:id" element={<DoctorDetailsPage />} />
        <Route path="/doctors/:id/edit" element={<ProtectedRoute roles={['ADMIN']}><DoctorFormPage /></ProtectedRoute>} />

        <Route path="/appointments" element={<AppointmentsPage />} />
        <Route path="/appointments/book" element={<ProtectedRoute roles={FRONT_DESK}><BookAppointmentPage /></ProtectedRoute>} />
        <Route path="/appointments/:id/reschedule" element={<ProtectedRoute roles={FRONT_DESK}><BookAppointmentPage /></ProtectedRoute>} />

        <Route path="/availability" element={<AvailabilityPage />} />
        <Route path="/medical-records" element={<ProtectedRoute roles={['ADMIN', 'DOCTOR']}><MedicalRecordsPage /></ProtectedRoute>} />
        <Route path="/users" element={<ProtectedRoute roles={['ADMIN']}><UserManagementPage /></ProtectedRoute>} />
        <Route path="/profile" element={<ProfilePage />} />
      </Route>

      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  );
}
