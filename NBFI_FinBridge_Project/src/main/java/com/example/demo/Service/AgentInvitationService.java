
package com.example.demo.Service;

import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.demo.Entity.AgentInvitation;
import com.example.demo.Repository.AgentInvitationRepository;

@Service
public class AgentInvitationService {

    @Autowired
    private AgentInvitationRepository invitationRepository;

    // Admin generates invitation code
    public AgentInvitation generateInvitation() {

        AgentInvitation invitation = new AgentInvitation();

        String code = UUID.randomUUID().toString()
                .replace("-", "").substring(0, 12).toUpperCase();

        invitation.setInvitationCode(code);
        invitation.setUsed(false);
        invitation.setExpiryDate(LocalDateTime.now().plusDays(7));

        return invitationRepository.save(invitation);
    }

    // Validate invitation code
    public AgentInvitation validateInvitation(String code) {

        AgentInvitation invitation = invitationRepository
                .findByInvitationCodeAndUsedFalse(code)
                .orElseThrow(() -> new RuntimeException(
                        "Invalid or already used invitation code"));

        if (invitation.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Invitation code has expired");
        }

        return invitation;
    }

    // Mark invitation as used
    public AgentInvitation useInvitation(String code) {

        AgentInvitation invitation = validateInvitation(code);

        invitation.setUsed(true);

        return invitationRepository.save(invitation);
    }
}
