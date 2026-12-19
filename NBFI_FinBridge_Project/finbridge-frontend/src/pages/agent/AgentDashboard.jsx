
import { useEffect, useState } from "react";

import {
  ClipboardCheck,
  Clock3,
  RefreshCw,
  FileText,
  Eye,
  CheckCircle,
  AlertTriangle,
  ChevronDown,
  ChevronUp
} from "lucide-react";

import DashboardLayout from "../../components/DashboardLayout";
import StatCard from "../../components/StatCard";
import StatusBadge from "../../components/StatusBadge";

import api, { getErrorMessage } from "../../api/api";

const REQUIRED_DOCUMENTS = [
  "AADHAAR",
  "PAN",
  "INCOME_PROOF",
  "ADDRESS_PROOF",
  "BANK_STATEMENT"
];

const DOCUMENT_LABELS = {
  AADHAAR: "Aadhaar Card",
  PAN: "PAN Card",
  INCOME_PROOF: "Income Proof",
  ADDRESS_PROOF: "Address Proof",
  BANK_STATEMENT: "Bank Statement"
};

const money = (value) =>
  Number(value || 0).toLocaleString("en-IN", {
    style: "currency",
    currency: "INR",
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  });

function AgentDashboard() {
  const [loans, setLoans] = useState([]);
  const [documents, setDocuments] = useState({});

  // Logged-in agent profile
  const [profile, setProfile] = useState(null);
  const [profileLoading, setProfileLoading] = useState(true);
  const [profileError, setProfileError] = useState("");

  // Load logged-in agent profile
  async function loadProfile() {
    setProfileLoading(true);
    setProfileError("");

    try {
      const response = await api.get("/api/agents/my-profile");
      setProfile(response.data || null);
    } catch (err) {
      setProfileError(
        getErrorMessage(err, "Unable to load your agent profile.")
      );
    } finally {
      setProfileLoading(false);
    }
  }

  // EMI schedules
  const [emiSchedules, setEmiSchedules] = useState([]);
  const [emiLoading, setEmiLoading] = useState(false);
  const [emiError, setEmiError] = useState("");

  // General states
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  const [expandedLoan, setExpandedLoan] = useState(null);
  const [busyDocument, setBusyDocument] = useState(null);
  const [busyLoan, setBusyLoan] = useState(null);

  const [remarks, setRemarks] = useState({});
  const [previewUrls, setPreviewUrls] = useState({});

  // LOAD EMI SCHEDULES FOR ASSIGNED LOANS
  async function loadEmiSchedules() {
    setEmiLoading(true);
    setEmiError("");

    try {
      const response = await api.get(
        "/api/repayments/assigned-schedules"
      );

      setEmiSchedules(
        Array.isArray(response.data) ? response.data : []
      );
    } catch (err) {
      console.error(
        "Agent EMI schedule loading failed:",
        err
      );

      setEmiSchedules([]);

      setEmiError(
        getErrorMessage(
          err,
          "Unable to load EMI schedules."
        )
      );
    } finally {
      setEmiLoading(false);
    }
  }

  // Load assigned loan applications
  async function loadLoans() {
    setLoading(true);
    setError("");

    try {
      const response = await api.get("/api/agents/my-loans");

      const loanList = Array.isArray(response.data)
        ? response.data
        : [];

      setLoans(loanList);

      // Load documents for every assigned loan
      const documentResults = await Promise.all(
        loanList.map(async (loan) => {
          try {
            const documentResponse = await api.get(
              `/api/agents/loans/${loan.id}/documents`
            );

            return [
              loan.id,
              Array.isArray(documentResponse.data)
                ? documentResponse.data
                : []
            ];
          } catch (err) {
            console.error(
              `Could not load documents for loan ${loan.id}`,
              err
            );

            return [loan.id, []];
          }
        })
      );

      setDocuments(
        Object.fromEntries(documentResults)
      );

      // Load EMI schedules for assigned loans
      await loadEmiSchedules();

    } catch (err) {
      setError(
        getErrorMessage(
          err,
          "Unable to load assigned applications."
        )
      );
    } finally {
      setLoading(false);
    }
  }

  // Initial loading
  useEffect(() => {
    loadLoans();
    loadProfile();
  }, []);

  // Clean up temporary preview URLs
  useEffect(() => {
    return () => {
      Object.values(previewUrls).forEach((url) => {
        URL.revokeObjectURL(url);
      });
    };
  }, [previewUrls]);

  // Expand or collapse loan
  function toggleLoan(loanId) {
    setExpandedLoan((current) =>
      current === loanId ? null : loanId
    );
  }

  // Check whether a required document is verified
  function isDocumentVerified(loanId, documentType) {
    const loanDocuments = documents[loanId] || [];

    return loanDocuments.some(
      (document) =>
        document.documentType === documentType &&
        document.verificationStatus === "VERIFIED_BY_AGENT"
    );
  }

  // Check all five required document types
  function areAllDocumentsVerified(loanId) {
    return REQUIRED_DOCUMENTS.every(
      (type) => isDocumentVerified(loanId, type)
    );
  }

  // Preview document using authenticated Axios request
  async function previewDocument(loanId, document) {
    setError("");
    setMessage("");

    try {
      const response = await api.get(
        `/api/agents/loans/${loanId}/documents/${document.id}/file`,
        {
          responseType: "blob"
        }
      );

      const fileUrl = URL.createObjectURL(response.data);

      setPreviewUrls((previous) => {
        if (previous[document.id]) {
          URL.revokeObjectURL(previous[document.id]);
        }

        return {
          ...previous,
          [document.id]: fileUrl
        };
      });
    } catch (err) {
      setError(
        getErrorMessage(
          err,
          "Unable to preview this document."
        )
      );
    }
  }

  // Verify or flag an uploaded document
  async function reviewDocument(
    loanId,
    documentId,
    status
  ) {
    const documentRemarks = remarks[documentId] || "";

    if (
      status === "FLAGGED" &&
      !documentRemarks.trim()
    ) {
      setError(
        "Please enter remarks before flagging a document."
      );

      return;
    }

    setBusyDocument(documentId);
    setError("");
    setMessage("");

    try {
      await api.put(
        `/api/agents/documents/${documentId}/review`,
        null,
        {
          params: {
            status: status,
            remarks: documentRemarks
          }
        }
      );

      setMessage(
        status === "VERIFIED_BY_AGENT"
          ? "Document verified successfully."
          : "Document flagged successfully."
      );

      await loadLoans();
    } catch (err) {
      setError(
        getErrorMessage(
          err,
          "Unable to update document verification."
        )
      );
    } finally {
      setBusyDocument(null);
    }
  }

  // Forward loan to Admin after all documents are verified
  async function forwardLoan(loanId) {
    if (!areAllDocumentsVerified(loanId)) {
      setError(
        "Please verify all five required document types first."
      );

      return;
    }

    setBusyLoan(loanId);
    setError("");
    setMessage("");

    try {
      await api.put(`/api/agents/${loanId}/verify`);

      setMessage(
        `Loan FB-${loanId} has been forwarded to Admin.`
      );

      await loadLoans();
    } catch (err) {
      setError(
        getErrorMessage(
          err,
          "Could not forward this application to Admin."
        )
      );
    } finally {
      setBusyLoan(null);
    }
  }

  // Dashboard statistics
  const pending = loans.filter(
    (loan) =>
      loan.status === "PENDING_AGENT_VERIFICATION"
  ).length;

  const verified = loans.filter(
    (loan) =>
      loan.status === "VERIFIED_BY_AGENT"
  ).length;

  return (
    <DashboardLayout
      title="Agent dashboard"
      subtitle="Review assigned loan applications and verify customer documents."
    >
      {error && (
        <div className="alert alert-error">
          {error}
        </div>
      )}

      {message && (
        <div className="alert alert-success">
          {message}
        </div>
      )}

      {/* MY PROFILE */}
      <section className="panel" id="my-profile">
        <div className="panel-heading">
          <div>
            <h3>My Profile</h3>
            <p>Your registered agent account details.</p>
          </div>

          <button
            type="button"
            className="btn btn-outline"
            onClick={loadProfile}
            disabled={profileLoading}
          >
            <RefreshCw size={16} />
            Refresh profile
          </button>
        </div>

        {profileLoading ? (
          <p>Loading profile...</p>
        ) : profileError ? (
          <div className="alert alert-error">
            {profileError}
          </div>
        ) : profile ? (
          <div className="table-wrap">
            <table>
              <tbody>
                <tr>
                  <th>Agent ID</th>
                  <td>{profile.id ?? "—"}</td>
                </tr>

                <tr>
                  <th>Name</th>
                  <td>{profile.user?.name || "—"}</td>
                </tr>

                <tr>
                  <th>Email</th>
                  <td>{profile.user?.email || "—"}</td>
                </tr>

                <tr>
                  <th>Role</th>
                  <td>{profile.user?.role || "AGENT"}</td>
                </tr>

                <tr>
                  <th>Phone</th>
                  <td>{profile.phone || "—"}</td>
                </tr>

                <tr>
                  <th>Employee ID</th>
                  <td>{profile.employeeId || "—"}</td>
                </tr>

                <tr>
                  <th>Branch</th>
                  <td>{profile.branch || "—"}</td>
                </tr>

                {/* NEW: INVITATION CODE */}
                <tr>
                  <th>Invitation Code</th>
                  <td>
                    {profile.invitationCode || "Not available"}
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        ) : (
          <div className="empty-state">
            Agent profile not available.
          </div>
        )}
      </section>

      {/* ASSIGNED APPLICATIONS TOOLBAR */}
      <div className="dashboard-toolbar">
        <div>
          <h2>Assigned applications</h2>

          <p>
            Review documents before forwarding applications to Admin.
          </p>
        </div>

        <button
          className="btn btn-outline"
          onClick={loadLoans}
          disabled={loading}
          type="button"
        >
          <RefreshCw size={16} />
          Refresh
        </button>
      </div>

      {/* STATISTICS */}
      <div className="stats-grid">
        <StatCard
          label="Assigned applications"
          value={loans.length}
          icon={ClipboardCheck}
        />

        <StatCard
          label="Awaiting verification"
          value={pending}
          icon={Clock3}
        />

        <StatCard
          label="Forwarded to Admin"
          value={verified}
          icon={ClipboardCheck}
        />
      </div>

      {/* LOAN APPLICATIONS */}
      <section className="panel" id="applications">
        <div className="panel-heading">
          <div>
            <h3>Loan applications</h3>

            <p>
              Open an application to review its uploaded documents.
            </p>
          </div>
        </div>

        {loading ? (
          <p>Loading applications...</p>
        ) : loans.length ? (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Loan ID</th>
                  <th>Customer</th>
                  <th>Amount</th>
                  <th>Tenure</th>
                  <th>Purpose</th>
                  <th>Status</th>
                  <th>Documents</th>
                  <th>Action</th>
                </tr>
              </thead>

              <tbody>
                {loans.map((loan) => {
                  const loanDocuments =
                    documents[loan.id] || [];

                  return (
                    <tr key={loan.id}>
                      <td>FB-{loan.id}</td>

                      <td>
                        {loan.customer?.user?.name ||
                          loan.customer?.name ||
                          "Customer"}
                      </td>

                      <td>
                        {money(loan.loanAmount)}
                      </td>

                      <td>
                        {loan.loanTenure} months
                      </td>

                      <td>
                        {loan.loanPurpose}
                      </td>

                      <td>
                        <StatusBadge status={loan.status} />
                      </td>

                      <td>
                        {loanDocuments.length} uploaded
                      </td>

                      <td>
                        <button
                          className="btn btn-small btn-outline"
                          onClick={() => toggleLoan(loan.id)}
                          type="button"
                        >
                          {expandedLoan === loan.id ? (
                            <>
                              <ChevronUp size={15} />
                              Hide
                            </>
                          ) : (
                            <>
                              <ChevronDown size={15} />
                              Review
                            </>
                          )}
                        </button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>

            {/* DOCUMENT REVIEW PANELS */}
            {loans.map((loan) => {
              if (expandedLoan !== loan.id) {
                return null;
              }

              const loanDocuments =
                documents[loan.id] || [];

              const allVerified =
                areAllDocumentsVerified(loan.id);

              const isPending =
                loan.status ===
                "PENDING_AGENT_VERIFICATION";

              return (
                <div
                  className="panel"
                  key={`documents-${loan.id}`}
                  style={{
                    marginTop: "20px",
                    padding: "20px"
                  }}
                >
                  <h3>
                    Document review - FB-{loan.id}
                  </h3>

                  <p>
                    Verify each required document. Flag documents
                    that need correction and provide remarks.
                  </p>

                  <div
                    style={{
                      display: "grid",
                      gap: "14px",
                      marginTop: "18px"
                    }}
                  >
                    {REQUIRED_DOCUMENTS.map((type) => {
                      const matchingDocuments =
                        loanDocuments.filter(
                          (document) =>
                            document.documentType === type
                        );

                      return (
                        <div
                          key={type}
                          style={{
                            border: "1px solid #ddd",
                            borderRadius: "8px",
                            padding: "14px"
                          }}
                        >
                          <h4>
                            {DOCUMENT_LABELS[type]}
                          </h4>

                          {!matchingDocuments.length ? (
                            <p className="muted">
                              <AlertTriangle
                                size={15}
                                style={{
                                  display: "inline",
                                  verticalAlign: "middle"
                                }}
                              />
                              {" "}Document not uploaded.
                            </p>
                          ) : (
                            matchingDocuments.map((document) => {
                              const documentVerified =
                                document.verificationStatus ===
                                "VERIFIED_BY_AGENT";

                              return (
                                <div
                                  key={document.id}
                                  style={{
                                    marginTop: "12px",
                                    paddingTop: "12px",
                                    borderTop: "1px solid #eee"
                                  }}
                                >
                                  <div>
                                    <strong>
                                      {document.documentName}
                                    </strong>
                                  </div>

                                  <p>
                                    Status:{" "}
                                    <StatusBadge
                                      status={
                                        document.verificationStatus
                                      }
                                    />
                                  </p>

                                  {document.verificationMessage && (
                                    <p className="muted">
                                      {document.verificationMessage}
                                    </p>
                                  )}

                                  {document.agentRemarks && (
                                    <p>
                                      <strong>Agent remarks:</strong>{" "}
                                      {document.agentRemarks}
                                    </p>
                                  )}

                                  <div
                                    style={{
                                      display: "flex",
                                      flexWrap: "wrap",
                                      gap: "8px",
                                      marginTop: "10px"
                                    }}
                                  >
                                    <button
                                      type="button"
                                      className="btn btn-small btn-outline"
                                      onClick={() =>
                                        previewDocument(
                                          loan.id,
                                          document
                                        )
                                      }
                                    >
                                      <Eye size={15} />
                                      Preview
                                    </button>

                                    {previewUrls[document.id] && (
                                      <a
                                        href={previewUrls[document.id]}
                                        target="_blank"
                                        rel="noreferrer"
                                        className="btn btn-small btn-outline"
                                      >
                                        <FileText size={15} />
                                        Open document
                                      </a>
                                    )}
                                  </div>

                                  {isPending && !documentVerified && (
                                    <div
                                      style={{
                                        marginTop: "12px"
                                      }}
                                    >
                                      <textarea
                                        className="form-control"
                                        rows="2"
                                        placeholder="Enter remarks (required when flagging)"
                                        value={
                                          remarks[document.id] || ""
                                        }
                                        onChange={(event) =>
                                          setRemarks((previous) => ({
                                            ...previous,
                                            [document.id]:
                                              event.target.value
                                          }))
                                        }
                                      />

                                      <div
                                        style={{
                                          display: "flex",
                                          flexWrap: "wrap",
                                          gap: "8px",
                                          marginTop: "8px"
                                        }}
                                      >
                                        <button
                                          type="button"
                                          className="btn btn-small btn-primary"
                                          disabled={
                                            busyDocument === document.id
                                          }
                                          onClick={() =>
                                            reviewDocument(
                                              loan.id,
                                              document.id,
                                              "VERIFIED_BY_AGENT"
                                            )
                                          }
                                        >
                                          <CheckCircle size={15} />

                                          {busyDocument === document.id
                                            ? "Saving..."
                                            : "Verify"}
                                        </button>

                                        <button
                                          type="button"
                                          className="btn btn-small btn-outline"
                                          disabled={
                                            busyDocument === document.id
                                          }
                                          onClick={() =>
                                            reviewDocument(
                                              loan.id,
                                              document.id,
                                              "FLAGGED"
                                            )
                                          }
                                        >
                                          <AlertTriangle size={15} />
                                          Flag document
                                        </button>
                                      </div>
                                    </div>
                                  )}
                                </div>
                              );
                            })
                          )}
                        </div>
                      );
                    })}
                  </div>

                  <div
                    style={{
                      marginTop: "20px",
                      paddingTop: "15px",
                      borderTop: "1px solid #ddd"
                    }}
                  >
                    <p>
                      Required documents verified:{" "}
                      {
                        REQUIRED_DOCUMENTS.filter(
                          (type) =>
                            isDocumentVerified(loan.id, type)
                        ).length
                      } / 5
                    </p>

                    {isPending ? (
                      <button
                        className="btn btn-primary"
                        disabled={
                          !allVerified ||
                          busyLoan === loan.id
                        }
                        onClick={() => forwardLoan(loan.id)}
                        type="button"
                      >
                        {busyLoan === loan.id
                          ? "Forwarding..."
                          : "Forward to Admin"}
                      </button>
                    ) : (
                      <p className="muted">
                        This application is no longer pending agent verification.
                      </p>
                    )}

                    {!allVerified && isPending && (
                      <p className="form-note">
                        Verify all five required document types
                        before forwarding this application.
                      </p>
                    )}
                  </div>
                </div>
              );
            })}
          </div>
        ) : (
          <div className="empty-state">
            No applications are assigned to you yet.
          </div>
        )}
      </section>

      {/* EMI SCHEDULES FOR ASSIGNED LOANS */}
      <section className="panel" id="assigned-emi-schedules">
        <div className="panel-heading">
          <div>
            <h3>Assigned loan EMI schedules</h3>

            <p>
              Monitor repayment installments for loans assigned
              to your agent account.
            </p>
          </div>

          <button
            type="button"
            className="btn btn-outline"
            onClick={loadEmiSchedules}
            disabled={emiLoading}
          >
            <RefreshCw size={16} />
            Refresh EMI
          </button>
        </div>

        {emiLoading ? (
          <p>Loading EMI schedules...</p>
        ) : emiError ? (
          <div className="alert alert-error">
            {emiError}
          </div>
        ) : emiSchedules.length > 0 ? (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Loan ID</th>
                  <th>Installment</th>
                  <th>Due date</th>
                  <th>Principal</th>
                  <th>Interest</th>
                  <th>EMI amount</th>
                  <th>Late fee</th>
                  <th>Paid amount</th>
                  <th>Total payable</th>
                  <th>Status</th>
                </tr>
              </thead>

              <tbody>
                {emiSchedules.map((emi) => (
                  <tr key={emi.id}>
                    <td>FB-{emi.loanId}</td>

                    <td>{emi.installmentNumber}</td>

                    <td>
                      {emi.dueDate
                        ? new Date(
                            `${emi.dueDate}T00:00:00`
                          ).toLocaleDateString("en-IN")
                        : "—"}
                    </td>

                    <td>{money(emi.principalAmount)}</td>

                    <td>{money(emi.interestAmount)}</td>

                    <td>{money(emi.emiAmount)}</td>

                    <td>{money(emi.lateFee)}</td>

                    <td>{money(emi.paidAmount)}</td>

                    <td>{money(emi.totalPayable)}</td>

                    <td>
                      <StatusBadge status={emi.status} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="empty-state">
            No EMI schedules available for your assigned loans.
          </div>
        )}
      </section>
    </DashboardLayout>
  );
}

export default AgentDashboard;
