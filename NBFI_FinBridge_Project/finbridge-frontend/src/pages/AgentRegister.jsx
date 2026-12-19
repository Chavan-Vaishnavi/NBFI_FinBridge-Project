
import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { Landmark, ShieldCheck, KeyRound, UserRound } from "lucide-react";

import api, { getErrorMessage } from "../api/api";

const initial = {
  name: "",
  email: "",
  password: "",
  phone: "",
  employeeId: "",
  branch: "",
  invitationCode: ""
};

export default function AgentRegister() {
  const [form, setForm] = useState(initial);

  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [loading, setLoading] = useState(false);

  const navigate = useNavigate();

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
    setSuccess("");
    setLoading(true);

    try {
      await api.post("/api/auth/agent/register", form);

      setSuccess(
        "Agent registration successful! Redirecting to Agent Login..."
      );

      setTimeout(() => {
        navigate("/login/agent", { replace: true });
      }, 1200);

    } catch (err) {
      setError(
        getErrorMessage(
          err,
          "Registration failed. Please verify your Employee ID and invitation code."
        )
      );
    } finally {
      setLoading(false);
    }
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

          <span className="eyebrow">
            AGENT ONBOARDING
          </span>

          <h1>
            Be part of the loan review process.
          </h1>

          <p>
            Join FinBridge as an authorized loan agent.
            Registration is available only with an
            invitation provided by the administrator.
          </p>

        </div>

        <small>FinBridge · Agent Registration</small>

      </div>

      <section className="auth-panel">

        <form
          className="auth-card wide-card"
          onSubmit={submit}
        >

          <span className="eyebrow">
            AGENT PORTAL
          </span>

          <h2>Create agent account</h2>

          <p className="muted">
            Enter your personal and employee details.
          </p>

          {error && (
            <div className="alert alert-error">
              {error}
            </div>
          )}

          {success && (
            <div className="alert alert-success">
              {success}
            </div>
          )}

          <div className="alert alert-info">
            <ShieldCheck size={18} />

            <span>
              Agent registration requires an Employee ID
              and Invitation Code provided by the Admin.
            </span>
          </div>

          <div className="form-grid">

            <div className="form-field full">
              <label>Full name</label>

              <input
                name="name"
                value={form.name}
                onChange={update}
                placeholder="Enter your full name"
                required
                disabled={loading}
              />
            </div>

            <div className="form-field">
              <label>Email address</label>

              <input
                type="email"
                name="email"
                value={form.email}
                onChange={update}
                placeholder="you@example.com"
                required
                disabled={loading}
              />
            </div>

            <div className="form-field">
              <label>Password (minimum 8 characters)</label>

              <input
                type="password"
                name="password"
                value={form.password}
                onChange={update}
                placeholder="Create a password"
                minLength="8"
                required
                disabled={loading}
              />
            </div>

            <div className="form-field">
              <label>Phone</label>

              <input
                type="tel"
                name="phone"
                value={form.phone}
                onChange={update}
                placeholder="Enter phone number"
                required
                disabled={loading}
              />
            </div>

            <div className="form-field">
              <label>Branch</label>

              <input
                name="branch"
                value={form.branch}
                onChange={update}
                placeholder="Enter assigned branch"
                required
                disabled={loading}
              />
            </div>

            <div className="form-field">
              <label>Admin-provided Employee ID</label>

              <input
                name="employeeId"
                value={form.employeeId}
                onChange={update}
                placeholder="Enter Employee ID"
                required
                disabled={loading}
              />
            </div>

            <div className="form-field">
              <label>Admin-provided Invitation Code</label>

              <input
                name="invitationCode"
                value={form.invitationCode}
                onChange={update}
                placeholder="Enter Invitation Code"
                required
                disabled={loading}
              />
            </div>

          </div>

          <button
            type="submit"
            className="btn btn-primary btn-full"
            disabled={loading}
          >
            {loading
              ? "Verifying and creating account..."
              : "Register as agent"}
          </button>

          <p className="auth-switch">
            Already registered?{" "}
            <Link to="/login/agent">
              Agent Login
            </Link>
          </p>

          <Link className="back-link" to="/">
            ← Back to home
          </Link>

        </form>

      </section>

    </main>
  );
}
