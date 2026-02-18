import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { getStoredToken } from '../api/auth';

export default function ProtectedRoute() {
  const location = useLocation();
  const token = getStoredToken();
  if (!token) {
    return <Navigate to="/login" state={{ from: location }} replace />;
  }
  return <Outlet />;
}
