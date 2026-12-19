
import { useState } from "react";
import api, { getErrorMessage } from "../api";

const initialLoanData = {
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
    ifscCode: "",
    accountType: "",

    // Guarantor 1
    guarantor1Name: "",
    guarantor1Relationship: "",
    guarantor1Phone: "",
    guarantor1Email: "",
    guarantor1Address: "",
    guarantor1Occupation: "",
    guarantor1MonthlyIncome: "",

    // Guarantor 2
    guarantor2Name: "",
    guarantor2Relationship: "",
    guarantor2Phone: "",
    guarantor2Email: "",
    guarantor2Address: "",
    guarantor2Occupation: "",
    guarantor2MonthlyIncome: ""
};

const initialFiles = {
    aadhaar: null,
    pan: null,
    incomeProof: null,
    addressProof: null,
    bankStatement: null
};

function CustomerLoanApplication({ onSubmitted }) {
    const [loanData, setLoanData] = useState(initialLoanData);
    const [files, setFiles] = useState(initialFiles);
    const [loading, setLoading] = useState(false);
    const [message, setMessage] = useState("");
    const [error, setError] = useState("");

    const handleChange = (e) => {
        const { name, value } = e.target;

        setLoanData((previous) => ({
            ...previous,
            [name]:
                name === "ifscCode"
                    ? value.toUpperCase()
                    : value
        }));
    };

    const handleFileChange = (e) => {
        const { name, files: selectedFiles } = e.target;
        const file = selectedFiles[0];

        if (!file) return;

        const allowedExtensions = /\.(pdf|jpg|jpeg|png)$/i;

        if (!allowedExtensions.test(file.name)) {
            setError("Only PDF, JPG and PNG files are accepted.");
            e.target.value = "";
            return;
        }

        if (file.size > 5 * 1024 * 1024) {
            setError("Each document must not exceed 5 MB.");
            e.target.value = "";
            return;
        }

        setError("");

        setFiles((previous) => ({
            ...previous,
            [name]: file
        }));
    };

    const handleSubmit = async (e) => {
        e.preventDefault();

        setMessage("");
        setError("");

        for (const [documentType, file] of Object.entries(files)) {
            if (!file) {
                setError(
                    "Please upload all five documents. Missing: " +
                    documentType
                );
                return;
            }
        }

        try {
            setLoading(true);

            const formData = new FormData();

            const requestData = {
                ...loanData,

                monthlyIncome: Number(loanData.monthlyIncome),

                workExperienceYears: Number(
                    loanData.workExperienceYears
                ),

                existingMonthlyEmi: Number(
                    loanData.existingMonthlyEmi
                ),

                loanAmount: Number(loanData.loanAmount),

                loanTenure: Number(loanData.loanTenure),

                guarantor1MonthlyIncome: Number(
                    loanData.guarantor1MonthlyIncome
                ),

                guarantor2MonthlyIncome: Number(
                    loanData.guarantor2MonthlyIncome
                ),

                ifscCode: loanData.ifscCode.trim().toUpperCase(),

                accountType: loanData.accountType.toUpperCase()
            };

            formData.append(
                "loan",
                new Blob(
                    [JSON.stringify(requestData)],
                    { type: "application/json" }
                )
            );

            formData.append("aadhaar", files.aadhaar);
            formData.append("pan", files.pan);
            formData.append("incomeProof", files.incomeProof);
            formData.append("addressProof", files.addressProof);
            formData.append("bankStatement", files.bankStatement);

            const response = await api.post(
                "/api/loans/apply",
                formData
            );

            setMessage(
                "Loan application submitted successfully! Application ID: " +
                response.data.id
            );

            setLoanData(initialLoanData);
            setFiles(initialFiles);

            e.target.reset();

            if (onSubmitted) {
                onSubmitted(response.data);
            }

        } catch (err) {
            console.error("LOAN APPLICATION ERROR:", err);
            console.error("LOAN APPLICATION RESPONSE:", err.response?.data);

            setError(
                getErrorMessage(
                    err,
                    "Unable to submit loan application."
                )
            );
        } finally {
            setLoading(false);
        }
    };

    const renderFileInput = (name, label) => (
        <div className="form-group" key={name}>
            <label htmlFor={name}>
                {label} <span>*</span>
            </label>

            <input
                type="file"
                id={name}
                name={name}
                accept=".pdf,.jpg,.jpeg,.png"
                onChange={handleFileChange}
                required
            />

            <small>
                PDF, JPG or PNG. Maximum 5 MB.
            </small>

            {files[name] && (
                <p className="selected-file">
                    Selected: {files[name].name}
                </p>
            )}
        </div>
    );

    return (
        <div className="loan-application-container">
            <h2>Apply for a Loan</h2>

            <p>
                Complete your loan details, provide two guarantors'
                information and upload all five required documents.
            </p>

            {message && (
                <div className="success-message">
                    {message}
                </div>
            )}

            {error && (
                <div className="error-message">
                    {error}
                </div>
            )}

            <form onSubmit={handleSubmit}>

                {/* PERSONAL DETAILS */}
                <h3>1. Personal Details</h3>

                <div className="form-group">
                    <label>Date of Birth *</label>
                    <input
                        type="date"
                        name="dateOfBirth"
                        value={loanData.dateOfBirth}
                        onChange={handleChange}
                        required
                    />
                </div>

                <div className="form-group">
                    <label>Address *</label>
                    <input
                        type="text"
                        name="applicationAddress"
                        value={loanData.applicationAddress}
                        onChange={handleChange}
                        required
                    />
                </div>

                <div className="form-group">
                    <label>City *</label>
                    <input
                        type="text"
                        name="applicationCity"
                        value={loanData.applicationCity}
                        onChange={handleChange}
                        required
                    />
                </div>

                <div className="form-group">
                    <label>State *</label>
                    <input
                        type="text"
                        name="applicationState"
                        value={loanData.applicationState}
                        onChange={handleChange}
                        required
                    />
                </div>

                <div className="form-group">
                    <label>PIN Code *</label>
                    <input
                        type="text"
                        name="pinCode"
                        value={loanData.pinCode}
                        onChange={handleChange}
                        maxLength="6"
                        pattern="[0-9]{6}"
                        required
                    />
                </div>

                <hr />

                {/* EMPLOYMENT DETAILS */}
                <h3>2. Employment Details</h3>

                <div className="form-group">
                    <label>Employment Type *</label>
                    <select
                        name="employmentType"
                        value={loanData.employmentType}
                        onChange={handleChange}
                        required
                    >
                        <option value="">Select employment type</option>
                        <option value="SALARIED">Salaried</option>
                        <option value="SELF_EMPLOYED">Self Employed</option>
                        <option value="BUSINESS">Business</option>
                    </select>
                </div>

                <div className="form-group">
                    <label>Employer / Business Name *</label>
                    <input
                        type="text"
                        name="employerName"
                        value={loanData.employerName}
                        onChange={handleChange}
                        required
                    />
                </div>

                <div className="form-group">
                    <label>Monthly Income *</label>
                    <input
                        type="number"
                        name="monthlyIncome"
                        value={loanData.monthlyIncome}
                        onChange={handleChange}
                        min="1"
                        required
                    />
                </div>

                <div className="form-group">
                    <label>Work Experience (Years) *</label>
                    <input
                        type="number"
                        name="workExperienceYears"
                        value={loanData.workExperienceYears}
                        onChange={handleChange}
                        min="0"
                        required
                    />
                </div>

                <div className="form-group">
                    <label>Existing Monthly EMI *</label>
                    <input
                        type="number"
                        name="existingMonthlyEmi"
                        value={loanData.existingMonthlyEmi}
                        onChange={handleChange}
                        min="0"
                        required
                    />
                </div>

                <hr />

                {/* LOAN DETAILS */}
                <h3>3. Loan Details</h3>

                <div className="form-group">
                    <label>Loan Category *</label>
                    <select
                        name="loanCategory"
                        value={loanData.loanCategory}
                        onChange={handleChange}
                        required
                    >
                        <option value="">Select loan category</option>
                        <option value="PERSONAL">Personal Loan</option>
                        <option value="HOME">Home Loan</option>
                        <option value="EDUCATION">Education Loan</option>
                        <option value="VEHICLE">Vehicle Loan</option>
                        <option value="BUSINESS">Business Loan</option>
                    </select>
                </div>

                <div className="form-group">
                    <label>Loan Amount *</label>
                    <input
                        type="number"
                        name="loanAmount"
                        value={loanData.loanAmount}
                        onChange={handleChange}
                        min="1"
                        required
                    />
                </div>

                <div className="form-group">
                    <label>Loan Tenure (Months) *</label>
                    <input
                        type="number"
                        name="loanTenure"
                        value={loanData.loanTenure}
                        onChange={handleChange}
                        min="1"
                        max="360"
                        required
                    />
                </div>

                <div className="form-group">
                    <label>Loan Purpose *</label>
                    <textarea
                        name="loanPurpose"
                        value={loanData.loanPurpose}
                        onChange={handleChange}
                        required
                    />
                </div>

                <div className="form-group">
                    <label>Repayment Method *</label>
                    <select
                        name="repaymentMethod"
                        value={loanData.repaymentMethod}
                        onChange={handleChange}
                        required
                    >
                        <option value="">Select repayment method</option>
                        <option value="EMI">Monthly EMI</option>
                        <option value="AUTO_DEBIT">Auto Debit</option>
                        <option value="BANK_TRANSFER">Bank Transfer</option>
                    </select>
                </div>

                <hr />

                {/* BANK DETAILS */}
                <h3>4. Bank Account Details</h3>

                <div className="form-group">
                    <label>Account Holder Name *</label>
                    <input
                        type="text"
                        name="accountHolderName"
                        value={loanData.accountHolderName}
                        onChange={handleChange}
                        required
                    />
                </div>

                <div className="form-group">
                    <label>Bank Name *</label>
                    <input
                        type="text"
                        name="bankName"
                        value={loanData.bankName}
                        onChange={handleChange}
                        required
                    />
                </div>

                <div className="form-group">
                    <label>Account Number *</label>
                    <input
                        type="text"
                        name="accountNumber"
                        value={loanData.accountNumber}
                        onChange={handleChange}
                        minLength="9"
                        maxLength="18"
                        pattern="[0-9]{9,18}"
                        required
                    />
                </div>

                <div className="form-group">
                    <label>IFSC Code *</label>
                    <input
                        type="text"
                        name="ifscCode"
                        value={loanData.ifscCode}
                        onChange={handleChange}
                        maxLength="11"
                        pattern="[A-Za-z]{4}0[A-Za-z0-9]{6}"
                        placeholder="Example: SBIN0001234"
                        required
                    />
                </div>

                <div className="form-group">
                    <label>Account Type *</label>
                    <select
                        name="accountType"
                        value={loanData.accountType}
                        onChange={handleChange}
                        required
                    >
                        <option value="">Select account type</option>
                        <option value="SAVINGS">Savings</option>
                        <option value="CURRENT">Current</option>
                    </select>
                </div>

                <hr />

                {/* GUARANTOR 1 */}
                <h3>5. Guarantor 1 Details</h3>

                <div className="form-group">
                    <label>Full Name *</label>
                    <input
                        type="text"
                        name="guarantor1Name"
                        value={loanData.guarantor1Name}
                        onChange={handleChange}
                        required
                    />
                </div>

                <div className="form-group">
                    <label>Relationship with Applicant *</label>
                    <input
                        type="text"
                        name="guarantor1Relationship"
                        value={loanData.guarantor1Relationship}
                        onChange={handleChange}
                        required
                    />
                </div>

                <div className="form-group">
                    <label>Phone Number *</label>
                    <input
                        type="tel"
                        name="guarantor1Phone"
                        value={loanData.guarantor1Phone}
                        onChange={handleChange}
                        pattern="[0-9]{10}"
                        maxLength="10"
                        required
                    />
                </div>

                <div className="form-group">
                    <label>Email</label>
                    <input
                        type="email"
                        name="guarantor1Email"
                        value={loanData.guarantor1Email}
                        onChange={handleChange}
                    />
                </div>

                <div className="form-group">
                    <label>Address *</label>
                    <textarea
                        name="guarantor1Address"
                        value={loanData.guarantor1Address}
                        onChange={handleChange}
                        required
                    />
                </div>

                <div className="form-group">
                    <label>Occupation *</label>
                    <input
                        type="text"
                        name="guarantor1Occupation"
                        value={loanData.guarantor1Occupation}
                        onChange={handleChange}
                        required
                    />
                </div>

                <div className="form-group">
                    <label>Monthly Income *</label>
                    <input
                        type="number"
                        name="guarantor1MonthlyIncome"
                        value={loanData.guarantor1MonthlyIncome}
                        onChange={handleChange}
                        min="0"
                        required
                    />
                </div>

                <hr />

                {/* GUARANTOR 2 */}
                <h3>6. Guarantor 2 Details</h3>

                <div className="form-group">
                    <label>Full Name *</label>
                    <input
                        type="text"
                        name="guarantor2Name"
                        value={loanData.guarantor2Name}
                        onChange={handleChange}
                        required
                    />
                </div>

                <div className="form-group">
                    <label>Relationship with Applicant *</label>
                    <input
                        type="text"
                        name="guarantor2Relationship"
                        value={loanData.guarantor2Relationship}
                        onChange={handleChange}
                        required
                    />
                </div>

                <div className="form-group">
                    <label>Phone Number *</label>
                    <input
                        type="tel"
                        name="guarantor2Phone"
                        value={loanData.guarantor2Phone}
                        onChange={handleChange}
                        pattern="[0-9]{10}"
                        maxLength="10"
                        required
                    />
                </div>

                <div className="form-group">
                    <label>Email</label>
                    <input
                        type="email"
                        name="guarantor2Email"
                        value={loanData.guarantor2Email}
                        onChange={handleChange}
                    />
                </div>

                <div className="form-group">
                    <label>Address *</label>
                    <textarea
                        name="guarantor2Address"
                        value={loanData.guarantor2Address}
                        onChange={handleChange}
                        required
                    />
                </div>

                <div className="form-group">
                    <label>Occupation *</label>
                    <input
                        type="text"
                        name="guarantor2Occupation"
                        value={loanData.guarantor2Occupation}
                        onChange={handleChange}
                        required
                    />
                </div>

                <div className="form-group">
                    <label>Monthly Income *</label>
                    <input
                        type="number"
                        name="guarantor2MonthlyIncome"
                        value={loanData.guarantor2MonthlyIncome}
                        onChange={handleChange}
                        min="0"
                        required
                    />
                </div>

                <hr />

                {/* DOCUMENT UPLOAD */}
                <h3>7. Upload Required Documents</h3>

                <p>
                    All five documents are mandatory. Each file
                    must be PDF, JPG or PNG and maximum 5 MB.
                </p>

                {renderFileInput("aadhaar", "Aadhaar Card")}
                {renderFileInput("pan", "PAN Card")}
                {renderFileInput("incomeProof", "Income Proof")}
                {renderFileInput("addressProof", "Address Proof")}
                {renderFileInput("bankStatement", "Bank Statement")}

                <button
                    type="submit"
                    disabled={loading}
                    className="submit-button"
                >
                    {loading
                        ? "Submitting Application..."
                        : "Submit Loan Application"}
                </button>

            </form>
        </div>
    );
}

export default CustomerLoanApplication;