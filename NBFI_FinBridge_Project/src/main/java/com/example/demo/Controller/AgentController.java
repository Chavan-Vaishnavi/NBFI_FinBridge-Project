package com.example.demo.Controller;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.example.demo.Entity.Agent;
import com.example.demo.Entity.LoanApplication;
import com.example.demo.Entity.LoanDocument;
import com.example.demo.Service.AgentService;
import com.example.demo.Service.CurrentUserService;
import com.example.demo.Service.LoanDocumentService;
import com.example.demo.Service.LoanService;
import com.example.demo.DTO.AgentProfileResponse;

@RestController
@RequestMapping("/api/agents")
@CrossOrigin(origins = "http://localhost:5173")
public class AgentController {

    @Autowired
    private AgentService agentService;

    @Autowired
    private CurrentUserService currentUserService;

    @Autowired
    private LoanService loanService;

    @Autowired
    private LoanDocumentService documentService;

    // ADMIN: VIEW ALL AGENTS (password-safe response)
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @GetMapping
    public List<AgentProfileResponse> getAllAgents() {
        return agentService.getAllAgents().stream()
                .map(AgentProfileResponse::from)
                .collect(Collectors.toList());
    }

    // AGENT: VIEW ONLY THE LOGGED-IN AGENT'S PROFILE
    @PreAuthorize("hasAuthority('ROLE_AGENT')")
    @GetMapping("/my-profile")
    public AgentProfileResponse getMyProfile() {
        Agent agent = currentUserService.getCurrentAgent();
        return AgentProfileResponse.from(agent);
    }

    // AGENT: VIEW ASSIGNED LOAN APPLICATIONS
    @GetMapping("/my-loans")
    public List<LoanApplication> getMyLoans() {
        Agent agent = currentUserService.getCurrentAgent();
        return loanService.getAgentLoans(agent.getId());
    }

    // AGENT: VIEW DOCUMENTS OF ASSIGNED LOAN
    @GetMapping("/loans/{loanId}/documents")
    public List<LoanDocument> getLoanDocuments(
            @PathVariable Long loanId) {

        Agent agent = currentUserService.getCurrentAgent();

        return documentService.getAgentDocumentsByLoanId(
                loanId,
                agent.getId()
        );
    }

    // AGENT: PREVIEW OR DOWNLOAD DOCUMENT
    @GetMapping("/loans/{loanId}/documents/{documentId}/file")
    public ResponseEntity<Resource> viewDocument(
            @PathVariable Long loanId,
            @PathVariable Long documentId) {

        Agent agent = currentUserService.getCurrentAgent();

        LoanDocument document = documentService.getAgentDocument(
                loanId,
                documentId,
                agent.getId()
        );

        Resource resource = documentService.getAgentDocumentFile(
                loanId,
                documentId,
                agent.getId()
        );

        String fileName = document.getDocumentName();

        String contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;

        if (fileName != null) {

            String lowerName = fileName.toLowerCase();

            if (lowerName.endsWith(".pdf")) {
                contentType = MediaType.APPLICATION_PDF_VALUE;

            } else if (lowerName.endsWith(".png")) {
                contentType = MediaType.IMAGE_PNG_VALUE;

            } else if (lowerName.endsWith(".jpg")
                    || lowerName.endsWith(".jpeg")) {
                contentType = MediaType.IMAGE_JPEG_VALUE;
            }
        }

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline()
                                .filename(fileName)
                                .build()
                                .toString()
                )
                .header("X-Content-Type-Options", "nosniff")
                .body(resource);
    }

    // AGENT: VERIFY OR FLAG DOCUMENT
    @PutMapping("/documents/{documentId}/review")
    public LoanDocument reviewDocument(
            @PathVariable Long documentId,
            @RequestParam String status,
            @RequestParam(required = false) String remarks) {

        Agent agent = currentUserService.getCurrentAgent();

        return documentService.updateAgentDocumentReview(
                documentId,
                agent.getId(),
                status,
                remarks
        );
    }

    // AGENT: VERIFY AND FORWARD LOAN TO ADMIN
    @PutMapping("/{loanId}/verify")
    public LoanApplication verifyLoan(
            @PathVariable Long loanId) {

        Agent agent = currentUserService.getCurrentAgent();

        return agentService.verifyLoan(
                loanId,
                agent.getId()
        );
    }
}