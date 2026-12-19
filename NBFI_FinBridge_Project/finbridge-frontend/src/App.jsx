
import { Routes, Route, Navigate } from "react-router-dom";

import Home from "./pages/Home";
import Login from "./pages/Login";
import CustomerRegister from "./pages/CustomerRegister";
import AgentRegister from "./pages/AgentRegister";

import CustomerDashboard from "./pages/customer/CustomerDashboard";
import AgentDashboard from "./pages/agent/AgentDashboard";
import AdminDashboard from "./pages/admin/AdminDashboard";

import ProtectedRoute from "./components/ProtectedRoute";

export default function App() {
  return (
    <Routes>
      {/* Home */}
      <Route path="/" element={<Home />} />

      {/* Separate Login Sections */}
      <Route
        path="/login/customer"
        element={<Login role="CUSTOMER" />}
      />

      <Route
        path="/login/agent"
        element={<Login role="AGENT" />}
      />

      <Route
        path="/login/admin"
        element={<Login role="ADMIN" />}
      />

      {/* Registration */}
      <Route
        path="/register/customer"
        element={<CustomerRegister />}
      />

      <Route
        path="/register/agent"
        element={<AgentRegister />}
      />

      {/* Customer Dashboard */}
      <Route element={<ProtectedRoute allowedRoles={["CUSTOMER"]} />}>
        <Route
          path="/customer/dashboard"
          element={<CustomerDashboard />}
        />
      </Route>

      {/* Agent Dashboard */}
      <Route element={<ProtectedRoute allowedRoles={["AGENT"]} />}>
        <Route
          path="/agent/dashboard"
          element={<AgentDashboard />}
        />
      </Route>

      {/* Admin Dashboard */}
      <Route element={<ProtectedRoute allowedRoles={["ADMIN"]} />}>
        <Route
          path="/admin/dashboard"
          element={<AdminDashboard />}
        />
      </Route>

      {/* Unauthorized */}
      <Route
        path="/unauthorized"
        element={
          <main className="center-page">
            <section className="auth-card">
              <h2>Access denied</h2>
              <p>You do not have permission to view this page.</p>
              <a className="btn btn-primary" href="/">
                Go to home
              </a>
            </section>
          </main>
        }
      />

      {/* Invalid URL */}
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
