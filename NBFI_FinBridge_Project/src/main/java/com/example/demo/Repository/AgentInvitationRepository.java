
package com.example.demo.Repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import com.example.demo.Entity.AgentInvitation;

public interface AgentInvitationRepository
        extends JpaRepository<AgentInvitation, Long> {

    Optional<AgentInvitation> findByInvitationCode(String invitationCode);

    boolean existsByInvitationCode(String invitationCode);

    Optional<AgentInvitation> findByInvitationCodeAndUsedFalse(
            String invitationCode);
}
