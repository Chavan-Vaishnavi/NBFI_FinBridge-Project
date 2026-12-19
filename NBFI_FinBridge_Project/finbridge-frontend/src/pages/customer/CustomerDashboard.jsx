
import { useEffect, useMemo, useState } from "react";

import {
  FilePlus2,
  CreditCard,
  Wallet,
  UserRound,
  RefreshCw,
  FileText,
  Building2,
  Upload,
  AlertCircle,
  Download,
  Edit,
  Save,
  X
} from "lucide-react";

import DashboardLayout from "../../components/DashboardLayout";
import StatCard from "../../components/StatCard";
import StatusBadge from "../../components/StatusBadge";

import api, { getErrorMessage } from "../../api/api";

const money = (value) =>
  Number(value || 0).toLocaleString("en-IN", {
    style: "currency",
    currency: "INR",
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  });

const initialForm = {
  dateOfBirth: "",
  applicationAddress: "",
  applicationCity: "",
  applicationState: "",
  pinCode: "",
  employmentType: "",
  employerName: "",
  monthlyIncome: "",
  workExperienceYears: "",
  existingMonthlyEmi: "",
  loanCategory: "",
  loanAmount: "",
  loanTenure: "",
  loanPurpose: "",
  repaymentMethod: "",
  accountHolderName: "",
  bankName: "",
  accountNumber: "",
  confirmAccountNumber: "",
  ifscCode: "",
  accountType: "SAVINGS",

  guarantor1Name: "",
  guarantor1Relationship: "",
  guarantor1Phone: "",
  guarantor1Email: "",
  guarantor1Address: "",
  guarantor1Occupation: "",
  guarantor1MonthlyIncome: "",

  guarantor2Name: "",
  guarantor2Relationship: "",
  guarantor2Phone: "",
  guarantor2Email: "",
  guarantor2Address: "",
  guarantor2Occupation: "",
  guarantor2MonthlyIncome: ""
};

const initialGuarantorForm = {
  guarantor1Name: "",
  guarantor1Relationship: "",
  guarantor1Phone: "",
  guarantor1Email: "",
  guarantor1Address: "",
  guarantor1Occupation: "",
  guarantor1MonthlyIncome: "",

  guarantor2Name: "",
  guarantor2Relationship: "",
  guarantor2Phone: "",
  guarantor2Email: "",
  guarantor2Address: "",
  guarantor2Occupation: "",
  guarantor2MonthlyIncome: ""
};

const GUARANTOR_EDITABLE_STATUSES = [
  "PENDING_AGENT_VERIFICATION",
  "RETURNED_FOR_CORRECTION",
  "RETURNED_TO_AGENT"
];

const documentTypes = [
  { key: "aadhaar", value: "AADHAAR", label: "Aadhaar Card" },
  { key: "pan", value: "PAN", label: "PAN Card" },
  { key: "incomeProof", value: "INCOME_PROOF", label: "Income Proof" },
  { key: "addressProof", value: "ADDRESS_PROOF", label: "Address Proof" },
  { key: "bankStatement", value: "BANK_STATEMENT", label: "Bank Statement" }
];

const MAX_FILE_SIZE = 5 * 1024 * 1024;

const initialFiles = {
  aadhaar: null,
  pan: null,
  incomeProof: null,
  addressProof: null,
  bankStatement: null
};

const RAZORPAY_SCRIPT =
  "https://checkout.razorpay.com/v1/checkout.js";

function loadRazorpayScript() {
  return new Promise((resolve) => {
    if (window.Razorpay) {
      resolve(true);
      return;
    }

    const existingScript = document.querySelector(
      `script[src="${RAZORPAY_SCRIPT}"]`
    );

    if (existingScript) {
      existingScript.addEventListener("load", () => resolve(true), {
        once: true
      });

      existingScript.addEventListener("error", () => resolve(false), {
        once: true
      });

      return;
    }

    const script = document.createElement("script");
    script.src = RAZORPAY_SCRIPT;
    script.async = true;
    script.onload = () => resolve(true);
    script.onerror = () => resolve(false);

    document.body.appendChild(script);
  });
}

// EMI PAYMENT WINDOW: 3 DAYS BEFORE DUE DATE
function getEmiPaymentWindow(dueDateValue) {
  if (!dueDateValue) {
    return {
      paymentWindowOpen: false,
      paymentStartDate: null
    };
  }

  const dueDate = new Date(`${dueDateValue}T00:00:00`);

  if (Number.isNaN(dueDate.getTime())) {
    return {
      paymentWindowOpen: false,
      paymentStartDate: null
    };
  }

  const today = new Date();
  today.setHours(0, 0, 0, 0);

  const paymentStartDate = new Date(dueDate);
  paymentStartDate.setDate(paymentStartDate.getDate() - 3);

  return {
    paymentWindowOpen: today >= paymentStartDate,
    paymentStartDate
  };
}

