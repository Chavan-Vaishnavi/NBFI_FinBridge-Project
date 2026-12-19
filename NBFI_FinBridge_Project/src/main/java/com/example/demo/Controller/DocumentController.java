
package com.example.demo.Controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.example.demo.Entity.LoanDocument;
import com.example.demo.Service.LoanDocumentService;

@RestController
@RequestMapping("/api/documents")
@CrossOrigin(origins = "http://localhost:5173")
public class DocumentController {

    private final LoanDocumentService documentService;

    public DocumentController(LoanDocumentService documentService) {
        this.documentService = documentService;
    }

    // CUSTOMER: UPLOAD A SINGLE DOCUMENT

    @PostMapping(
        value = "/upload",
        consumes = "multipart/form-data"
    )
    public ResponseEntity<LoanDocument> uploadDocument(
            @RequestParam("loanId") Long loanId,
            @RequestParam("documentType") String documentType,
            @RequestParam("file") MultipartFile file) {

        LoanDocument savedDocument =
                documentService.uploadDocument(
                        loanId,
                        documentType,
                        file
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(savedDocument);
    }

    // CUSTOMER: REPLACE ONLY A FLAGGED DOCUMENT

    @PutMapping(
        value = "/replace/{documentId}",
        consumes = "multipart/form-data"
    )
    public ResponseEntity<LoanDocument> replaceFlaggedDocument(
            @PathVariable Long documentId,
            @RequestParam("file") MultipartFile file) {

        LoanDocument updatedDocument =
                documentService.replaceFlaggedDocument(
                        documentId,
                        file
                );

        return ResponseEntity.ok(updatedDocument);
    }

    // CUSTOMER: GET DOCUMENTS FOR A LOAN

    @GetMapping("/loan/{loanId}")
    public ResponseEntity<List<LoanDocument>> getDocuments(
            @PathVariable Long loanId) {

        List<LoanDocument> documents =
                documentService.getDocumentsByLoanId(loanId);

        return ResponseEntity.ok(documents);
    }

    // CUSTOMER: DELETE A DOCUMENT

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteDocument(
            @PathVariable Long id) {

        documentService.deleteDocument(id);

        return ResponseEntity.ok(
                "Document deleted successfully."
        );
    }
}
