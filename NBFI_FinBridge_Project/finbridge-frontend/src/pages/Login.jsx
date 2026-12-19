
import { useState } from "react";
import { Link, useNavigate, Navigate } from "react-router-dom";
import { Landmark, LockKeyhole, Mail } from "lucide-react";

import api, { getErrorMessage } from "../api/api";

export default function Login({ role }) {
  const navigate = useNavigate();

  const [form, setForm] = useState({
    email: "",
    password: ""
  });

  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const roleDetails = {
    CUSTOMER: {
      title: "Customer Login",
      description: "Access your loan applications and account.",
      dashboard: "/customer/dashboard",
      register: "/register/customer",
      registerText: "Create customer account",
      accountText: "Not registered as a customer?"
    },
    AGENT: {
      title: "Agent Login",
      description: "Access your assigned customer applications.",
      dashboard: "/agent/dashboard",
      register: "/register/agent",
      registerText: "Register as an agent",
      accountText: "Not registered as an agent?"
    },
    ADMIN: {
      title: "Admin Login",
      description: "Access the FinBridge administration portal.",
      dashboard: "/admin/dashboard",
      register: null,
      registerText: null,
      accountText: null
    }
  };

  const currentRole = roleDetails[role];

  function update(e) {
    setForm({
      ...form,
      [e.target.name]: e.target.value
    });

    setError("");
  }

  async function submit(e) {
    e.preventDefault();

    setError("");
    setLoading(true);

    try {
      const response = await api.post("/api/auth/login", {
        email: form.email.trim().toLowerCase(),
        password: form.password
      });

      const data = response.data;
      const actualRole = data.role?.toUpperCase();

      // Check whether the account belongs to the selected role.
      if (actualRole !== role) {
        setError(
          "This account belongs to a different role. Please use the correct login section."
        );
        return;
      }

      // Save authentication details after successful login.
      localStorage.setItem("token", data.token);
      localStorage.setItem("role", actualRole);
      localStorage.setItem("name", data.name || "FinBridge user");
      localStorage.setItem("email", data.email || form.email);

      navigate(currentRole.dashboard, { replace: true });

    } catch (err) {

      console.log("LOGIN ERROR:", err);
      console.log("LOGIN STATUS:", err.response?.status);
      console.log("LOGIN RESPONSE:", err.response?.data);

      const status = err.response?.status;

      const responseData = err.response?.data;

      const backendMessage = String(
        responseData?.message ||
        responseData?.detail ||
        responseData ||
        ""
      ).toLowerCase();

      // Account does not exist.
      if (
        status === 404 ||
        backendMessage.includes("account not registered") ||
        backendMessage.includes("user not found") ||
        backendMessage.includes("account not found") ||
        backendMessage.includes("email not registered")
      ) {

        setError(
          "User not registered. Please register first."
        );

      } else if (status === 401) {

        // Account exists but credentials are incorrect.
        setError(
          "Invalid email or password. Please try again."
        );

      } else if (status === 403) {

        // Forbidden response: do not incorrectly treat it as a missing account.
        setError(
          getErrorMessage(
            err,
            "Login request was forbidden. Please try again."
          )
        );

      } else {

        setError(
          getErrorMessage(
            err,
            "Login failed. Please try again."
          )
        );
      }

    } finally {
      setLoading(false);
    }
  }

  // Redirect if role is invalid.
  if (!currentRole) {
    return <Navigate to="/" replace />;
  }

  return (
    <main className="auth-page">

      <div className="auth-side">

        <Link className="brand brand-white" to="/">
          <span className="brand-icon">
            <Landmark />
          </span>
          FinBridge
        </Link>

        <div>
          <span className="eyebrow">WELCOME TO FINBRIDGE</span>

          <h1>
            Your loan workspace, all in one place.
          </h1>

          <p>
            Sign in to continue to your secure {role.toLowerCase()} portal.
          </p>
        </div>

        <small>FinBridge · Loan Management Portal</small>

      </div>

      <section className="auth-panel">

        <form className="auth-card" onSubmit={submit}>

          <span className="eyebrow">
            {role} ACCOUNT ACCESS
          </span>

          <h2>{currentRole.title}</h2>

          <p className="muted">
            {currentRole.description}
          </p>

          {error && (
            <div className="alert alert-error">

              {error}

              {role !== "ADMIN" &&
                error.toLowerCase().includes("not registered") && (
                  <div style={{ marginTop: "10px" }}>
                    <Link
                      to={currentRole.register}
                      className="text-link"
                    >
                      Register now
                    </Link>
                  </div>
                )}

            </div>
          )}

          <label>Email address</label>

          <div className="input-icon">
            <Mail size={18} />

            <input
              type="email"
              name="email"
              value={form.email}
              onChange={update}
              placeholder="you@example.com"
              required
            />
          </div>

          <label>Password</label>

          <div className="input-icon">
            <LockKeyhole size={18} />

            <input
              type="password"
              name="password"
              value={form.password}
              onChange={update}
              placeholder="Enter your password"
              required
            />
          </div>

          <button
            type="submit"
            className="btn btn-primary btn-full"
            disabled={loading}
          >
            {loading ? "Signing in..." : "Sign in"}
          </button>

          {currentRole.register && (
            <div className="auth-links">
              <span>
                {currentRole.accountText}{" "}
                <Link to={currentRole.register}>
                  {currentRole.registerText}
                </Link>
              </span>
            </div>
          )}

          <Link className="back-link" to="/">
            ← Back to home
          </Link>

        </form>

      </section>

    </main>
  );
}
