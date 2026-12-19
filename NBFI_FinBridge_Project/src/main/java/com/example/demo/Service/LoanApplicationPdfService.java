
package com.example.demo.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.springframework.stereotype.Service;

import com.example.demo.Entity.Agent;
import com.example.demo.Entity.Customer;
import com.example.demo.Entity.CustomerBankAccount;
import com.example.demo.Entity.LoanApplication;
import com.example.demo.Entity.User;

@Service
public class LoanApplicationPdfService {

    public byte[] generateApplicationPdf(
            LoanApplication loan,
            CustomerBankAccount bankAccount) {

        try (PDDocument document = new PDDocument()) {

            PdfWriter writer = new PdfWriter(document);

            Customer customer = loan.getCustomer();
            Agent agent = loan.getAgent();

            User customerUser = customer != null ? customer.getUser() : null;
            User agentUser = agent != null ? agent.getUser() : null;

            writer.title("FINBRIDGE - LOAN APPLICATION");

            writer.line("Application ID: " + value(loan.getId()));
            writer.line("Application Date: " + value(loan.getApplicationDate()));
            writer.line("Application Status: " + value(loan.getStatus()));
            writer.line("");

            // 1. CUSTOMER DETAILS
            writer.heading("1. CUSTOMER DETAILS");

            writer.line("Customer ID: " +
                    value(customer != null ? customer.getId() : null));

            writer.line("Full Name: " +
                    value(customerUser != null ? customerUser.getName() : null));

            writer.line("Email: " +
                    value(customerUser != null ? customerUser.getEmail() : null));

            writer.line("Phone: " +
                    value(customer != null ? customer.getPhone() : null));

            writer.line("Date of Birth: " + value(loan.getDateOfBirth()));

            writer.line("Address: " +
                    value(customer != null ? customer.getAddress() : null));

            writer.line("Application Address: " + value(loan.getApplicationAddress()));
            writer.line("City: " + value(loan.getApplicationCity()));
            writer.line("State: " + value(loan.getApplicationState()));
            writer.line("PIN Code: " + value(loan.getPinCode()));

            writer.line("PAN: " +
                    value(customer != null ? customer.getPanNumber() : null));

            writer.line("Aadhaar: " +
                    maskAadhaar(customer != null ? customer.getAadhaarNumber() : null));

            writer.line("");

            // 2. EMPLOYMENT DETAILS
            writer.heading("2. EMPLOYMENT DETAILS");

            writer.line("Employment Type: " + value(loan.getEmploymentType()));
            writer.line("Employer / Business: " + value(loan.getEmployerName()));
            writer.line("Monthly Income: " + money(loan.getMonthlyIncome()));
            writer.line("Work Experience: " +
                    value(loan.getWorkExperienceYears()) + " years");
            writer.line("Existing Monthly EMI: " + money(loan.getExistingMonthlyEmi()));

            writer.line("");

            // 3. LOAN DETAILS
            writer.heading("3. LOAN DETAILS");

            writer.line("Loan Category: " + value(loan.getLoanCategory()));
            writer.line("Requested Loan Amount: " + money(loan.getLoanAmount()));
            writer.line("Loan Tenure: " + value(loan.getLoanTenure()) + " months");
            writer.line("Loan Purpose: " + value(loan.getLoanPurpose()));
            writer.line("Repayment Method: " + value(loan.getRepaymentMethod()));
            writer.line("Annual Interest Rate: " +
                    value(loan.getAnnualInterestRate()) + "%");

            writer.line("");

            // 4. BANK ACCOUNT DETAILS
            writer.heading("4. BANK ACCOUNT DETAILS");

            if (bankAccount != null) {

                writer.line("Account Holder: " +
                        value(bankAccount.getAccountHolderName()));

                writer.line("Bank Name: " +
                        value(bankAccount.getBankName()));

                writer.line("Account Number: " +
                        maskAccount(bankAccount.getAccountNumber()));

                writer.line("IFSC Code: " +
                        value(bankAccount.getIfscCode()));

                writer.line("Account Type: " +
                        value(bankAccount.getAccountType()));

                writer.line("Verification Status: " +
                        value(bankAccount.getVerificationStatus()));

            } else {
                writer.line("Bank account details are not available.");
            }

            writer.line("");

            // 5. GUARANTOR 1 DETAILS
            writer.heading("5. GUARANTOR 1 DETAILS");

            writer.line("Name: " + value(loan.getGuarantor1Name()));
            writer.line("Relationship: " + value(loan.getGuarantor1Relationship()));
            writer.line("Phone: " + value(loan.getGuarantor1Phone()));
            writer.line("Email: " + value(loan.getGuarantor1Email()));
            writer.line("Address: " + value(loan.getGuarantor1Address()));
            writer.line("Occupation: " + value(loan.getGuarantor1Occupation()));
            writer.line("Monthly Income: " + money(loan.getGuarantor1MonthlyIncome()));

            writer.line("");

            // 6. GUARANTOR 2 DETAILS
            writer.heading("6. GUARANTOR 2 DETAILS");

            writer.line("Name: " + value(loan.getGuarantor2Name()));
            writer.line("Relationship: " + value(loan.getGuarantor2Relationship()));
            writer.line("Phone: " + value(loan.getGuarantor2Phone()));
            writer.line("Email: " + value(loan.getGuarantor2Email()));
            writer.line("Address: " + value(loan.getGuarantor2Address()));
            writer.line("Occupation: " + value(loan.getGuarantor2Occupation()));
            writer.line("Monthly Income: " + money(loan.getGuarantor2MonthlyIncome()));

            writer.line("");

            // 7. ASSIGNED AGENT DETAILS
            writer.heading("7. ASSIGNED AGENT DETAILS");

            if (agent != null) {

                writer.line("Agent ID: " + value(agent.getId()));

                writer.line("Agent Name: " +
                        value(agentUser != null ? agentUser.getName() : null));

                writer.line("Agent Code: " + value(agent.getEmployeeId()));

                writer.line("Email: " +
                        value(agentUser != null ? agentUser.getEmail() : null));

                writer.line("Phone: " + value(agent.getPhone()));
                writer.line("Branch: " + value(agent.getBranch()));

            } else {
                writer.line("No agent has been assigned yet.");
            }

            writer.line("");

            writer.line("This document is generated electronically by FinBridge.");
            writer.line("Please contact FinBridge for any corrections to this application.");

            writer.closeCurrentPage();

            ByteArrayOutputStream output = new ByteArrayOutputStream();

            document.save(output);

            return output.toByteArray();

        } catch (IOException ex) {

            throw new RuntimeException(
                    "Unable to generate loan application PDF.", ex
            );
        }
    }

