
import { useNavigate } from "react-router-dom";

import {
  Landmark,
  LayoutDashboard,
  UserRound,
  ClipboardList,
  Users,
  Ticket,
  LogOut,
  Home,
  CreditCard
} from "lucide-react";

import NotificationBell from "./NotificationBell";

const menus = {
  CUSTOMER: [
    { href: "/customer/dashboard", label: "Overview", icon: LayoutDashboard },
    { href: "/customer/dashboard#profile", label: "My profile", icon: UserRound },
    { href: "/customer/dashboard#apply", label: "Apply for loan", icon: ClipboardList },
    { href: "/customer/dashboard#loans", label: "My loans", icon: CreditCard },
    { href: "/customer/dashboard#payments", label: "Payments", icon: CreditCard }
  ],

  AGENT: [
    { href: "/agent/dashboard", label: "Overview", icon: LayoutDashboard },
    { href: "/agent/dashboard#applications", label: "Assigned applications", icon: ClipboardList }
  ],

  ADMIN: [
    { href: "/admin/dashboard", label: "Overview", icon: LayoutDashboard },
    { href: "/admin/dashboard#applications", label: "Loan applications", icon: ClipboardList },
    { href: "/admin/dashboard#agents", label: "Agents", icon: Users },
    { href: "/admin/dashboard#invitations", label: "Agent invitations", icon: Ticket }
  ]
};

export default function DashboardLayout({
  children,
  title,
  subtitle
}) {
  const navigate = useNavigate();

  const role = localStorage.getItem("role") || "USER";
  const name = localStorage.getItem("name") || "FinBridge user";

  function logout() {
    localStorage.removeItem("token");
    localStorage.removeItem("role");
    localStorage.removeItem("name");
    localStorage.removeItem("email");

    navigate("/login", { replace: true });
  }

  return (
    <div className="dashboard-shell">

      {/* Sidebar */}
      <aside className="sidebar">

        <a href="/" className="sidebar-brand">
          <span className="brand-mark">
            <Landmark size={22} />
          </span>

          <span>FinBridge</span>
        </a>

        <div className="side-label">
          WORKSPACE
        </div>

        <nav className="side-menu">

          {(menus[role] || []).map(
            ({ href, label, icon: Icon }, index) => (
              <a
                key={label}
                className={
                  index === 0
                    ? "side-link active"
                    : "side-link"
                }
                href={href}
              >
                <Icon size={18} />
                {label}
              </a>
            )
          )}

        </nav>

        <div className="sidebar-bottom">

          <a className="side-link" href="/">
            <Home size={18} />
            Back to website
          </a>

          <button
            className="side-link side-logout"
            onClick={logout}
            type="button"
          >
            <LogOut size={18} />
            Sign out
          </button>

        </div>

      </aside>

      {/* Main Dashboard */}
      <main className="dashboard-main">

        {/* Topbar */}
        <header className="dashboard-topbar">

          <div className="topbar-heading">
            <p className="topbar-kicker">
              {role} PORTAL
            </p>

            <strong>{title}</strong>
          </div>

          <div className="topbar-actions">

            {/* Notifications */}
            <NotificationBell />

            {/* User Profile */}
            <div className="user-chip">

              <span className="avatar">
                {name.slice(0, 1).toUpperCase()}
              </span>

              <span className="user-info">
                <b>{name}</b>
                <small>{role.toLowerCase()}</small>
              </span>

            </div>

          </div>

        </header>

        {/* Dashboard Content */}
        <div className="dashboard-content">

          {subtitle && (
            <p className="page-subtitle">
              {subtitle}
            </p>
          )}

          {children}

        </div>

      </main>

    </div>
  );
}
