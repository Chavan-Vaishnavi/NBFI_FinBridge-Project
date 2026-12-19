
import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { Landmark } from "lucide-react";

import api, { getErrorMessage } from "../api/api";

const initial = {
  name: "",
  email: "",
  password: "",
  phone: "",
  address: "",
  city: "",
  state: ""
};

export default function CustomerRegister() {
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
      await api.post("/api/auth/register", form);

      setSuccess(
        "Customer registration successful! Redirecting to Customer Login..."
      );

      setTimeout(() => {
        navigate("/login/customer", { replace: true });
      }, 1200);

    } catch (err) {
      setError(
        getErrorMessage(
          err,
          "Registration failed. Please check your details."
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
            CUSTOMER ONBOARDING
          </span>

          <h1>
            Start your journey with FinBridge.
          </h1>

          <p>
            Create your account to apply for loans,
            manage your bank details and track your
            application progress.
          </p>

        </div>

        <small>FinBridge · Customer Registration</small>

      </div>

      <section className="auth-panel">

        <form
          className="auth-card wide-card"
          onSubmit={submit}
        >

          <span className="eyebrow">
            CUSTOMER PORTAL
          </span>

          <h2>Create customer account</h2>

          <p className="muted">
            Fill in your personal details below.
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
                minLength="8"
                value={form.password}
                onChange={update}
                placeholder="Create a password"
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
              <label>City</label>

              <input
                name="city"
                value={form.city}
                onChange={update}
                placeholder="Enter your city"
                required
                disabled={loading}
              />
            </div>

            <div className="form-field full">
              <label>Address</label>

              <textarea
                name="address"
                value={form.address}
                onChange={update}
                rows="2"
                placeholder="Enter your full address"
                required
                disabled={loading}
              />
            </div>

            <div className="form-field full">
              <label>State</label>

              <input
                name="state"
                value={form.state}
                onChange={update}
                placeholder="Enter your state"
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
              ? "Creating account..."
              : "Create customer account"}
          </button>

          <p className="auth-switch">
            Already registered?{" "}
            <Link to="/login/customer">
              Customer Login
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
