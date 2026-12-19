
import { Link } from "react-router-dom";

import {
  ArrowRight,
  Landmark,
  ShieldCheck,
  Users,
  UserRound,
  Building2,
  FileCheck2,
  Clock3,
  Wallet,
  CheckCircle2,
  Mail,
  Phone,
  MapPin
} from "lucide-react";

const teamImage =
  "https://images.unsplash.com/photo-1521737711867-e3b97375f902?auto=format&fit=crop&w=1400&q=85";

export default function Home() {
  return (
    <div className="landing-page">

      {/* NAVBAR */}
      <header className="landing-nav">

        <a className="brand" href="#home">
          <span className="brand-icon">
            <Landmark size={22} />
          </span>
          FinBridge
        </a>

        <nav className="landing-links">
          <a href="#home">Home</a>
          <a href="#about">About us</a>
          <a href="#services">Services</a>
          <a href="#contact">Contact</a>
        </nav>

        <Link className="nav-login" to="/login/customer">
          Login <ArrowRight size={16} />
        </Link>

      </header>

      {/* HERO SECTION */}
      <section className="hero section-wrap" id="home">

        <div className="hero-copy">

          <span className="eyebrow">
            <ShieldCheck size={15} />
            SIMPLE LOAN MANAGEMENT
          </span>

          <h1>
            A clearer path to your
            <span> financial goals.</span>
          </h1>

          <p>
            Apply for a loan, follow application progress and stay
            connected with your loan team through one organised portal.
          </p>

          <div className="hero-actions">

            <a className="btn btn-primary" href="#portals">
              Explore portals <ArrowRight size={17} />
            </a>

            <a className="btn btn-light" href="#about">
              Discover FinBridge
            </a>

          </div>

          <div className="hero-points">
            <span>
              <CheckCircle2 size={16} />
              Easy application tracking
            </span>

            <span>
              <CheckCircle2 size={16} />
              Role-based access
            </span>
          </div>

        </div>

        <div className="hero-visual">

          <img
            src={teamImage}
            alt="A team collaborating in a modern office"
          />

          <div className="image-caption">

            <span className="caption-icon">
              <Users size={20} />
            </span>

            <span>
              <b>One connected workspace</b>
              <small>Customers · Agents · Administrators</small>
            </span>

          </div>

        </div>

      </section>

      {/* PROCESS STRIP */}
      <section className="trust-strip">

        <div><b>01</b><span>Apply online</span></div>
        <div><b>02</b><span>Track progress</span></div>
        <div><b>03</b><span>Stay informed</span></div>
        <div><b>04</b><span>Manage records</span></div>

      </section>

      {/* ROLE SELECTION */}
      <section className="section-block section-wrap" id="portals">

        <div className="section-heading">

          <span className="eyebrow">GET STARTED</span>

          <h2>Choose your FinBridge portal</h2>

          <p>Select the portal that matches your role to continue.</p>

        </div>

        <div className="role-grid">

          {/* CUSTOMER */}
          <article className="role-card">

            <div className="role-icon customer-icon">
              <UserRound size={24} />
            </div>

            <h3>Customer</h3>

            <p>
              Create an account, submit a loan application and view
              your loan status and payment records.
            </p>

            <ul>
              <li>Customer registration</li>
              <li>Loan application tracking</li>
              <li>Payment record history</li>
            </ul>

            <div className="role-actions">

              <Link className="btn btn-primary" to="/register/customer">
                Register <ArrowRight size={16} />
              </Link>

              <Link className="text-link" to="/login/customer">
                Already registered? Login
              </Link>

            </div>

          </article>

          {/* AGENT */}
          <article className="role-card">

            <div className="role-icon agent-icon">
              <Users size={24} />
            </div>

            <h3>Agent</h3>

            <p>
              Join with an invitation code and review loan applications
              assigned by an administrator.
            </p>

            <ul>
              <li>Invitation-based registration</li>
              <li>Assigned applications</li>
              <li>Verification workflow</li>
            </ul>

            <div className="role-actions">

              <Link className="btn btn-primary" to="/register/agent">
                Register <ArrowRight size={16} />
              </Link>

              <Link className="text-link" to="/login/agent">
                Already registered? Login
              </Link>

            </div>

          </article>

          {/* ADMIN */}
          <article className="role-card">

            <div className="role-icon admin-icon">
              <Building2 size={24} />
            </div>

            <h3>Administrator</h3>

            <p>
              Manage agents, assign applications and review verified
              loan applications.
            </p>

            <ul>
              <li>Loan review and decisions</li>
              <li>Agent management</li>
              <li>Invitation code generation</li>
            </ul>

            <div className="role-actions">

              <Link className="btn btn-primary" to="/login/admin">
                Admin login <ArrowRight size={16} />
              </Link>

              <small className="muted">
                Admin accounts are provisioned by the system owner.
              </small>

            </div>

          </article>

        </div>

      </section>

      {/* ABOUT */}
      <section className="about-section" id="about">

        <div className="section-wrap about-grid">

          <div>

            <span className="eyebrow">ABOUT FINBRIDGE</span>

            <h2>Bringing the loan journey into one place.</h2>

            <p>
              FinBridge is an educational loan-management portal
              designed to organise the steps between customer
              applications, agent verification and administrator review.
            </p>

            <p>
              Each role gets a separate workspace with access based
              on its responsibilities.
            </p>

          </div>

          <div className="about-points">

            <div>
              <ShieldCheck />
              <span>
                <b>Role-based access</b>
                <small>Separate workspaces for each user role.</small>
              </span>
            </div>

            <div>
              <FileCheck2 />
              <span>
                <b>Structured review</b>
                <small>Application progress is represented through clear statuses.</small>
              </span>
            </div>

            <div>
              <Clock3 />
              <span>
                <b>Progress visibility</b>
                <small>Review your application status from the portal.</small>
              </span>
            </div>

          </div>

        </div>

      </section>

      {/* SERVICES */}
      <section className="section-block section-wrap" id="services">

        <div className="section-heading">

          <span className="eyebrow">PORTAL FEATURES</span>

          <h2>Tools for each stage</h2>

          <p>
            A shared workflow with dedicated tools for customers,
            agents and administrators.
          </p>

        </div>

        <div className="service-grid">

          <article>
            <FileCheck2 />
            <h3>Loan applications</h3>
            <p>Submit and review loan application details.</p>
          </article>

          <article>
            <Users />
            <h3>Agent verification</h3>
            <p>Review applications assigned to an agent.</p>
          </article>

          <article>
            <Wallet />
            <h3>Payment records</h3>
            <p>View payment entries associated with a loan.</p>
          </article>

        </div>

      </section>

      {/* CONTACT */}
      <section className="contact-section" id="contact">

        <div className="section-wrap contact-inner">

          <div>

            <span className="eyebrow">CONTACT</span>

            <h2>Need help getting started?</h2>

            <p>
              Use the relevant portal to register or sign in.
              For project support, contact the administrator
              of your FinBridge deployment.
            </p>

          </div>

          <div className="contact-details">

            <span>
              <Mail size={18} />
              support@finbridge.example
            </span>

            <span>
              <Phone size={18} />
              Contact your system administrator
            </span>

            <span>
              <MapPin size={18} />
              FinBridge Demo Portal
            </span>

          </div>

        </div>

      </section>

      {/* FOOTER */}
      <footer className="landing-footer">

        <a className="brand" href="#home">
          <span className="brand-icon">
            <Landmark size={20} />
          </span>
          FinBridge
        </a>

        <span>
          © {new Date().getFullYear()} FinBridge.
          Educational project demonstration.
        </span>

        <a href="#home">Back to top ↑</a>

      </footer>

    </div>
  );
}
