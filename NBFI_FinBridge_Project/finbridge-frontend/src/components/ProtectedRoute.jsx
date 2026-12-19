
import { Navigate, Outlet } from "react-router-dom";

export default function ProtectedRoute({ allowedRoles = [] }) {
  const token = localStorage.getItem("token");
  const role = localStorage.getItem("role");

  // Redirect unauthenticated users to their role-specific login.
  if (!token) {
    const loginRoutes = {
      CUSTOMER: "/login/customer",
      AGENT: "/login/agent",
      ADMIN: "/login/admin"
    };

    const loginPath =
      allowedRoles.length === 1
        ? loginRoutes[allowedRoles[0]]
        : "/";

    return <Navigate to={loginPath || "/"} replace />;
  }

  // Prevent users from accessing another role's dashboard.
  if (allowedRoles.length && !allowedRoles.includes(role)) {
    return <Navigate to="/unauthorized" replace />;
  }

  return <Outlet />;
}