    private String value(Object value) {
        return value == null ? "Not provided" : value.toString();
    }

    private String money(BigDecimal amount) {
        return amount == null
                ? "Not provided"
                : "INR " + amount.toPlainString();
    }

    private String maskAccount(String accountNumber) {

        if (accountNumber == null || accountNumber.isBlank()) {
            return "Not provided";
        }

        int visible = Math.min(4, accountNumber.length());

        return "X".repeat(accountNumber.length() - visible)
                + accountNumber.substring(accountNumber.length() - visible);
    }

    private String maskAadhaar(String aadhaar) {

        if (aadhaar == null || aadhaar.isBlank()) {
            return "Not provided";
        }

        int visible = Math.min(4, aadhaar.length());

        return "XXXX XXXX "
                + aadhaar.substring(aadhaar.length() - visible);
    }

    private static class PdfWriter {

        private final PDDocument document;
        private PDPageContentStream content;
        private float y;

        PdfWriter(PDDocument document) throws IOException {
            this.document = document;
            newPage();
        }

        void title(String text) throws IOException {

            ensureSpace(35);

            content.beginText();
            content.setFont(PDType1Font.HELVETICA_BOLD, 18);
            content.newLineAtOffset(50, y);
            content.showText(clean(text));
            content.endText();

            y -= 35;
        }

        void heading(String text) throws IOException {

            ensureSpace(30);

            content.beginText();
            content.setFont(PDType1Font.HELVETICA_BOLD, 12);
            content.newLineAtOffset(50, y);
            content.showText(clean(text));
            content.endText();

            y -= 20;
        }

        void line(String text) throws IOException {

            String safeText = clean(text);
            int maxLength = 90;

            if (safeText.length() > maxLength) {

                for (int i = 0; i < safeText.length(); i += maxLength) {

                    writeSingleLine(
                            safeText.substring(
                                    i,
                                    Math.min(i + maxLength, safeText.length())
                            )
                    );
                }

            } else {
                writeSingleLine(safeText);
            }
        }

        private void writeSingleLine(String text) throws IOException {

            ensureSpace(20);

            content.beginText();
            content.setFont(PDType1Font.HELVETICA, 10);
            content.newLineAtOffset(50, y);
            content.showText(text);
            content.endText();

            y -= 15;
        }

        private void ensureSpace(float required) throws IOException {

            if (y < 55 + required) {
                closeCurrentPage();
                newPage();
            }
        }

        private void newPage() throws IOException {

            PDPage page = new PDPage(PDRectangle.A4);

            document.addPage(page);

            content = new PDPageContentStream(document, page);

            y = 790;
        }

        void closeCurrentPage() throws IOException {

            if (content != null) {
                content.close();
                content = null;
            }
        }

        private String clean(String text) {
            return text.replaceAll("[^\\x20-\\x7E]", " ");
        }
    }
}