export default function CustomerDashboard() {
  const [profile, setProfile] = useState(null);
  const [loans, setLoans] = useState([]);
  const [payments, setPayments] = useState([]);

  const [emiSchedules, setEmiSchedules] = useState([]);
  const [emiLoading, setEmiLoading] = useState(false);
  const [emiError, setEmiError] = useState("");

  const [payingEmiId, setPayingEmiId] = useState(null);
  const [emiPaymentMessage, setEmiPaymentMessage] = useState("");
  const [emiPaymentError, setEmiPaymentError] = useState("");

  const [documents, setDocuments] = useState({});
  const [documentErrors, setDocumentErrors] = useState({});

  const [replacementFiles, setReplacementFiles] = useState({});
  const [replacingDocumentId, setReplacingDocumentId] = useState(null);
  const [replacementErrors, setReplacementErrors] = useState({});
  const [replacementMessages, setReplacementMessages] = useState({});

  const [form, setForm] = useState(initialForm);
  const [selectedFiles, setSelectedFiles] = useState(initialFiles);

  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  const [loading, setLoading] = useState(true);
  const [applying, setApplying] = useState(false);

  const [downloadingPdfLoanId, setDownloadingPdfLoanId] = useState(null);
  const [pdfDownloadError, setPdfDownloadError] = useState("");

  // GUARANTOR-ONLY EDITING STATE
  const [editingGuarantorLoanId, setEditingGuarantorLoanId] = useState(null);
  const [guarantorForm, setGuarantorForm] = useState(initialGuarantorForm);
  const [savingGuarantors, setSavingGuarantors] = useState(false);
  const [guarantorError, setGuarantorError] = useState("");
  const [guarantorMessage, setGuarantorMessage] = useState("");

  function handleChange(e) {
    const { name, value } = e.target;

    setForm((previous) => ({
      ...previous,
      [name]: name === "ifscCode" ? value.toUpperCase() : value
    }));

    setError("");
    setMessage("");
  }

  // OPEN GUARANTOR EDITOR WITH EXISTING DETAILS
  function handleEditGuarantors(loan) {
    setEditingGuarantorLoanId(loan.id);
    setGuarantorError("");
    setGuarantorMessage("");

    setGuarantorForm({
      guarantor1Name: loan.guarantor1Name || "",
      guarantor1Relationship: loan.guarantor1Relationship || "",
      guarantor1Phone: loan.guarantor1Phone || "",
      guarantor1Email: loan.guarantor1Email || "",
      guarantor1Address: loan.guarantor1Address || "",
      guarantor1Occupation: loan.guarantor1Occupation || "",
      guarantor1MonthlyIncome:
        loan.guarantor1MonthlyIncome ?? "",

      guarantor2Name: loan.guarantor2Name || "",
      guarantor2Relationship: loan.guarantor2Relationship || "",
      guarantor2Phone: loan.guarantor2Phone || "",
      guarantor2Email: loan.guarantor2Email || "",
      guarantor2Address: loan.guarantor2Address || "",
      guarantor2Occupation: loan.guarantor2Occupation || "",
      guarantor2MonthlyIncome:
        loan.guarantor2MonthlyIncome ?? ""
    });

    document.getElementById("guarantor-editor")?.scrollIntoView({
      behavior: "smooth",
      block: "start"
    });
  }

  function handleGuarantorChange(e) {
    const { name, value } = e.target;

    setGuarantorForm((previous) => ({
      ...previous,
      [name]: value
    }));

    setGuarantorError("");
    setGuarantorMessage("");
  }

  function validateGuarantorForm() {
    const guarantors = [
      {
        label: "Guarantor 1",
        name: guarantorForm.guarantor1Name,
        relationship: guarantorForm.guarantor1Relationship,
        phone: guarantorForm.guarantor1Phone,
        email: guarantorForm.guarantor1Email,
        address: guarantorForm.guarantor1Address,
        occupation: guarantorForm.guarantor1Occupation,
        income: guarantorForm.guarantor1MonthlyIncome
      },
      {
        label: "Guarantor 2",
        name: guarantorForm.guarantor2Name,
        relationship: guarantorForm.guarantor2Relationship,
        phone: guarantorForm.guarantor2Phone,
        email: guarantorForm.guarantor2Email,
        address: guarantorForm.guarantor2Address,
        occupation: guarantorForm.guarantor2Occupation,
        income: guarantorForm.guarantor2MonthlyIncome
      }
    ];

    for (const guarantor of guarantors) {
      if (
        !guarantor.name.trim() ||
        !guarantor.relationship.trim() ||
        !guarantor.phone.trim() ||
        !guarantor.address.trim() ||
        !guarantor.occupation.trim() ||
        String(guarantor.income).trim() === ""
      ) {
        return `${guarantor.label}: complete all mandatory details.`;
      }

      if (!/^[6-9][0-9]{9}$/.test(guarantor.phone.trim())) {
        return `${guarantor.label}: enter a valid 10-digit Indian mobile number.`;
      }

      if (
        guarantor.email.trim() &&
        !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(guarantor.email.trim())
      ) {
        return `${guarantor.label}: enter a valid email address.`;
      }

      if (
        !Number.isFinite(Number(guarantor.income)) ||
        Number(guarantor.income) < 0
      ) {
        return `${guarantor.label}: enter a valid monthly income.`;
      }
    }

    return null;
  }

  // SAVE ONLY THE TWO GUARANTORS
  async function handleSaveGuarantors(loanId) {
    setGuarantorError("");
    setGuarantorMessage("");

    const validationError = validateGuarantorForm();

    if (validationError) {
      setGuarantorError(validationError);
      return;
    }

    setSavingGuarantors(true);

    try {
      const requestData = {
        guarantor1Name: guarantorForm.guarantor1Name.trim(),
        guarantor1Relationship:
          guarantorForm.guarantor1Relationship.trim(),
        guarantor1Phone: guarantorForm.guarantor1Phone.trim(),
        guarantor1Email: guarantorForm.guarantor1Email.trim(),
        guarantor1Address: guarantorForm.guarantor1Address.trim(),
        guarantor1Occupation:
          guarantorForm.guarantor1Occupation.trim(),
        guarantor1MonthlyIncome:
          Number(guarantorForm.guarantor1MonthlyIncome),

        guarantor2Name: guarantorForm.guarantor2Name.trim(),
        guarantor2Relationship:
          guarantorForm.guarantor2Relationship.trim(),
        guarantor2Phone: guarantorForm.guarantor2Phone.trim(),
        guarantor2Email: guarantorForm.guarantor2Email.trim(),
        guarantor2Address: guarantorForm.guarantor2Address.trim(),
        guarantor2Occupation:
          guarantorForm.guarantor2Occupation.trim(),
        guarantor2MonthlyIncome:
          Number(guarantorForm.guarantor2MonthlyIncome)
      };

      await api.put(
        `/api/loans/${loanId}/guarantors`,
        requestData
      );

      setLoans((previous) =>
        previous.map((loan) =>
          loan.id === loanId
            ? { ...loan, ...requestData }
            : loan
        )
      );

      setGuarantorMessage(
        `Guarantor details for FB-${loanId} updated successfully.`
      );

      setEditingGuarantorLoanId(null);
      setGuarantorForm(initialGuarantorForm);
    } catch (err) {
      console.error("Guarantor update failed:", err);

      setGuarantorError(
        getErrorMessage(
          err,
          "Unable to update guarantor details. Please try again."
        )
      );
    } finally {
      setSavingGuarantors(false);
    }
  }

  function handleCancelGuarantorEdit() {
    setEditingGuarantorLoanId(null);
    setGuarantorForm(initialGuarantorForm);
    setGuarantorError("");
    setGuarantorMessage("");
  }

  async function handleDownloadApplicationPdf(loanId) {
    if (downloadingPdfLoanId !== null) return;

    setPdfDownloadError("");
    setDownloadingPdfLoanId(loanId);

    try {
      const response = await api.get(
        `/api/loans/${loanId}/application-pdf`,
        { responseType: "blob" }
      );

      const pdfBlob = new Blob([response.data], {
        type: "application/pdf"
      });

      const downloadUrl = window.URL.createObjectURL(pdfBlob);
      const link = window.document.createElement("a");

      link.href = downloadUrl;
      link.download = `FinBridge_Loan_Application_FB-${loanId}.pdf`;

      window.document.body.appendChild(link);
      link.click();
      link.remove();

      window.URL.revokeObjectURL(downloadUrl);
    } catch (err) {
      console.error("Loan application PDF download failed:", err);

      setPdfDownloadError(
        getErrorMessage(
          err,
          "Unable to download the loan application PDF. Please try again."
        )
      );
    } finally {
      setDownloadingPdfLoanId(null);
    }
  }

  function handleFileChange(documentKey, file, inputElement) {
    setError("");
    setMessage("");

    if (!file) {
      setSelectedFiles((previous) => ({
        ...previous,
        [documentKey]: null
      }));
      return;
    }

    if (!/\.(pdf|jpg|jpeg|png)$/i.test(file.name)) {
      setError("Only PDF, JPG and PNG files are allowed.");

      setSelectedFiles((previous) => ({
        ...previous,
        [documentKey]: null
      }));

      if (inputElement) inputElement.value = "";
      return;
    }

    if (file.size === 0 || file.size > MAX_FILE_SIZE) {
      setError("Each document must be a valid file not exceeding 5 MB.");

      setSelectedFiles((previous) => ({
        ...previous,
        [documentKey]: null
      }));

      if (inputElement) inputElement.value = "";
      return;
    }

    setSelectedFiles((previous) => ({
      ...previous,
      [documentKey]: file
    }));
  }

  async function fetchLoanDocuments(loanId) {
    const response = await api.get(`/api/documents/loan/${loanId}`);
    const responseData = response.data;

    if (Array.isArray(responseData)) return responseData;
    if (Array.isArray(responseData?.data)) return responseData.data;

    throw new Error(
      `Unexpected document response received for loan ${loanId}.`
    );
  }

  async function refreshLoanDocuments(loanId) {
    const updatedDocuments = await fetchLoanDocuments(loanId);

    setDocuments((previous) => ({
      ...previous,
      [loanId]: updatedDocuments
    }));
  }

  function handleReplacementFileChange(documentId, file, inputElement) {
    setReplacementErrors((previous) => ({
      ...previous,
      [documentId]: ""
    }));

    setReplacementMessages((previous) => ({
      ...previous,
      [documentId]: ""
    }));

    if (!file) {
      setReplacementFiles((previous) => ({
        ...previous,
        [documentId]: null
      }));
      return;
    }

    if (!/\.(pdf|jpg|jpeg|png)$/i.test(file.name)) {
      setReplacementErrors((previous) => ({
        ...previous,
        [documentId]: "Only PDF, JPG and PNG files are allowed."
      }));

      setReplacementFiles((previous) => ({
        ...previous,
        [documentId]: null
      }));

      if (inputElement) inputElement.value = "";
      return;
    }

    if (file.size === 0 || file.size > MAX_FILE_SIZE) {
      setReplacementErrors((previous) => ({
        ...previous,
        [documentId]: "Select a valid file not exceeding 5 MB."
      }));

      setReplacementFiles((previous) => ({
        ...previous,
        [documentId]: null
      }));

      if (inputElement) inputElement.value = "";
      return;
    }

    setReplacementFiles((previous) => ({
      ...previous,
      [documentId]: file
    }));
  }

  async function handleReplaceDocument(documentId, loanId) {
    const file = replacementFiles[documentId];

    setReplacementErrors((previous) => ({
      ...previous,
      [documentId]: ""
    }));

    setReplacementMessages((previous) => ({
      ...previous,
      [documentId]: ""
    }));

    if (!file) {
      setReplacementErrors((previous) => ({
        ...previous,
        [documentId]: "Please select the corrected document first."
      }));
      return;
    }

    if (
      file.size === 0 ||
      file.size > MAX_FILE_SIZE ||
      !/\.(pdf|jpg|jpeg|png)$/i.test(file.name)
    ) {
      setReplacementErrors((previous) => ({
        ...previous,
        [documentId]:
          "Select a valid PDF, JPG or PNG file not exceeding 5 MB."
      }));
      return;
    }

    setReplacingDocumentId(documentId);

    try {
      const formData = new FormData();
      formData.append("file", file);

      await api.put(
        `/api/documents/replace/${documentId}`,
        formData
      );

      setReplacementMessages((previous) => ({
        ...previous,
        [documentId]:
          "Document replaced successfully. It is waiting for agent verification."
      }));

      setReplacementFiles((previous) => ({
        ...previous,
        [documentId]: null
      }));

      const input = window.document.getElementById(
        `replace-document-${documentId}`
      );

      if (input) input.value = "";

      await refreshLoanDocuments(loanId);
    } catch (err) {
      console.error("Document replacement failed:", err);

      setReplacementErrors((previous) => ({
        ...previous,
        [documentId]: getErrorMessage(
          err,
          "Unable to replace this document. Please try again."
        )
      }));
    } finally {
      setReplacingDocumentId(null);
    }
  }

  async function loadEmiSchedules() {
    setEmiLoading(true);
    setEmiError("");

    try {
      const response = await api.get("/api/repayments/my-schedules");

      const schedules = Array.isArray(response.data)
        ? response.data
        : Array.isArray(response.data?.data)
          ? response.data.data
          : [];

      setEmiSchedules(schedules);
    } catch (err) {
      console.error("EMI schedule loading failed:", err);
      setEmiSchedules([]);

      setEmiError(
        getErrorMessage(err, "Unable to load EMI schedules.")
      );
    } finally {
      setEmiLoading(false);
    }
  }

  // RAZORPAY EMI PAYMENT - ORIGINAL PAYMENT FLOW
  async function handlePayEmi(emi) {
    if (payingEmiId !== null) return;

    setEmiPaymentMessage("");
    setEmiPaymentError("");

    const status = String(emi.status || "").toUpperCase();

    const payableStatuses = [
      "PENDING",
      "OVERDUE",
      "PARTIALLY_PAID"
    ];

    const outstanding =
      Number(emi.totalPayable || 0) -
      Number(emi.paidAmount || 0);

    const { paymentWindowOpen } =
      getEmiPaymentWindow(emi.dueDate);

    if (!payableStatuses.includes(status)) {
      setEmiPaymentError(
        "This installment is not available for payment."
      );
      return;
    }

    if (!paymentWindowOpen) {
      setEmiPaymentError(
        "EMI payment is available only three days before the due date."
      );
      return;
    }

    if (outstanding <= 0) {
      setEmiPaymentError(
        "No outstanding amount is available for this installment."
      );
      return;
    }

    setPayingEmiId(emi.id);

    try {
      const scriptLoaded = await loadRazorpayScript();

      if (!scriptLoaded || !window.Razorpay) {
        throw new Error(
          "Unable to load Razorpay Checkout. Check your internet connection."
        );
      }

      const orderResponse = await api.post(
        `/api/payments/razorpay/create-order/${emi.id}`
      );

      const order = orderResponse.data;

      if (!order?.orderId || !order?.keyId || !order?.amount) {
        throw new Error(
          "Invalid Razorpay order response from server."
        );
      }

      const options = {
        key: order.keyId,
        amount: order.amount,
        currency: order.currency || "INR",
        name: "FinBridge",

        description:
          `EMI Payment - Loan FB-${emi.loanId}, Installment #${emi.installmentNumber}`,

        order_id: order.orderId,

        prefill: {
          name:
            profile?.user?.name ||
            profile?.name ||
            localStorage.getItem("name") ||
            "",

          email:
            profile?.user?.email ||
            profile?.email ||
            localStorage.getItem("email") ||
            ""
        },

        theme: {
          color: "#2563eb"
        },

        handler: async function (razorpayResponse) {
          try {
            setEmiPaymentError("");

            const verifyResponse = await api.post(
              "/api/payments/razorpay/verify",
              {
                repaymentScheduleId: emi.id,
                razorpayOrderId:
                  razorpayResponse.razorpay_order_id,
                razorpayPaymentId:
                  razorpayResponse.razorpay_payment_id,
                razorpaySignature:
                  razorpayResponse.razorpay_signature
              }
            );

            setEmiPaymentMessage(
              verifyResponse.data ||
              "EMI payment verified successfully."
            );

            await loadEmiSchedules();

            const paymentLists = await Promise.all(
              loans.map(async (loan) => {
                try {
                  const response = await api.get(
                    `/api/payments/loan/${loan.id}`
                  );

                  return Array.isArray(response.data)
                    ? response.data
                    : [];
                } catch (err) {
                  console.error(
                    "Payment record refresh failed:",
                    err
                  );
                  return [];
                }
              })
            );

            setPayments(paymentLists.flat());
          } catch (err) {
            console.error(
              "EMI payment verification failed:",
              err
            );

            setEmiPaymentError(
              getErrorMessage(
                err,
                "Payment verification failed. Please contact support before trying again."
              )
            );
          } finally {
            setPayingEmiId(null);
          }
        },

        modal: {
          ondismiss: function () {
            setPayingEmiId(null);
          }
        }
      };

      const razorpay = new window.Razorpay(options);

      razorpay.on("payment.failed", function (response) {
        console.error("Razorpay payment failed:", response.error);

        setEmiPaymentError(
          response.error?.description ||
          "Payment failed. Please try again."
        );

        setPayingEmiId(null);
      });

      razorpay.open();
    } catch (err) {
      console.error("EMI payment initialization failed:", err);

      setEmiPaymentError(
        getErrorMessage(err, "Unable to start EMI payment.")
      );

      setPayingEmiId(null);
    }
  }

  async function loadData(showLoader = true) {
    if (showLoader) setLoading(true);

    setError("");

    try {
      const [profileRes, loansRes] = await Promise.all([
        api.get("/api/customers/profile"),
        api.get("/api/customers/my-loans")
      ]);

      setProfile(profileRes.data);

      const loanData = Array.isArray(loansRes.data)
        ? loansRes.data
        : [];

      setLoans(loanData);

      const documentResults = await Promise.all(
        loanData.map(async (loan) => {
          try {
            const loanDocuments = await fetchLoanDocuments(loan.id);

            return {
              loanId: loan.id,
              documents: loanDocuments,
              error: null
            };
          } catch (err) {
            return {
              loanId: loan.id,
              documents: null,
              error: getErrorMessage(
                err,
                "Unable to load documents."
              )
            };
          }
        })
      );

      const documentMap = {};
      const errorMap = {};

      documentResults.forEach((item) => {
        if (item.error) {
          errorMap[item.loanId] = item.error;
        } else {
          documentMap[item.loanId] = item.documents;
        }
      });

      setDocuments(documentMap);
      setDocumentErrors(errorMap);

      const paymentLists = await Promise.all(
        loanData.map(async (loan) => {
          try {
            const response = await api.get(
              `/api/payments/loan/${loan.id}`
            );

            return Array.isArray(response.data)
              ? response.data
              : [];
          } catch (err) {
            console.error("Payment loading failed:", err);
            return [];
          }
        })
      );

      setPayments(paymentLists.flat());

      await loadEmiSchedules();
    } catch (err) {
      console.error("Dashboard loading failed:", err);

      setError(
        getErrorMessage(err, "Unable to load your dashboard.")
      );
    } finally {
      if (showLoader) setLoading(false);
    }
  }

  useEffect(() => {
    loadData();
  }, []);

  function validateBankDetails() {
    const accountNumber = form.accountNumber.trim();
    const confirmAccountNumber =
      form.confirmAccountNumber.trim();

    if (accountNumber !== confirmAccountNumber) {
      return "Bank account numbers do not match.";
    }

    if (!/^[0-9]{9,18}$/.test(accountNumber)) {
      return "Enter a valid bank account number.";
    }

    const ifsc = form.ifscCode.trim().toUpperCase();

    if (!/^[A-Z]{4}0[A-Z0-9]{6}$/.test(ifsc)) {
      return "Enter a valid 11-character IFSC code.";
    }

    if (!form.accountHolderName.trim()) {
      return "Enter the account holder name.";
    }

    if (!form.bankName.trim()) {
      return "Enter the bank name.";
    }

    if (!["SAVINGS", "CURRENT"].includes(form.accountType)) {
      return "Select a valid bank account type.";
    }

    return null;
  }

  function validateGuarantors() {
    const guarantors = [
      {
        label: "Guarantor 1",
        name: form.guarantor1Name,
        relationship: form.guarantor1Relationship,
        phone: form.guarantor1Phone,
        email: form.guarantor1Email,
        address: form.guarantor1Address,
        occupation: form.guarantor1Occupation,
        income: form.guarantor1MonthlyIncome
      },
      {
        label: "Guarantor 2",
        name: form.guarantor2Name,
        relationship: form.guarantor2Relationship,
        phone: form.guarantor2Phone,
        email: form.guarantor2Email,
        address: form.guarantor2Address,
        occupation: form.guarantor2Occupation,
        income: form.guarantor2MonthlyIncome
      }
    ];

    for (const guarantor of guarantors) {
      if (
        !guarantor.name.trim() ||
        !guarantor.relationship.trim() ||
        !guarantor.phone.trim() ||
        !guarantor.address.trim() ||
        !guarantor.occupation.trim() ||
        String(guarantor.income).trim() === ""
      ) {
        return `${guarantor.label}: complete all mandatory details.`;
      }

      if (!/^[6-9][0-9]{9}$/.test(guarantor.phone.trim())) {
        return `${guarantor.label}: enter a valid 10-digit Indian mobile number.`;
      }

      if (
        guarantor.email.trim() &&
        !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(guarantor.email.trim())
      ) {
        return `${guarantor.label}: enter a valid email address.`;
      }

      if (
        !Number.isFinite(Number(guarantor.income)) ||
        Number(guarantor.income) < 0
      ) {
        return `${guarantor.label}: enter a valid monthly income.`;
      }
    }

    return null;
  }

  const allDocumentsValid = useMemo(() => {
    return documentTypes.every((documentType) => {
      const file = selectedFiles[documentType.key];

      return (
        file &&
        file.size > 0 &&
        file.size <= MAX_FILE_SIZE &&
        /\.(pdf|jpg|jpeg|png)$/i.test(file.name)
      );
    });
  }, [selectedFiles]);

  const isApplicationComplete = useMemo(() => {
    const requiredFields = [
      "dateOfBirth",
      "applicationAddress",
      "applicationCity",
      "applicationState",
      "pinCode",
      "employmentType",
      "monthlyIncome",
      "workExperienceYears",
      "existingMonthlyEmi",
      "loanCategory",
      "loanAmount",
      "loanTenure",
      "loanPurpose",
      "repaymentMethod",
      "accountHolderName",
      "bankName",
      "accountNumber",
      "confirmAccountNumber",
      "ifscCode",
      "accountType",
      "guarantor1Name",
      "guarantor1Relationship",
      "guarantor1Phone",
      "guarantor1Address",
      "guarantor1Occupation",
      "guarantor1MonthlyIncome",
      "guarantor2Name",
      "guarantor2Relationship",
      "guarantor2Phone",
      "guarantor2Address",
      "guarantor2Occupation",
      "guarantor2MonthlyIncome"
    ];

    const allFieldsFilled = requiredFields.every(
      (field) => String(form[field] ?? "").trim() !== ""
    );

    if (!allFieldsFilled) return false;

    if (
      ["SALARIED", "SELF_EMPLOYED", "BUSINESS"].includes(
        form.employmentType
      ) &&
      !form.employerName.trim()
    ) {
      return false;
    }

    const dob = new Date(`${form.dateOfBirth}T00:00:00`);

    if (Number.isNaN(dob.getTime()) || dob >= new Date()) {
      return false;
    }

    if (!/^[0-9]{6}$/.test(form.pinCode)) return false;
    if (validateBankDetails()) return false;
    if (validateGuarantors()) return false;

    if (
      !Number.isFinite(Number(form.monthlyIncome)) ||
      Number(form.monthlyIncome) < 0 ||
      !Number.isFinite(Number(form.workExperienceYears)) ||
      Number(form.workExperienceYears) < 0 ||
      !Number.isInteger(Number(form.workExperienceYears)) ||
      !Number.isFinite(Number(form.existingMonthlyEmi)) ||
      Number(form.existingMonthlyEmi) < 0 ||
      !Number.isFinite(Number(form.loanAmount)) ||
      Number(form.loanAmount) <= 0 ||
      !Number.isInteger(Number(form.loanTenure)) ||
      Number(form.loanTenure) < 1 ||
      Number(form.loanTenure) > 360
    ) {
      return false;
    }

    return allDocumentsValid;
  }, [form, allDocumentsValid]);

  async function applyLoan(e) {
    e.preventDefault();

    setError("");
    setMessage("");

    if (!isApplicationComplete) {
      setError(
        "Please complete all required loan details, guarantor details, beneficiary bank details and upload all five valid documents."
      );
      return;
    }

    const bankError = validateBankDetails();

    if (bankError) {
      setError(bankError);
      return;
    }

    const guarantorError = validateGuarantors();

    if (guarantorError) {
      setError(guarantorError);
      return;
    }

    for (const documentType of documentTypes) {
      const file = selectedFiles[documentType.key];

      if (!file) {
        setError(
          `Please select ${documentType.label} before submitting.`
        );
        return;
      }

      if (file.size === 0 || file.size > MAX_FILE_SIZE) {
        setError(
          `${documentType.label} must be a valid file not exceeding 5 MB.`
        );
        return;
      }
    }

    setApplying(true);

    try {
      const requestData = {
        dateOfBirth: form.dateOfBirth,
        applicationAddress: form.applicationAddress.trim(),
        applicationCity: form.applicationCity.trim(),
        applicationState: form.applicationState.trim(),
        pinCode: form.pinCode.trim(),
        employmentType: form.employmentType,
        employerName: form.employerName.trim(),
        monthlyIncome: Number(form.monthlyIncome),
        workExperienceYears: Number(form.workExperienceYears),
        existingMonthlyEmi: Number(form.existingMonthlyEmi),
        loanCategory: form.loanCategory,
        loanAmount: Number(form.loanAmount),
        loanTenure: Number(form.loanTenure),
        loanPurpose: form.loanPurpose.trim(),
        repaymentMethod: form.repaymentMethod,
        accountHolderName: form.accountHolderName.trim(),
        bankName: form.bankName.trim(),
        accountNumber: form.accountNumber.trim(),
        ifscCode: form.ifscCode.trim().toUpperCase(),
        accountType: form.accountType,

        guarantor1Name: form.guarantor1Name.trim(),
        guarantor1Relationship: form.guarantor1Relationship.trim(),
        guarantor1Phone: form.guarantor1Phone.trim(),
        guarantor1Email: form.guarantor1Email.trim(),
        guarantor1Address: form.guarantor1Address.trim(),
        guarantor1Occupation: form.guarantor1Occupation.trim(),
        guarantor1MonthlyIncome: Number(form.guarantor1MonthlyIncome),

        guarantor2Name: form.guarantor2Name.trim(),
        guarantor2Relationship: form.guarantor2Relationship.trim(),
        guarantor2Phone: form.guarantor2Phone.trim(),
        guarantor2Email: form.guarantor2Email.trim(),
        guarantor2Address: form.guarantor2Address.trim(),
        guarantor2Occupation: form.guarantor2Occupation.trim(),
        guarantor2MonthlyIncome: Number(form.guarantor2MonthlyIncome)
      };

      const formData = new FormData();

      formData.append(
        "loan",
        new Blob([JSON.stringify(requestData)], {
          type: "application/json"
        })
      );

      formData.append("aadhaar", selectedFiles.aadhaar);
      formData.append("pan", selectedFiles.pan);
      formData.append("incomeProof", selectedFiles.incomeProof);
      formData.append("addressProof", selectedFiles.addressProof);
      formData.append("bankStatement", selectedFiles.bankStatement);

      const response = await api.post(
        "/api/loans/apply-with-documents",
        formData
      );

      const loanId = response.data?.id;

      setForm(initialForm);
      setSelectedFiles(initialFiles);

      documentTypes.forEach((documentType) => {
        const input = window.document.getElementById(
          documentType.key
        );

        if (input) input.value = "";
      });

      setMessage(
        `Loan application${loanId ? ` FB-${loanId}` : ""} with both guarantors and five documents submitted successfully.`
      );

      await loadData(false);
    } catch (err) {
      console.error("Loan application submission failed:", err);

      setError(
        getErrorMessage(
          err,
          "Could not submit the loan application and documents."
        )
      );
    } finally {
      setApplying(false);
    }
  }

  const activeLoans = useMemo(
    () =>
      loans.filter(
        (loan) => !["REJECTED", "CLOSED"].includes(loan.status)
      ).length,
    [loans]
  );

  function getUploadedDocumentCount(loanDocuments) {
    return documentTypes.filter((type) =>
      loanDocuments.some(
        (document) =>
          String(document.documentType || "").toUpperCase() ===
          type.value
      )
    ).length;
  }

  function renderDocumentInput(documentType) {
    const file = selectedFiles[documentType.key];

    return (
      <div
        className="document-upload-item"
        key={documentType.key}
      >
        <label htmlFor={documentType.key}>
          {documentType.label} <span>*</span>
        </label>

        <input
          id={documentType.key}
          type="file"
          accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png"
          onChange={(e) =>
            handleFileChange(
              documentType.key,
              e.target.files?.[0] || null,
              e.target
            )
          }
          required
          disabled={applying}
        />

        <small>
          Accepted formats: PDF, JPG, PNG. Maximum 5 MB.
        </small>

        {file && (
          <p className="selected-file-name">
            <FileText size={15} />
            {file.name}
          </p>
        )}
      </div>
    );
  }

  // REUSABLE GUARANTOR INPUT SECTION
  function renderGuarantorFields(prefix, title) {
    return (
      <>
        <h4>{title}</h4>

        <div className="form-grid">
          <div>
            <label>Full name *</label>
            <input
              type="text"
              name={`${prefix}Name`}
              value={guarantorForm[`${prefix}Name`]}
              onChange={handleGuarantorChange}
              required
            />
          </div>

          <div>
            <label>Relationship with applicant *</label>
            <input
              type="text"
              name={`${prefix}Relationship`}
              value={guarantorForm[`${prefix}Relationship`]}
              onChange={handleGuarantorChange}
              required
            />
          </div>

          <div>
            <label>Mobile number *</label>
            <input
              type="tel"
              name={`${prefix}Phone`}
              value={guarantorForm[`${prefix}Phone`]}
              onChange={handleGuarantorChange}
              pattern="[6-9][0-9]{9}"
              maxLength="10"
              required
            />
          </div>

          <div>
            <label>Email address</label>
            <input
              type="email"
              name={`${prefix}Email`}
              value={guarantorForm[`${prefix}Email`]}
              onChange={handleGuarantorChange}
            />
          </div>

          <div>
            <label>Occupation *</label>
            <input
              type="text"
              name={`${prefix}Occupation`}
              value={guarantorForm[`${prefix}Occupation`]}
              onChange={handleGuarantorChange}
              required
            />
          </div>

          <div>
            <label>Monthly income (₹) *</label>
            <input
              type="number"
              name={`${prefix}MonthlyIncome`}
              value={guarantorForm[`${prefix}MonthlyIncome`]}
              onChange={handleGuarantorChange}
              min="0"
              step="0.01"
              required
            />
          </div>

          <div className="full-width">
            <label>Residential address *</label>
            <textarea
              name={`${prefix}Address`}
              value={guarantorForm[`${prefix}Address`]}
              onChange={handleGuarantorChange}
              rows="2"
              required
            />
          </div>
        </div>
      </>
    );
  }

  return (
    <DashboardLayout
      title="Customer dashboard"
      subtitle="View your profile, manage guarantor details and follow application progress."
    >
      {error && (
        <div className="alert alert-error">{error}</div>
      )}

      {message && (
        <div className="alert alert-success">{message}</div>
      )}

      <div className="dashboard-toolbar">
        <div>
          <h2>
            Welcome,{" "}
            {profile?.user?.name ||
              profile?.name ||
              localStorage.getItem("name") ||
              "Customer"}
          </h2>

          <p>Here is an overview of your loan activity.</p>
        </div>

        <button
          className="btn btn-outline"
          onClick={() => loadData()}
          type="button"
          disabled={loading}
        >
          <RefreshCw size={16} />
          Refresh
        </button>
      </div>

      <div className="stats-grid">
        <StatCard
          label="Total applications"
          value={loans.length}
          icon={FilePlus2}
        />

        <StatCard
          label="Active applications"
          value={activeLoans}
          icon={CreditCard}
        />

        <StatCard
          label="Payment records"
          value={payments.length}
          icon={Wallet}
        />

        <StatCard
          label="Profile"
          value={profile ? "Available" : "—"}
          icon={UserRound}
        />
      </div>

      {/* NEW CUSTOMER: COMPLETE APPLICATION FORM ONLY */}
      {!loading && loans.length === 0 && (
        <section className="panel" id="apply">
          <div className="panel-heading">
            <div>
              <h3>Apply for a loan</h3>
              <p>
                Complete all loan details, both guarantors, beneficiary
                bank details and upload all five required documents.
              </p>
            </div>
          </div>

          <form onSubmit={applyLoan}>
            <h3>1. Personal details</h3>

            <div className="form-grid">
              <div>
                <label>Date of birth *</label>
                <input
                  type="date"
                  name="dateOfBirth"
                  value={form.dateOfBirth}
                  onChange={handleChange}
                  max={new Date().toISOString().split("T")[0]}
                  required
                />
              </div>

              <div>
                <label>PIN code *</label>
                <input
                  type="text"
                  name="pinCode"
                  value={form.pinCode}
                  onChange={handleChange}
                  placeholder="6-digit PIN code"
                  pattern="[0-9]{6}"
                  maxLength="6"
                  required
                />
              </div>

              <div>
                <label>Residential address *</label>
                <input
                  type="text"
                  name="applicationAddress"
                  value={form.applicationAddress}
                  onChange={handleChange}
                  required
                />
              </div>

              <div>
                <label>City *</label>
                <input
                  type="text"
                  name="applicationCity"
                  value={form.applicationCity}
                  onChange={handleChange}
                  required
                />
              </div>

              <div>
                <label>State *</label>
                <input
                  type="text"
                  name="applicationState"
                  value={form.applicationState}
                  onChange={handleChange}
                  required
                />
              </div>
            </div>

            <hr />

            <h3>2. Employment and income details</h3>

            <div className="form-grid">
              <div>
                <label>Employment type *</label>
                <select
                  name="employmentType"
                  value={form.employmentType}
                  onChange={handleChange}
                  required
                >
                  <option value="">Select employment type</option>
                  <option value="SALARIED">Salaried</option>
                  <option value="SELF_EMPLOYED">Self-employed</option>
                  <option value="BUSINESS">Business</option>
                  <option value="STUDENT">Student</option>
                  <option value="UNEMPLOYED">Unemployed</option>
                </select>
              </div>

              <div>
                <label>
                  Employer / Business name
                  {["SALARIED", "SELF_EMPLOYED", "BUSINESS"].includes(
                    form.employmentType
                  ) && " *"}
                </label>

                <input
                  type="text"
                  name="employerName"
                  value={form.employerName}
                  onChange={handleChange}
                  required={[
                    "SALARIED",
                    "SELF_EMPLOYED",
                    "BUSINESS"
                  ].includes(form.employmentType)}
                />
              </div>

              <div>
                <label>Monthly income (₹) *</label>
                <input
                  type="number"
                  name="monthlyIncome"
                  min="0"
                  step="0.01"
                  value={form.monthlyIncome}
                  onChange={handleChange}
                  required
                />
              </div>

              <div>
                <label>Work experience (years) *</label>
                <input
                  type="number"
                  name="workExperienceYears"
                  min="0"
                  step="1"
                  value={form.workExperienceYears}
                  onChange={handleChange}
                  required
                />
              </div>

              <div>
                <label>Existing monthly EMI (₹) *</label>
                <input
                  type="number"
                  name="existingMonthlyEmi"
                  min="0"
                  step="0.01"
                  value={form.existingMonthlyEmi}
                  onChange={handleChange}
                  required
                />
              </div>
            </div>

            <hr />

            <h3>3. Loan details</h3>

            <div className="form-grid">
              <div>
                <label>Loan category *</label>
                <select
                  name="loanCategory"
                  value={form.loanCategory}
                  onChange={handleChange}
                  required
                >
                  <option value="">Select loan category</option>
                  <option value="PERSONAL">Personal loan</option>
                  <option value="HOME">Home loan</option>
                  <option value="EDUCATION">Education loan</option>
                  <option value="VEHICLE">Vehicle loan</option>
                  <option value="BUSINESS">Business loan</option>
                  <option value="OTHER">Other</option>
                </select>
              </div>

              <div>
                <label>Loan amount (₹) *</label>
                <input
                  type="number"
                  name="loanAmount"
                  min="1"
                  step="1"
                  value={form.loanAmount}
                  onChange={handleChange}
                  required
                />
              </div>

              <div>
                <label>Loan tenure (months) *</label>
                <input
                  type="number"
                  name="loanTenure"
                  min="1"
                  max="360"
                  step="1"
                  value={form.loanTenure}
                  onChange={handleChange}
                  required
                />
              </div>

              <div>
                <label>Repayment method *</label>
                <select
                  name="repaymentMethod"
                  value={form.repaymentMethod}
                  onChange={handleChange}
                  required
                >
                  <option value="">Select repayment method</option>
                  <option value="MONTHLY_EMI">Monthly EMI</option>
                  <option value="QUARTERLY">Quarterly</option>
                  <option value="YEARLY">Yearly</option>
                </select>
              </div>

              <div className="full-width">
                <label>Loan purpose *</label>
                <textarea
                  name="loanPurpose"
                  value={form.loanPurpose}
                  onChange={handleChange}
                  rows="3"
                  required
                />
              </div>
            </div>

            <hr />

            <h3>
              <Building2 size={19} /> 4. Beneficiary bank details
            </h3>

            <p>
              Enter the bank account where your approved loan amount
              should be transferred. The account should belong to you.
            </p>

            <div className="form-grid">
              <div>
                <label>Account holder name *</label>
                <input
                  type="text"
                  name="accountHolderName"
                  value={form.accountHolderName}
                  onChange={handleChange}
                  required
                />
              </div>

              <div>
                <label>Bank name *</label>
                <input
                  type="text"
                  name="bankName"
                  value={form.bankName}
                  onChange={handleChange}
                  required
                />
              </div>

              <div>
                <label>Account number *</label>
                <input
                  type="password"
                  name="accountNumber"
                  value={form.accountNumber}
                  onChange={handleChange}
                  minLength="9"
                  maxLength="18"
                  pattern="[0-9]{9,18}"
                  autoComplete="off"
                  required
                />
              </div>

              <div>
                <label>Confirm account number *</label>
                <input
                  type="password"
                  name="confirmAccountNumber"
                  value={form.confirmAccountNumber}
                  onChange={handleChange}
                  minLength="9"
                  maxLength="18"
                  pattern="[0-9]{9,18}"
                  autoComplete="off"
                  required
                />
              </div>

              <div>
                <label>IFSC code *</label>
                <input
                  type="text"
                  name="ifscCode"
                  value={form.ifscCode}
                  onChange={handleChange}
                  pattern="[A-Za-z]{4}0[A-Za-z0-9]{6}"
                  maxLength="11"
                  required
                />
              </div>

              <div>
                <label>Account type *</label>
                <select
                  name="accountType"
                  value={form.accountType}
                  onChange={handleChange}
                  required
                >
                  <option value="SAVINGS">Savings</option>
                  <option value="CURRENT">Current</option>
                </select>
              </div>
            </div>

            <p className="form-note">
              Your beneficiary bank details must be verified before
              loan disbursement. Never enter your ATM PIN, CVV, OTP
              or net-banking password.
            </p>

            <hr />

            <h3>5. Guarantor 1 details</h3>

            <p>
              All fields except email are mandatory.
            </p>

            <div className="form-grid">
              <div>
                <label>Full name *</label>
                <input
                  type="text"
                  name="guarantor1Name"
                  value={form.guarantor1Name}
                  onChange={handleChange}
                  required
                />
              </div>

              <div>
                <label>Relationship with applicant *</label>
                <input
                  type="text"
                  name="guarantor1Relationship"
                  value={form.guarantor1Relationship}
                  onChange={handleChange}
                  required
                />
              </div>

              <div>
                <label>Mobile number *</label>
                <input
                  type="tel"
                  name="guarantor1Phone"
                  value={form.guarantor1Phone}
                  onChange={handleChange}
                  pattern="[6-9][0-9]{9}"
                  maxLength="10"
                  required
                />
              </div>

              <div>
                <label>Email address</label>
                <input
                  type="email"
                  name="guarantor1Email"
                  value={form.guarantor1Email}
                  onChange={handleChange}
                />
              </div>

              <div>
                <label>Occupation *</label>
                <input
                  type="text"
                  name="guarantor1Occupation"
                  value={form.guarantor1Occupation}
                  onChange={handleChange}
                  required
                />
              </div>

              <div>
                <label>Monthly income (₹) *</label>
                <input
                  type="number"
                  name="guarantor1MonthlyIncome"
                  value={form.guarantor1MonthlyIncome}
                  onChange={handleChange}
                  min="0"
                  step="0.01"
                  required
                />
              </div>

              <div className="full-width">
                <label>Residential address *</label>
                <textarea
                  name="guarantor1Address"
                  value={form.guarantor1Address}
                  onChange={handleChange}
                  rows="2"
                  required
                />
              </div>
            </div>

            <hr />

            <h3>6. Guarantor 2 details</h3>

            <p>
              All fields except email are mandatory.
            </p>

            <div className="form-grid">
              <div>
                <label>Full name *</label>
                <input
                  type="text"
                  name="guarantor2Name"
                  value={form.guarantor2Name}
                  onChange={handleChange}
                  required
                />
              </div>

              <div>
                <label>Relationship with applicant *</label>
                <input
                  type="text"
                  name="guarantor2Relationship"
                  value={form.guarantor2Relationship}
                  onChange={handleChange}
                  required
                />
              </div>

              <div>
                <label>Mobile number *</label>
                <input
                  type="tel"
                  name="guarantor2Phone"
                  value={form.guarantor2Phone}
                  onChange={handleChange}
                  pattern="[6-9][0-9]{9}"
                  maxLength="10"
                  required
                />
              </div>

              <div>
                <label>Email address</label>
                <input
                  type="email"
                  name="guarantor2Email"
                  value={form.guarantor2Email}
                  onChange={handleChange}
                />
              </div>

              <div>
                <label>Occupation *</label>
                <input
                  type="text"
                  name="guarantor2Occupation"
                  value={form.guarantor2Occupation}
                  onChange={handleChange}
                  required
                />
              </div>

              <div>
                <label>Monthly income (₹) *</label>
                <input
                  type="number"
                  name="guarantor2MonthlyIncome"
                  value={form.guarantor2MonthlyIncome}
                  onChange={handleChange}
                  min="0"
                  step="0.01"
                  required
                />
              </div>

              <div className="full-width">
                <label>Residential address *</label>
                <textarea
                  name="guarantor2Address"
                  value={form.guarantor2Address}
                  onChange={handleChange}
                  rows="2"
                  required
                />
              </div>
            </div>

            <hr />

            <h3>7. Upload required documents</h3>

            <p>
              All five documents are mandatory. Each file must be
              PDF, JPG or PNG and must not exceed 5 MB.
            </p>

            <div className="document-upload-grid">
              {documentTypes.map(renderDocumentInput)}
            </div>

            <hr />

            <div style={{ marginTop: "20px" }}>
              <p className="form-note">
                {isApplicationComplete
                  ? "All required details, both guarantors and documents are complete. You can submit your application."
                  : "Please complete all mandatory fields, enter valid guarantor details, correct invalid details and upload all five documents to enable submission."}
              </p>

              <button
                className="btn btn-primary"
                type="submit"
                disabled={!isApplicationComplete || applying}
              >
                {applying
                  ? "Submitting application and documents..."
                  : !isApplicationComplete
                    ? "Complete all details and upload documents"
                    : "Submit loan application"}
              </button>
            </div>
          </form>

          <p className="form-note">
            Both guarantors' details and all five documents are
            submitted together with your loan application. Agent
            verification is required before the application can
            proceed to Admin.
          </p>
        </section>
      )}

      {/* EXISTING CUSTOMER: NO NEW APPLICATION FORM */}
      {!loading && loans.length > 0 && (
        <section className="panel">
          <div className="panel-heading">
            <div>
              <h3>Existing customer</h3>
              <p>
                Your loan application has already been submitted.
                You do not need to fill in the complete application again.
                You can update only your guarantor details when permitted.
              </p>
            </div>
          </div>
        </section>
      )}

      {/* PROFILE */}
      <section className="panel" id="profile">
        <div className="panel-heading">
          <div>
            <h3>My profile</h3>
            <p>Your registered customer details.</p>
          </div>
        </div>

        {loading ? (
          <p>Loading profile...</p>
        ) : profile ? (
          <div className="profile-grid">
            <div>
              <small>Name</small>
              <b>{profile.user?.name || profile.name || "—"}</b>
            </div>

            <div>
              <small>Email</small>
              <b>
                {profile.user?.email ||
                  profile.email ||
                  localStorage.getItem("email")}
              </b>
            </div>

            <div>
              <small>Phone</small>
              <b>{profile.phone || "—"}</b>
            </div>

            <div>
              <small>City</small>
              <b>{profile.city || "—"}</b>
            </div>

            <div>
              <small>State</small>
              <b>{profile.state || "—"}</b>
            </div>

            <div>
              <small>Address</small>
              <b>{profile.address || "—"}</b>
            </div>
          </div>
        ) : (
          <p>Profile details are not available.</p>
        )}
      </section>

      {/* LOAN APPLICATIONS AND GUARANTOR EDITOR */}
      <section className="panel" id="loans">
        <div className="panel-heading">
          <div>
            <h3>My loan applications</h3>
            <p>Track the latest status of each application.</p>
          </div>
        </div>

        {pdfDownloadError && (
          <div className="alert alert-error">
            {pdfDownloadError}
          </div>
        )}

        {guarantorError && (
          <div className="alert alert-error">
            {guarantorError}
          </div>
        )}

        {guarantorMessage && (
          <div className="alert alert-success">
            {guarantorMessage}
          </div>
        )}

        {loading ? (
          <p>Loading applications...</p>
        ) : loans.length ? (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Loan ID</th>
                  <th>Amount</th>
                  <th>Tenure</th>
                  <th>Purpose</th>
                  <th>Interest</th>
                  <th>Status</th>
                  <th>Applied on</th>
                  <th>Application PDF</th>
                  <th>Guarantors</th>
                </tr>
              </thead>

              <tbody>
                {loans.map((loan) => {
                  const canEditGuarantors =
                    GUARANTOR_EDITABLE_STATUSES.includes(
                      String(loan.status || "").toUpperCase()
                    );

                  return (
                    <tr key={loan.id}>
                      <td>FB-{loan.id}</td>
                      <td>{money(loan.loanAmount)}</td>
                      <td>{loan.loanTenure} months</td>
                      <td>{loan.loanPurpose}</td>
                      <td>{loan.annualInterestRate ?? "—"}%</td>
                      <td>
                        <StatusBadge status={loan.status} />
                      </td>
                      <td>
                        {loan.applicationDate
                          ? new Date(
                              loan.applicationDate
                            ).toLocaleDateString()
                          : "—"}
                      </td>
                      <td>
                        <button
                          type="button"
                          className="btn btn-outline"
                          onClick={() =>
                            handleDownloadApplicationPdf(loan.id)
                          }
                          disabled={downloadingPdfLoanId !== null}
                        >
                          <Download size={16} />
                          {downloadingPdfLoanId === loan.id
                            ? "Downloading..."
                            : "Download PDF"}
                        </button>
                      </td>
                      <td>
                        {canEditGuarantors ? (
                          <button
                            type="button"
                            className="btn btn-outline"
                            onClick={() =>
                              handleEditGuarantors(loan)
                            }
                          >
                            <Edit size={16} />
                            Edit Guarantors
                          </button>
                        ) : (
                          <span className="form-note">
                            Editing unavailable
                          </span>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="empty-state">
            No loan applications yet. Submit your application above.
          </div>
        )}

        {/* GUARANTOR-ONLY EDIT FORM */}
        {editingGuarantorLoanId !== null && (
          <div
            className="panel"
            id="guarantor-editor"
            style={{ marginTop: "24px" }}
          >
            <div className="panel-heading">
              <div>
                <h3>
                  Update guarantors - FB-{editingGuarantorLoanId}
                </h3>
                <p>
                  Only guarantor details can be changed here.
                  Your loan, personal, employment and bank details
                  will not be modified.
                </p>
              </div>
            </div>

            <form
              onSubmit={(e) => {
                e.preventDefault();
                handleSaveGuarantors(editingGuarantorLoanId);
              }}
            >
              {renderGuarantorFields(
                "guarantor1",
                "Guarantor 1 details"
              )}

              <hr />

              {renderGuarantorFields(
                "guarantor2",
                "Guarantor 2 details"
              )}

              {guarantorError && (
                <div className="alert alert-error">
                  {guarantorError}
                </div>
              )}

              <div
                style={{
                  display: "flex",
                  gap: "12px",
                  marginTop: "20px",
                  flexWrap: "wrap"
                }}
              >
                <button
                  type="submit"
                  className="btn btn-primary"
                  disabled={savingGuarantors}
                >
                  <Save size={16} />
                  {savingGuarantors
                    ? "Saving..."
                    : "Save Guarantor Details"}
                </button>

                <button
                  type="button"
                  className="btn btn-outline"
                  onClick={handleCancelGuarantorEdit}
                  disabled={savingGuarantors}
                >
                  <X size={16} />
                  Cancel
                </button>
              </div>
            </form>
          </div>
        )}
      </section>

      {/* DOCUMENT STATUS AND REPLACEMENT */}
      <section className="panel" id="documents">
        <div className="panel-heading">
          <div>
            <h3>
              <FileText size={20} /> My loan documents
            </h3>
            <p>
              View your uploaded documents and their verification status.
              Replace only documents flagged by your agent.
            </p>
          </div>
        </div>

        {loading ? (
          <p>Loading documents...</p>
        ) : loans.length === 0 ? (
          <div className="empty-state">
            No loan application found.
          </div>
        ) : (
          <div className="document-loan-list">
            {loans.map((loan) => {
              const loanDocuments = documents[loan.id] || [];
              const loadError = documentErrors[loan.id];

              const uploadedCount =
                getUploadedDocumentCount(loanDocuments);

              return (
                <div className="document-loan-card" key={loan.id}>
                  <div className="document-loan-heading">
                    <div>
                      <h4>Loan FB-{loan.id}</h4>
                      <p>
                        {money(loan.loanAmount)} · {loan.loanTenure} months
                      </p>
                    </div>

                    <StatusBadge status={loan.status} />
                  </div>

                  {loadError ? (
                    <div className="alert alert-error">
                      Could not load documents for FB-{loan.id}: {loadError}
                    </div>
                  ) : (
                    <>
                      <div className="uploaded-document-list">
                        {documentTypes.map((type) => {
                          const uploadedDocument =
                            loanDocuments.find(
                              (document) =>
                                String(
                                  document.documentType || ""
                                ).toUpperCase() === type.value
                            );

                          const documentId = uploadedDocument?.id;

                          const documentStatus = String(
                            uploadedDocument?.verificationStatus || ""
                          ).toUpperCase();

                          const isFlagged =
                            documentStatus === "FLAGGED";

                          const selectedReplacement =
                            replacementFiles[documentId];

                          return (
                            <div
                              className="uploaded-document"
                              key={type.value}
                            >
                              <div className="uploaded-document-name">
                                <FileText size={16} />
                                <span>{type.label}</span>
                              </div>

                              {uploadedDocument ? (
                                <div className="uploaded-document-details">
                                  <p>
                                    {uploadedDocument.documentName ||
                                      "Document uploaded"}
                                  </p>

                                  <StatusBadge
                                    status={
                                      uploadedDocument.verificationStatus ||
                                      "UPLOADED"
                                    }
                                  />

                                  {uploadedDocument.verificationMessage && (
                                    <p className="document-message">
                                      {uploadedDocument.verificationMessage}
                                    </p>
                                  )}

                                  {uploadedDocument.agentRemarks && (
                                    <p className="document-message">
                                      <AlertCircle size={15} />
                                      Agent remarks: {uploadedDocument.agentRemarks}
                                    </p>
                                  )}

                                  {isFlagged && (
                                    <div className="document-replacement-box">
                                      <p>
                                        <strong>
                                          Your agent has flagged this document.
                                        </strong>
                                      </p>

                                      <p>
                                        Please upload a corrected version of
                                        this document only.
                                      </p>

                                      <label
                                        htmlFor={`replace-document-${documentId}`}
                                      >
                                        Select corrected {type.label}
                                      </label>

                                      <input
                                        id={`replace-document-${documentId}`}
                                        type="file"
                                        accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png"
                                        disabled={replacingDocumentId !== null}
                                        onChange={(e) =>
                                          handleReplacementFileChange(
                                            documentId,
                                            e.target.files?.[0] || null,
                                            e.target
                                          )
                                        }
                                      />

                                      <small>
                                        PDF, JPG or PNG. Maximum 5 MB.
                                      </small>

                                      {selectedReplacement && (
                                        <p className="selected-file-name">
                                          <FileText size={15} />
                                          {selectedReplacement.name}
                                        </p>
                                      )}

                                      {replacementErrors[documentId] && (
                                        <div className="alert alert-error">
                                          {replacementErrors[documentId]}
                                        </div>
                                      )}

                                      {replacementMessages[documentId] && (
                                        <div className="alert alert-success">
                                          {replacementMessages[documentId]}
                                        </div>
                                      )}

                                      <button
                                        type="button"
                                        className="btn btn-primary"
                                        disabled={
                                          !selectedReplacement ||
                                          replacingDocumentId !== null
                                        }
                                        onClick={() =>
                                          handleReplaceDocument(
                                            documentId,
                                            loan.id
                                          )
                                        }
                                      >
                                        <Upload size={16} />
                                        {replacingDocumentId === documentId
                                          ? "Replacing..."
                                          : "Replace Document"}
                                      </button>
                                    </div>
                                  )}
                                </div>
                              ) : (
                                <span>Not uploaded</span>
                              )}
                            </div>
                          );
                        })}
                      </div>

                      <p className="form-note">
                        Documents uploaded: {uploadedCount} / 5
                      </p>
                    </>
                  )}
                </div>
              );
            })}
          </div>
        )}

        <p className="form-note">
          Basic file-format checks do not confirm document authenticity.
          Agent verification is still required.
        </p>
      </section>

      {/* PAYMENT RECORDS */}
      <section className="panel" id="payments">
        <div className="panel-heading">
          <div>
            <h3>Payment records</h3>
            <p>
              Payment entries currently recorded against your loans.
            </p>
          </div>
        </div>

        {payments.length ? (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Payment ID</th>
                  <th>Loan</th>
                  <th>Amount</th>
                  <th>Status</th>
                  <th>Date</th>
                  <th>Transaction ID</th>
                </tr>
              </thead>

              <tbody>
                {payments.map((payment, index) => (
                  <tr key={payment.id || index}>
                    <td>{payment.id || "—"}</td>

                    <td>
                      {payment.loanApplication?.id
                        ? `FB-${payment.loanApplication.id}`
                        : "—"}
                    </td>

                    <td>{money(payment.amount)}</td>

                    <td>
                      <StatusBadge status={payment.status} />
                    </td>

                    <td>
                      {payment.paymentDate
                        ? new Date(
                            payment.paymentDate
                          ).toLocaleDateString()
                        : "Not paid"}
                    </td>

                    <td>{payment.transactionId || "—"}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="empty-state">
            No payment records found.
          </div>
        )}

        <p className="form-note">
          This section displays backend payment records. EMI transactions
          are verified by the Razorpay repayment integration.
        </p>
      </section>

      {/* EMI REPAYMENT SCHEDULE */}
      <section className="panel" id="emi-schedule">
        <div className="panel-heading">
          <div>
            <h3>My EMI repayment schedule</h3>
            <p>
              Pay your EMI securely using Razorpay. Payment becomes
              available three days before the installment due date.
            </p>
          </div>

          <button
            type="button"
            className="btn btn-outline"
            onClick={loadEmiSchedules}
            disabled={emiLoading || payingEmiId !== null}
          >
            <RefreshCw size={16} />
            Refresh EMI
          </button>
        </div>

        {emiPaymentMessage && (
          <div className="alert alert-success">
            {emiPaymentMessage}
          </div>
        )}

        {emiPaymentError && (
          <div className="alert alert-error">
            {emiPaymentError}
          </div>
        )}

        {emiLoading ? (
          <p>Loading EMI schedules...</p>
        ) : emiError ? (
          <div className="alert alert-error">{emiError}</div>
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
                  <th>Outstanding</th>
                  <th>Status</th>
                  <th>Action</th>
                </tr>
              </thead>

              <tbody>
                {emiSchedules.map((emi) => {
                  const totalPayable = Number(emi.totalPayable || 0);
                  const paidAmount = Number(emi.paidAmount || 0);

                  const outstanding = Math.max(
                    0,
                    totalPayable - paidAmount
                  );

                  const status = String(
                    emi.status || ""
                  ).toUpperCase();

                  const {
                    paymentWindowOpen,
                    paymentStartDate
                  } = getEmiPaymentWindow(emi.dueDate);

                  const canPay =
                    [
                      "PENDING",
                      "OVERDUE",
                      "PARTIALLY_PAID"
                    ].includes(status) &&
                    paymentWindowOpen &&
                    outstanding > 0;

                  const isPaying = payingEmiId === emi.id;

                  return (
                    <tr key={emi.id}>
                      <td>FB-{emi.loanId}</td>

                      <td>#{emi.installmentNumber}</td>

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
                      <td>{money(paidAmount)}</td>

                      <td>
                        <strong>{money(outstanding)}</strong>
                      </td>

                      <td>
                        <StatusBadge status={emi.status} />
                      </td>

                      <td>
                        {status === "PAID" || outstanding <= 0 ? (
                          <span className="form-note">Paid</span>
                        ) : canPay ? (
                          <button
                            type="button"
                            className="btn btn-primary"
                            disabled={payingEmiId !== null}
                            onClick={() => handlePayEmi(emi)}
                          >
                            {isPaying ? (
                              "Processing..."
                            ) : (
                              <>
                                <CreditCard size={16} />
                                Pay EMI
                              </>
                            )}
                          </button>
                        ) : (
                          <span className="form-note">
                            {paymentWindowOpen
                              ? "Payment unavailable"
                              : paymentStartDate
                                ? `Available from ${paymentStartDate.toLocaleDateString("en-IN")}`
                                : "Due date unavailable"}
                          </span>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="empty-state">
            No EMI schedules available yet. Your repayment schedule
            will appear after your loan is disbursed.
          </div>
        )}

        <p className="form-note">
          EMI payments are processed through Razorpay. An installment
          is marked paid only after successful backend payment verification.
        </p>
      </section>
    </DashboardLayout>
  );
}
