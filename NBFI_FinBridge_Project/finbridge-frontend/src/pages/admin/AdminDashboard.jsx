
import { useEffect, useMemo, useState } from "react";

import {
  ClipboardList,
  Users,
  CheckCircle2,
  Ticket,
  RefreshCw,
  Copy
} from "lucide-react";

import DashboardLayout from "../../components/DashboardLayout";
import StatCard from "../../components/StatCard";
import StatusBadge from "../../components/StatusBadge";

import api, { getErrorMessage } from "../../api/api";

const money = (value) =>
  Number(value || 0).toLocaleString("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 0
  });

export default function AdminDashboard() {

  const [loans, setLoans] = useState([]);
  const [agents, setAgents] = useState([]);

  const [filter, setFilter] = useState("ALL");

  const [invitation, setInvitation] = useState(null);

  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);

  const [assignments, setAssignments] = useState({});

  // Disbursement form states
  const [selectedDisbursementLoan, setSelectedDisbursementLoan] =
    useState(null);

  const [disbursementForm, setDisbursementForm] = useState({
    disbursedAmount: "",
    disbursementDate: "",
    bankTransactionReference: "",
    firstEmiDueDate: ""
  });

  // Load admin dashboard data
  async function loadData() {

    setLoading(true);
    setError("");

    try {

      const [loanRes, agentRes] = await Promise.all([
        api.get("/api/admin/loans"),
        api.get("/api/agents")
      ]);

      setLoans(
        Array.isArray(loanRes.data)
          ? loanRes.data
          : []
      );

      setAgents(
        Array.isArray(agentRes.data)
          ? agentRes.data
          : []
      );

    } catch (err) {

      setError(
        getErrorMessage(
          err,
          "Unable to load admin data. Check the admin and agent endpoints."
        )
      );

    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadData();
  }, []);

  // Common admin action
  async function action(path, successText) {

    setBusy(true);
    setError("");
    setMessage("");

    try {

      await api.put(path);

      setMessage(successText);

      await loadData();

    } catch (err) {

      setError(
        getErrorMessage(
          err,
          "The requested action could not be completed."
        )
      );

    } finally {
      setBusy(false);
    }
  }

  // Assign agent
  async function assignAgent(loanId) {

    const agentId = assignments[loanId];

    if (!agentId) {
      setError("Select an agent before assigning.");
      return;
    }

    await action(
      `/api/admin/loans/${loanId}/assign-agent/${agentId}`,
      `Agent assigned to loan FB-${loanId}.`
    );
  }

  // Open disbursement form
  function openDisbursementForm(loan) {

    setError("");
    setMessage("");

    setSelectedDisbursementLoan(loan.id);

    setDisbursementForm({
      disbursedAmount: loan.loanAmount || "",
      disbursementDate: "",
      bankTransactionReference: "",
      firstEmiDueDate: ""
    });
  }

  // Submit payout initiation request
  async function submitDisbursement(e, loanId) {

    e.preventDefault();

    setError("");
    setMessage("");

    if (
      !disbursementForm.disbursedAmount ||
      Number(disbursementForm.disbursedAmount) <= 0
    ) {
      setError("Enter a valid disbursed amount.");
      return;
    }

    if (!disbursementForm.disbursementDate) {
      setError("Select the disbursement date.");
      return;
    }

    if (!disbursementForm.bankTransactionReference.trim()) {
      setError("Enter the bank transaction reference.");
      return;
    }

    if (!disbursementForm.firstEmiDueDate) {
      setError("Select the first EMI due date.");
      return;
    }

    if (
      disbursementForm.firstEmiDueDate <=
      disbursementForm.disbursementDate
    ) {
      setError("First EMI due date must be after disbursement date.");
      return;
    }

    // Backend InitiatePayoutRequest accepts only these two fields.
    const payload = {
      disbursementDate: disbursementForm.disbursementDate,
      firstEmiDueDate: disbursementForm.firstEmiDueDate
    };

    setBusy(true);

    try {

      const response = await api.put(
        `/api/admin/loans/${loanId}/disburse`,
        payload
      );

      setMessage(
        response.data ||
        `Payout initiation request submitted for loan FB-${loanId}.`
      );

      setSelectedDisbursementLoan(null);

      setDisbursementForm({
        disbursedAmount: "",
        disbursementDate: "",
        bankTransactionReference: "",
        firstEmiDueDate: ""
      });

      await loadData();

    } catch (err) {

      setError(
        getErrorMessage(
          err,
          "Unable to initiate loan payout."
        )
      );

    } finally {
      setBusy(false);
    }
  }

  // Generate agent invitation
  async function createInvitation() {

    setBusy(true);
    setError("");
    setMessage("");

    try {

      const response = await api.post(
        "/api/admin/agent-invitations"
      );

      setInvitation(response.data);

      setMessage("Agent invitation generated.");

    } catch (err) {

      setError(
        getErrorMessage(
          err,
          "Could not generate an invitation code."
        )
      );

    } finally {
      setBusy(false);
    }
  }

  // Copy invitation code
  async function copyCode() {

    if (!invitation?.invitationCode) return;

    try {

      await navigator.clipboard.writeText(
        invitation.invitationCode
      );

      setMessage("Invitation code copied.");

    } catch {

      setMessage(
        `Copy this code manually: ${invitation.invitationCode}`
      );

    }
  }

  // Filter loans
  const filteredLoans = useMemo(
    () =>
      filter === "ALL"
        ? loans
        : loans.filter((loan) => loan.status === filter),
    [loans, filter]
  );

  // Count loan statuses
  const countStatus = (status) =>
    loans.filter((loan) => loan.status === status).length;

  return (

    <DashboardLayout
      title="Administrator dashboard"
      subtitle="Manage loan applications, agent assignments and disbursements."
    >

      {error && (
        <div className="alert alert-error">{error}</div>
      )}

      {message && (
        <div className="alert alert-success">{message}</div>
      )}

      <div className="dashboard-toolbar">

        <div>
          <h2>Administration overview</h2>
          <p>
            Monitor the application workflow and manage your agent team.
          </p>
        </div>

        <button
          className="btn btn-outline"
          onClick={loadData}
          disabled={loading || busy}
        >
          <RefreshCw size={16} />
          Refresh
        </button>

      </div>

      {/* STATISTICS */}

      <div className="stats-grid">

        <StatCard
          label="Total applications"
          value={loans.length}
          icon={ClipboardList}
        />

        <StatCard
          label="Registered agents"
          value={agents.length}
          icon={Users}
        />

        <StatCard
          label="Awaiting admin review"
          value={countStatus("VERIFIED_BY_AGENT")}
          icon={CheckCircle2}
        />

        <StatCard
          label="Approved"
          value={
            countStatus("APPROVED") +
            countStatus("DISBURSEMENT_PENDING") +
            countStatus("DISBURSED")
          }
          icon={CheckCircle2}
        />

      </div>

      {/* LOAN APPLICATIONS */}

      <section className="panel" id="applications">

        <div className="panel-heading panel-heading-wrap">

          <div>
            <h3>Loan applications</h3>
            <p>
              Review applications and update their workflow status.
            </p>
          </div>

          <select
            value={filter}
            onChange={(e) => setFilter(e.target.value)}
          >

            <option value="ALL">All statuses</option>

            {[
              "PENDING_AGENT_VERIFICATION",
              "VERIFIED_BY_AGENT",
              "UNDER_ADMIN_REVIEW",
              "RETURNED_TO_AGENT",
              "APPROVED",
              "REJECTED",
              "DISBURSEMENT_PENDING",
              "DISBURSED",
              "CLOSED",
              "RETURNED_FOR_CORRECTION"
            ].map((status) => (

              <option key={status} value={status}>
                {status.replaceAll("_", " ")}
              </option>

            ))}

          </select>

        </div>

        {loading ? (

          <p>Loading applications...</p>

        ) : filteredLoans.length ? (

          <div className="table-wrap">

            <table>

              <thead>
                <tr>
                  <th>Loan ID</th>
                  <th>Customer</th>
                  <th>Amount</th>
                  <th>Tenure</th>
                  <th>Purpose</th>
                  <th>Assigned agent</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>

              <tbody>

                {filteredLoans.map((loan) => (

                  <tr key={loan.id}>

                    <td>FB-{loan.id}</td>

                    <td>
                      {loan.customer?.user?.name ||
                        loan.customer?.name ||
                        "Customer"}
                    </td>

                    <td>{money(loan.loanAmount)}</td>

                    <td>{loan.loanTenure} months</td>

                    <td>{loan.loanPurpose}</td>

                    <td>
                      {loan.agent?.user?.name ||
                        loan.agent?.employeeId ||
                        "Unassigned"}
                    </td>

                    <td>
                      <StatusBadge status={loan.status} />
                    </td>

                    <td>

                      <div className="action-stack">

                        {/* ASSIGN AGENT */}

                        {loan.status ===
                          "PENDING_AGENT_VERIFICATION" && (

                          <div className="assign-row">

                            <select
                              value={assignments[loan.id] || ""}
                              onChange={(e) =>
                                setAssignments({
                                  ...assignments,
                                  [loan.id]: e.target.value
                                })
                              }
                            >

                              <option value="">
                                Select agent
                              </option>

                              {agents.map((agent) => (

                                <option
                                  key={agent.id}
                                  value={agent.id}
                                >
                                  {agent.user?.name ||
                                    agent.employeeId ||
                                    `Agent ${agent.id}`}
                                </option>

                              ))}

                            </select>

                            <button
                              className="btn btn-small btn-outline"
                              disabled={busy}
                              onClick={() => assignAgent(loan.id)}
                            >
                              Assign
                            </button>

                          </div>

                        )}

                        {/* ADMIN REVIEW */}

                        {loan.status === "VERIFIED_BY_AGENT" && (

                          <>

                            <button
                              className="btn btn-small btn-primary"
                              disabled={busy}
                              onClick={() =>
                                action(
                                  `/api/admin/loans/${loan.id}/approve`,
                                  `Loan FB-${loan.id} approved.`
                                )
                              }
                            >
                              Approve
                            </button>

                            <button
                              className="btn btn-small btn-danger"
                              disabled={busy}
                              onClick={() =>
                                action(
                                  `/api/admin/loans/${loan.id}/reject`,
                                  `Loan FB-${loan.id} rejected.`
                                )
                              }
                            >
                              Reject
                            </button>

                            <button
                              className="btn btn-small btn-outline"
                              disabled={busy}
                              onClick={() =>
                                action(
                                  `/api/admin/loans/${loan.id}/return`,
                                  `Loan FB-${loan.id} returned.`
                                )
                              }
                            >
                              Return
                            </button>

                          </>

                        )}

                        {/* MARK DISBURSEMENT PENDING */}

                        {loan.status === "APPROVED" && (

                          <button
                            className="btn btn-small btn-primary"
                            disabled={busy}
                            onClick={() =>
                              action(
                                `/api/admin/loans/${loan.id}/disbursement-pending`,
                                `Loan FB-${loan.id} marked disbursement pending.`
                              )
                            }
                          >
                            Mark pending
                          </button>

                        )}

                        {/* INITIATE PAYOUT */}

                        {loan.status === "DISBURSEMENT_PENDING" && (

                          <button
                            className="btn btn-small btn-primary"
                            disabled={busy}
                            onClick={() => openDisbursementForm(loan)}
                          >
                            Initiate payout
                          </button>

                        )}

                        {![
                          "PENDING_AGENT_VERIFICATION",
                          "VERIFIED_BY_AGENT",
                          "APPROVED",
                          "DISBURSEMENT_PENDING"
                        ].includes(loan.status) && (

                          <span className="muted">
                            No action
                          </span>

                        )}

                      </div>

                      {/* DISBURSEMENT FORM */}

                      {selectedDisbursementLoan === loan.id && (

                        <form
                          className="disbursement-form"
                          onSubmit={(e) =>
                            submitDisbursement(e, loan.id)
                          }
                        >

                          <h4>
                            Initiate payout - FB-{loan.id}
                          </h4>

                          <label>Customer</label>

                          <input
                            type="text"
                            value={
                              loan.customer?.user?.name ||
                              loan.customer?.name ||
                              "Customer"
                            }
                            disabled
                          />

                          <label>Disbursed amount (₹)</label>

                          <input
                            type="number"
                            min="0.01"
                            step="0.01"
                            required
                            value={disbursementForm.disbursedAmount}
                            onChange={(e) =>
                              setDisbursementForm({
                                ...disbursementForm,
                                disbursedAmount: e.target.value
                              })
                            }
                          />

                          <label>Actual disbursement date</label>

                          <input
                            type="date"
                            required
                            value={disbursementForm.disbursementDate}
                            onChange={(e) =>
                              setDisbursementForm({
                                ...disbursementForm,
                                disbursementDate: e.target.value
                              })
                            }
                          />

                          <label>Bank transaction reference</label>

                          <input
                            type="text"
                            required
                            maxLength={100}
                            placeholder="Enter bank transaction reference"
                            value={
                              disbursementForm.bankTransactionReference
                            }
                            onChange={(e) =>
                              setDisbursementForm({
                                ...disbursementForm,
                                bankTransactionReference: e.target.value
                              })
                            }
                          />

                          <label>First EMI due date</label>

                          <input
                            type="date"
                            required
                            value={disbursementForm.firstEmiDueDate}
                            onChange={(e) =>
                              setDisbursementForm({
                                ...disbursementForm,
                                firstEmiDueDate: e.target.value
                              })
                            }
                          />

                          <div className="action-stack">

                            <button
                              type="submit"
                              className="btn btn-small btn-primary"
                              disabled={busy}
                            >
                              {busy
                                ? "Processing..."
                                : "Confirm payout"}
                            </button>

                            <button
                              type="button"
                              className="btn btn-small btn-outline"
                              disabled={busy}
                              onClick={() => {
                                setSelectedDisbursementLoan(null);
                                setError("");
                              }}
                            >
                              Cancel
                            </button>

                          </div>

                        </form>

                      )}

                    </td>

                  </tr>

                ))}

              </tbody>

            </table>

          </div>

        ) : (

          <div className="empty-state">
            No applications found for this filter.
          </div>

        )}

        <p className="form-note">
          Actions are enabled only for statuses supported by your
          current LoanService workflow.
        </p>

      </section>

      {/* AGENT DIRECTORY */}

      <section className="panel" id="agents">

        <div className="panel-heading">

          <div>
            <h3>Agent directory</h3>
            <p>Agents currently registered in the system.</p>
          </div>

        </div>

        {agents.length ? (

          <div className="table-wrap">

            <table>

              <thead>
                <tr>
                  <th>Agent ID</th>
                  <th>Name</th>
                  <th>Email</th>
                  <th>Phone</th>
                  <th>Role</th>
                  <th>Employee ID</th>
                  <th>Branch</th>
                  <th>Invitation Code</th>
                </tr>
              </thead>

              <tbody>

                {agents.map((agent) => (

                  <tr key={agent.id}>

                    <td>{agent.id}</td>

                    <td>{agent.user?.name || "—"}</td>

                    <td>{agent.user?.email || "—"}</td>

                    <td>{agent.phone || "—"}</td>

                    <td>{agent.user?.role || "AGENT"}</td>

                    <td>{agent.employeeId || "—"}</td>

                    <td>{agent.branch || "—"}</td>

                    <td>
                      {agent.invitationCode || "Not available"}
                    </td>

                  </tr>

                ))}

              </tbody>

            </table>

          </div>

        ) : (

          <div className="empty-state">
            No agents found.
          </div>

        )}

      </section>

      {/* AGENT INVITATIONS */}

      <section className="panel" id="invitations">

        <div className="panel-heading">

          <div>
            <h3>Agent invitations</h3>
            <p>
              Generate a one-time invitation code for a new agent.
            </p>
          </div>

          <button
            className="btn btn-primary"
            disabled={busy}
            onClick={createInvitation}
          >
            <Ticket size={16} />
            Generate code
          </button>

        </div>

        {invitation && (

          <div className="invitation-result">

            <div>

              <small>INVITATION CODE</small>

              <strong>
                {invitation.invitationCode}
              </strong>

              <small>
                Expiry:{" "}
                {invitation.expiryDate
                  ? new Date(
                      invitation.expiryDate
                    ).toLocaleString()
                  : "As configured by backend"}
              </small>

            </div>

            <button
              className="btn btn-outline"
              onClick={copyCode}
            >
              <Copy size={16} />
              Copy
            </button>

          </div>

        )}

      </section>

    </DashboardLayout>
  );
}
