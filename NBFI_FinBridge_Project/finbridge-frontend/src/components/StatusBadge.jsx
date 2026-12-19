
export default function StatusBadge({ status }) {
  const value = String(status || "UNKNOWN").replaceAll("_", " ");
  const key = String(status || "").toLowerCase();

  let tone = "neutral";

  if (
    ["approved", "disbursed", "verified_by_agent", "closed", "success"]
      .includes(key)
  ) {
    tone = "success";
  }

  if (["rejected", "failed"].includes(key)) {
    tone = "danger";
  }

  if (
    [
      "pending_agent_verification",
      "under_admin_review",
      "disbursement_pending",
      "pending",
      "returned_for_correction",
      "returned_to_agent"
    ].includes(key)
  ) {
    tone = "warning";
  }

  return (
    <span className={`status-badge ${tone}`}>
      {value}
    </span>
  );
}