package com.example.demo.DTO;

import com.example.demo.Entity.Agent;

public class AgentProfileResponse {

    private Long id;
    private String phone;
    private String employeeId;
    private String branch;
    private String invitationCode;
    private UserProfile user;

    public AgentProfileResponse() {
    }

    public static AgentProfileResponse from(Agent agent) {

        AgentProfileResponse response = new AgentProfileResponse();

        response.setId(agent.getId());
        response.setPhone(agent.getPhone());
        response.setEmployeeId(agent.getEmployeeId());
        response.setBranch(agent.getBranch());
        response.setInvitationCode(agent.getInvitationCode());

        if (agent.getUser() != null) {

            UserProfile userProfile = new UserProfile();

            userProfile.setId(agent.getUser().getId());
            userProfile.setName(agent.getUser().getName());
            userProfile.setEmail(agent.getUser().getEmail());

            userProfile.setRole(
                    agent.getUser().getRole() == null
                            ? null
                            : agent.getUser().getRole().toString()
            );

            response.setUser(userProfile);
        }

        return response;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(String employeeId) {
        this.employeeId = employeeId;
    }

    public String getBranch() {
        return branch;
    }

    public void setBranch(String branch) {
        this.branch = branch;
    }

    public String getInvitationCode() {
        return invitationCode;
    }

    public void setInvitationCode(String invitationCode) {
        this.invitationCode = invitationCode;
    }

    public UserProfile getUser() {
        return user;
    }

    public void setUser(UserProfile user) {
        this.user = user;
    }

    public static class UserProfile {

        private Long id;
        private String name;
        private String email;
        private String role;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getRole() {
            return role;
        }

        public void setRole(String role) {
            this.role = role;
        }
    }
    
}