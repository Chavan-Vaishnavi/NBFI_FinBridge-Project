
package com.example.demo.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.Entity.Customer;
import com.example.demo.Entity.LoanApplication;
import com.example.demo.Entity.LoanDocument;
import com.example.demo.Repository.LoanDocumentRepository;
import com.example.demo.enums.LoanStatus;

@Service
public class LoanDocumentService {

    private static final Logger logger =
            LoggerFactory.getLogger(LoanDocumentService.class);

    private final LoanDocumentRepository documentRepository;
    private final LoanService loanService;
    private final CurrentUserService currentUserService;
    private final NotificationService notificationService;
    private final EmailNotificationService emailNotificationService;

    @Value("${app.upload.dir:uploads/loan-documents}")
    private String uploadDirectory;

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "AADHAAR",
            "PAN",
            "INCOME_PROOF",
            "ADDRESS_PROOF",
            "BANK_STATEMENT"
    );

    private static final Set<String> REQUIRED_DOCUMENT_TYPES = Set.of(
            "AADHAAR",
            "PAN",
            "INCOME_PROOF",
            "ADDRESS_PROOF",
            "BANK_STATEMENT"
    );

    public LoanDocumentService(
            LoanDocumentRepository documentRepository,
            LoanService loanService,
            CurrentUserService currentUserService,
            NotificationService notificationService,
            EmailNotificationService emailNotificationService) {

        this.documentRepository = documentRepository;
        this.loanService = loanService;
        this.currentUserService = currentUserService;
        this.notificationService = notificationService;
        this.emailNotificationService = emailNotificationService;
    }

    // CUSTOMER: UPLOAD SINGLE DOCUMENT

    @Transactional
    public LoanDocument uploadDocument(
            Long loanId,
            String documentType,
            MultipartFile file) {

        Customer customer = currentUserService.getCurrentCustomer();
        LoanApplication loan = loanService.getLoanById(loanId);

        checkCustomerOwnership(loan, customer);

        String type = documentType == null
                ? "" : documentType.trim().toUpperCase();

        if (!ALLOWED_TYPES.contains(type)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid document type."
            );
        }

        validateUploadedFile(file);

        Path destination = null;

        try {
            byte[] fileBytes = file.getBytes();
            String extension = getValidExtension(fileBytes);

            String storedFileName = UUID.randomUUID() + extension;

            Path directory = Paths.get(uploadDirectory)
                    .toAbsolutePath().normalize();

            Files.createDirectories(directory);

            destination = directory.resolve(storedFileName).normalize();

            if (!destination.startsWith(directory)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid file path."
                );
            }

            Files.write(destination, fileBytes);

            LoanDocument document = new LoanDocument();

            document.setLoanApplication(loan);
            document.setDocumentName(type + extension.toUpperCase());
            document.setDocumentType(type);
            document.setFilePath(destination.toString());
            document.setVerificationStatus("AUTO_VERIFIED");

            document.setVerificationMessage(
                    "Basic file format and signature checks passed. " +
                    "Manual agent verification is still required."
            );

            return documentRepository.saveAndFlush(document);

        } catch (IOException ex) {

            deleteFileIfExists(destination);

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to save uploaded document."
            );

        } catch (RuntimeException ex) {

            deleteFileIfExists(destination);
            throw ex;
        }
    }

    // CUSTOMER: REPLACE FLAGGED DOCUMENT

    @Transactional
    public LoanDocument replaceFlaggedDocument(
            Long documentId,
            MultipartFile file) {

        Customer customer = currentUserService.getCurrentCustomer();

        LoanDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Document not found."
                ));

        LoanApplication loan = document.getLoanApplication();

        checkCustomerOwnership(loan, customer);

        if (!"FLAGGED".equals(document.getVerificationStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only flagged documents can be replaced."
            );
        }

        validateUploadedFile(file);

        Path newDestination = null;

        Path oldDestination = document.getFilePath() == null
                ? null : Paths.get(document.getFilePath());

        try {
            byte[] fileBytes = file.getBytes();
            String extension = getValidExtension(fileBytes);

            String storedFileName = UUID.randomUUID() + extension;

            Path directory = Paths.get(uploadDirectory)
                    .toAbsolutePath().normalize();

            Files.createDirectories(directory);

            newDestination = directory.resolve(storedFileName).normalize();

            if (!newDestination.startsWith(directory)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid file path."
                );
            }

            Files.write(newDestination, fileBytes);

            document.setDocumentName(
                    document.getDocumentType() + extension.toUpperCase()
            );

            document.setFilePath(newDestination.toString());

            document.setVerificationStatus("PENDING");

            document.setVerificationMessage(
                    "Corrected document uploaded successfully. " +
                    "Waiting for agent review."
            );

            document.setAgentRemarks(null);
            document.setUploadedAt(java.time.LocalDateTime.now());

            LoanDocument savedDocument =
                    documentRepository.saveAndFlush(document);

            // Delete the old file only after the new file is saved.
            if (oldDestination != null) {
                deleteFileIfExists(oldDestination);
            }

            logger.info(
                    "Document {} replaced successfully for loan {}",
                    documentId,
                    loan.getId()
            );

            notifyDocumentReplacement(loan, savedDocument);

            return savedDocument;

        } catch (IOException ex) {

            deleteFileIfExists(newDestination);

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to replace document."
            );

        } catch (RuntimeException ex) {

            deleteFileIfExists(newDestination);
            throw ex;
        }
    }

    // COMMON: VALIDATE CUSTOMER OWNERSHIP

    private void checkCustomerOwnership(
            LoanApplication loan,
            Customer customer) {

        if (loan == null ||
                customer == null ||
                loan.getCustomer() == null ||
                loan.getCustomer().getId() == null ||
                customer.getId() == null ||
                !loan.getCustomer().getId().equals(customer.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to access this loan."
            );
        }
    }

    // COMMON: VALIDATE UPLOADED FILE

    private void validateUploadedFile(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please select a document."
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "File size must not exceed 5 MB."
            );
        }
    }

    // NOTIFICATION: DOCUMENT REPLACED

    private void notifyDocumentReplacement(
            LoanApplication loan,
            LoanDocument document) {

        Customer customer = loan.getCustomer();

        if (customer == null || customer.getUser() == null) {
            return;
        }

        String message =
                "Your corrected " +
                document.getDocumentType() +
                " document for loan application ID " +
                loan.getId() +
                " has been uploaded and is waiting for agent review.";

        try {
            notificationService.sendNotification(
                    customer.getUser(),
                    message
            );

        } catch (Exception e) {
            logger.error(
                    "Failed to send replacement in-app notification.",
                    e
            );
        }

        try {
            String email = customer.getUser().getEmail();

            if (email != null && !email.isBlank()) {
                emailNotificationService.sendEmail(
                        email,
                        "FinBridge - Corrected Document Uploaded",
                        "Dear " + customer.getUser().getName() + ",\n\n" +
                        message +
                        "\n\nRegards,\nFinBridge Team"
                );
            }

        } catch (Exception e) {
            logger.error(
                    "Failed to send replacement email.",
                    e
            );
        }
    }

    // CUSTOMER: UPLOAD ALL FIVE DOCUMENTS

    @Transactional
    public List<LoanDocument> uploadRequiredDocuments(
            Long loanId,
            MultipartFile aadhaar,
            MultipartFile pan,
            MultipartFile incomeProof,
            MultipartFile addressProof,
            MultipartFile bankStatement) {

        Customer customer = currentUserService.getCurrentCustomer();
        LoanApplication loan = loanService.getLoanById(loanId);

        checkCustomerOwnership(loan, customer);

        Map<String, MultipartFile> files = new LinkedHashMap<>();

        files.put("AADHAAR", aadhaar);
        files.put("PAN", pan);
        files.put("INCOME_PROOF", incomeProof);
        files.put("ADDRESS_PROOF", addressProof);
        files.put("BANK_STATEMENT", bankStatement);

        Map<String, byte[]> fileBytes = new LinkedHashMap<>();
        Map<String, String> extensions = new LinkedHashMap<>();

        try {
            for (Map.Entry<String, MultipartFile> entry : files.entrySet()) {

                String type = entry.getKey();
                MultipartFile file = entry.getValue();

                validateUploadedFile(file);

                byte[] bytes = file.getBytes();

                fileBytes.put(type, bytes);
                extensions.put(type, getValidExtension(bytes));
            }

        } catch (IOException ex) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to read uploaded documents."
            );
        }

        List<Path> savedPaths = new ArrayList<>();
        List<LoanDocument> documents = new ArrayList<>();

        try {
            Path directory = Paths.get(uploadDirectory)
                    .toAbsolutePath().normalize();

            Files.createDirectories(directory);

            for (String type : files.keySet()) {

                String extension = extensions.get(type);

                Path destination = directory.resolve(
                        UUID.randomUUID() + extension
                ).normalize();

                if (!destination.startsWith(directory)) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Invalid file path."
                    );
                }

                Files.write(destination, fileBytes.get(type));
                savedPaths.add(destination);

                LoanDocument document = new LoanDocument();

                document.setLoanApplication(loan);
                document.setDocumentName(type + extension.toUpperCase());
                document.setDocumentType(type);
                document.setFilePath(destination.toString());
                document.setVerificationStatus("AUTO_VERIFIED");

                document.setVerificationMessage(
                        "Basic file format and signature checks passed. " +
                        "Manual agent verification is still required."
                );

                documents.add(document);
            }

            return documentRepository.saveAllAndFlush(documents);

        } catch (IOException | RuntimeException ex) {

            for (Path path : savedPaths) {
                deleteFileIfExists(path);
            }

            if (ex instanceof RuntimeException) {
                throw (RuntimeException) ex;
            }

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to save uploaded documents."
            );
        }
    }

    // FILE SIGNATURE VALIDATION

    private String getValidExtension(byte[] data) {

        if (data == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid document."
            );
        }

        // PDF
        if (data.length >= 5 &&
                data[0] == 0x25 &&
                data[1] == 0x50 &&
                data[2] == 0x44 &&
                data[3] == 0x46 &&
                data[4] == 0x2D) {

            return ".pdf";
        }

        // PNG
        if (data.length >= 8 &&
                (data[0] & 0xFF) == 0x89 &&
                data[1] == 0x50 &&
                data[2] == 0x4E &&
                data[3] == 0x47 &&
                data[4] == 0x0D &&
                data[5] == 0x0A &&
                data[6] == 0x1A &&
                data[7] == 0x0A) {

            return ".png";
        }

        // JPG
        if (data.length >= 3 &&
                (data[0] & 0xFF) == 0xFF &&
                (data[1] & 0xFF) == 0xD8 &&
                (data[2] & 0xFF) == 0xFF) {

            return ".jpg";
        }

        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Only valid PDF, JPG and PNG files are accepted."
        );
    }

    // CUSTOMER: VIEW OWN DOCUMENTS

    public List<LoanDocument> getDocumentsByLoanId(Long loanId) {

        Customer customer = currentUserService.getCurrentCustomer();
        LoanApplication loan = loanService.getLoanById(loanId);

        checkCustomerOwnership(loan, customer);

        return documentRepository.findByLoanApplication_Id(loanId);
    }

    // CUSTOMER: DELETE OWN DOCUMENT

    @Transactional
    public void deleteDocument(Long id) {

        Customer customer = currentUserService.getCurrentCustomer();

        LoanDocument document = documentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Document not found."
                ));

        LoanApplication loan = document.getLoanApplication();

        checkCustomerOwnership(loan, customer);

        if ("VERIFIED_BY_AGENT".equals(
                document.getVerificationStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A verified document cannot be deleted."
            );
        }

        Path filePath = document.getFilePath() == null
                ? null : Paths.get(document.getFilePath());

        documentRepository.delete(document);

        deleteFileIfExists(filePath);
    }

    // AGENT: CHECK LOAN ASSIGNMENT

    private LoanApplication checkAgentAssignment(
            Long loanId,
            Long agentId) {

        LoanApplication loan = loanService.getLoanById(loanId);

        if (loan.getAgent() == null ||
                loan.getAgent().getId() == null ||
                agentId == null ||
                !loan.getAgent().getId().equals(agentId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This loan is not assigned to you."
            );
        }

        return loan;
    }

    // AGENT: VIEW DOCUMENTS

    public List<LoanDocument> getAgentDocumentsByLoanId(
            Long loanId,
            Long agentId) {

        checkAgentAssignment(loanId, agentId);

        return documentRepository.findByLoanApplication_Id(loanId);
    }

    // AGENT: GET ONE DOCUMENT

    public LoanDocument getAgentDocument(
            Long loanId,
            Long documentId,
            Long agentId) {

        checkAgentAssignment(loanId, agentId);

        LoanDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Document not found."
                ));

        if (document.getLoanApplication() == null ||
                document.getLoanApplication().getId() == null ||
                !document.getLoanApplication().getId().equals(loanId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Document does not belong to this loan."
            );
        }

        return document;
    }

    // AGENT: SECURE DOCUMENT FILE ACCESS

    public Resource getAgentDocumentFile(
            Long loanId,
            Long documentId,
            Long agentId) {

        LoanDocument document =
                getAgentDocument(loanId, documentId, agentId);

        if (document.getFilePath() == null ||
                document.getFilePath().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Document file path is not available."
            );
        }

        try {
            Path directory = Paths.get(uploadDirectory)
                    .toAbsolutePath().normalize();

            Path filePath = Paths.get(document.getFilePath())
                    .toAbsolutePath().normalize();

            if (!filePath.startsWith(directory)) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Invalid document location."
                );
            }

            Resource resource = new UrlResource(filePath.toUri());

            if (!resource.exists() || !resource.isReadable()) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Document file is not available."
                );
            }

            return resource;

        } catch (IOException ex) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to open document."
            );
        }
    }

    // AGENT: VERIFY OR FLAG DOCUMENT

    @Transactional
    public LoanDocument updateAgentDocumentReview(
            Long documentId,
            Long agentId,
            String status,
            String remarks) {

        LoanDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Document not found."
                ));

        if (document.getLoanApplication() == null ||
                document.getLoanApplication().getId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Document is not associated with a loan."
            );
        }

        Long loanId = document.getLoanApplication().getId();

        LoanApplication loan = checkAgentAssignment(loanId, agentId);

        // Normal verification and Admin-returned re-verification.
        if (loan.getStatus() != LoanStatus.PENDING_AGENT_VERIFICATION &&
                loan.getStatus() != LoanStatus.RETURNED_TO_AGENT) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This loan is not available for agent document verification."
            );
        }

        String reviewStatus = status == null
                ? "" : status.trim().toUpperCase();

        if (!reviewStatus.equals("VERIFIED_BY_AGENT") &&
                !reviewStatus.equals("FLAGGED")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Status must be VERIFIED_BY_AGENT or FLAGGED."
            );
        }

        if (reviewStatus.equals("FLAGGED") &&
                (remarks == null || remarks.trim().isEmpty())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please provide remarks when flagging a document."
            );
        }

        document.setVerificationStatus(reviewStatus);

        document.setAgentRemarks(
                remarks == null ? "" : remarks.trim()
        );

        document.setVerificationMessage(
                reviewStatus.equals("VERIFIED_BY_AGENT")
                        ? "Document verified by agent."
                        : "Document flagged by agent. Correction required."
        );

        LoanDocument savedDocument =
                documentRepository.save(document);

        notifyCustomerAboutDocumentReview(
                loan,
                savedDocument,
                reviewStatus,
                remarks
        );

        return savedDocument;
    }

    // NOTIFICATION: CUSTOMER DOCUMENT REVIEW

    private void notifyCustomerAboutDocumentReview(
            LoanApplication loan,
            LoanDocument document,
            String reviewStatus,
            String remarks) {

        Customer customer = loan.getCustomer();

        if (customer == null || customer.getUser() == null) {

            logger.warn(
                    "Customer unavailable for document notification. Loan ID: {}",
                    loan.getId()
            );

            return;
        }

        String message;
        String subject;

        if ("VERIFIED_BY_AGENT".equals(reviewStatus)) {

            message = "Your " + document.getDocumentType()
                    + " document for loan application ID "
                    + loan.getId()
                    + " has been verified by the assigned agent.";

            subject = "FinBridge - Document Verified";

        } else if ("FLAGGED".equals(reviewStatus)) {

            message = "Your " + document.getDocumentType()
                    + " document for loan application ID "
                    + loan.getId()
                    + " requires correction. Agent remarks: "
                    + (remarks == null || remarks.isBlank()
                            ? "No remarks provided."
                            : remarks.trim())
                    + ". Please upload a corrected document.";

            subject = "FinBridge - Document Correction Required";

        } else {
            return;
        }

        try {
            notificationService.sendNotification(
                    customer.getUser(),
                    message
            );

        } catch (Exception e) {

            logger.error(
                    "Failed to create document notification for loan ID {}",
                    loan.getId(),
                    e
            );
        }

        try {
            String customerEmail = customer.getUser().getEmail();

            if (customerEmail != null && !customerEmail.isBlank()) {

                emailNotificationService.sendEmail(
                        customerEmail,
                        subject,
                        "Dear " + customer.getUser().getName() + ",\n\n"
                        + message
                        + "\n\nPlease log in to your FinBridge account "
                        + "for further details.\n\n"
                        + "Regards,\nFinBridge Team"
                );
            }

        } catch (Exception e) {

            logger.error(
                    "Failed to send document review email for loan ID {}",
                    loan.getId(),
                    e
            );
        }
    }

    // AGENT: CHECK ALL REQUIRED DOCUMENTS

    public boolean areAllRequiredDocumentsVerified(
            Long loanId,
            Long agentId) {

        LoanApplication loan = checkAgentAssignment(loanId, agentId);

        if (loan.getStatus() != LoanStatus.PENDING_AGENT_VERIFICATION &&
                loan.getStatus() != LoanStatus.RETURNED_TO_AGENT) {

            return false;
        }

        List<LoanDocument> documents =
                documentRepository.findByLoanApplication_Id(loanId);

        if (documents == null || documents.isEmpty()) {
            return false;
        }

        for (String requiredType : REQUIRED_DOCUMENT_TYPES) {

            boolean verified = documents.stream().anyMatch(document ->

                    requiredType.equals(document.getDocumentType()) &&

                    "VERIFIED_BY_AGENT".equals(
                            document.getVerificationStatus()
                    )
            );

            if (!verified) {
                return false;
            }
        }

        return true;
    }

    // HELPER: DELETE FILE SAFELY

    private void deleteFileIfExists(Path filePath) {

        if (filePath == null) {
            return;
        }

        try {
            Path directory = Paths.get(uploadDirectory)
                    .toAbsolutePath().normalize();

            Path normalizedPath = filePath
                    .toAbsolutePath().normalize();

            if (normalizedPath.startsWith(directory)) {
                Files.deleteIfExists(normalizedPath);
            }

        } catch (IOException ex) {

            logger.warn(
                    "Unable to delete an old document file.",
                    ex
            );
        }
    }
}
