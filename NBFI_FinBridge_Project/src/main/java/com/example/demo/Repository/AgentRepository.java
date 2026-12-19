
package com.example.demo.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.example.demo.Entity.Agent;

public interface AgentRepository extends JpaRepository<Agent, Long> {

    Agent findByUserId(Long userId);

    boolean existsByEmployeeId(String employeeId);
}
