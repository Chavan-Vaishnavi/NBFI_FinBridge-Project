
package com.example.demo.Entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.example.demo.enums.LoanStatus;

import jakarta.persistence.*;

@Entity
@Table(name = "loan_applications")
public class LoanApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne
    @JoinColumn(name = "agent_id")
    private Agent agent;

    // Personal and address details
    private LocalDate dateOfBirth;
    private String applicationAddress;
    private String applicationCity;
    private String applicationState;
    private String pinCode;

    // Employment details
    private String employmentType;
    private String employerName;
    private BigDecimal monthlyIncome;
    private Integer workExperienceYears;
    private BigDecimal existingMonthlyEmi;

    // Loan details
    private String loanCategory;
    private BigDecimal loanAmount;
    private Integer loanTenure;
    private String loanPurpose;
    private String repaymentMethod;
    private BigDecimal annualInterestRate;

    // Guarantor 1 details
    private String guarantor1Name;
    private String guarantor1Relationship;
    private String guarantor1Phone;
    private String guarantor1Email;
    private String guarantor1Address;
    private String guarantor1Occupation;
    private BigDecimal guarantor1MonthlyIncome;

    // Guarantor 2 details
    private String guarantor2Name;
    private String guarantor2Relationship;
    private String guarantor2Phone;
    private String guarantor2Email;
    private String guarantor2Address;
    private String guarantor2Occupation;
    private BigDecimal guarantor2MonthlyIncome;

    @Enumerated(EnumType.STRING)
    private LoanStatus status =
            LoanStatus.PENDING_AGENT_VERIFICATION;

    private LocalDateTime applicationDate;

    public LoanApplication() {
        this.applicationDate = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Customer getCustomer() { return customer; }
    public void setCustomer(Customer customer) { this.customer = customer; }

    public Agent getAgent() { return agent; }
    public void setAgent(Agent agent) { this.agent = agent; }

    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }

    public String getApplicationAddress() { return applicationAddress; }
    public void setApplicationAddress(String applicationAddress) { this.applicationAddress = applicationAddress; }

    public String getApplicationCity() { return applicationCity; }
    public void setApplicationCity(String applicationCity) { this.applicationCity = applicationCity; }

    public String getApplicationState() { return applicationState; }
    public void setApplicationState(String applicationState) { this.applicationState = applicationState; }

    public String getPinCode() { return pinCode; }
    public void setPinCode(String pinCode) { this.pinCode = pinCode; }

    public String getEmploymentType() { return employmentType; }
    public void setEmploymentType(String employmentType) { this.employmentType = employmentType; }

    public String getEmployerName() { return employerName; }
    public void setEmployerName(String employerName) { this.employerName = employerName; }

    public BigDecimal getMonthlyIncome() { return monthlyIncome; }
    public void setMonthlyIncome(BigDecimal monthlyIncome) { this.monthlyIncome = monthlyIncome; }

    public Integer getWorkExperienceYears() { return workExperienceYears; }
    public void setWorkExperienceYears(Integer workExperienceYears) { this.workExperienceYears = workExperienceYears; }

    public BigDecimal getExistingMonthlyEmi() { return existingMonthlyEmi; }
    public void setExistingMonthlyEmi(BigDecimal existingMonthlyEmi) { this.existingMonthlyEmi = existingMonthlyEmi; }

    public String getLoanCategory() { return loanCategory; }
    public void setLoanCategory(String loanCategory) { this.loanCategory = loanCategory; }

    public BigDecimal getLoanAmount() { return loanAmount; }
    public void setLoanAmount(BigDecimal loanAmount) { this.loanAmount = loanAmount; }

    public Integer getLoanTenure() { return loanTenure; }
    public void setLoanTenure(Integer loanTenure) { this.loanTenure = loanTenure; }

    public String getLoanPurpose() { return loanPurpose; }
    public void setLoanPurpose(String loanPurpose) { this.loanPurpose = loanPurpose; }

    public String getRepaymentMethod() { return repaymentMethod; }
    public void setRepaymentMethod(String repaymentMethod) { this.repaymentMethod = repaymentMethod; }

    public BigDecimal getAnnualInterestRate() { return annualInterestRate; }
    public void setAnnualInterestRate(BigDecimal annualInterestRate) { this.annualInterestRate = annualInterestRate; }

    public LoanStatus getStatus() { return status; }
    public void setStatus(LoanStatus status) { this.status = status; }

    public LocalDateTime getApplicationDate() { return applicationDate; }
    public void setApplicationDate(LocalDateTime applicationDate) { this.applicationDate = applicationDate; }

    public String getGuarantor1Name() { return guarantor1Name; }
    public void setGuarantor1Name(String value) { this.guarantor1Name = value; }

    public String getGuarantor1Relationship() { return guarantor1Relationship; }
    public void setGuarantor1Relationship(String value) { this.guarantor1Relationship = value; }

    public String getGuarantor1Phone() { return guarantor1Phone; }
    public void setGuarantor1Phone(String value) { this.guarantor1Phone = value; }

    public String getGuarantor1Email() { return guarantor1Email; }
    public void setGuarantor1Email(String value) { this.guarantor1Email = value; }

    public String getGuarantor1Address() { return guarantor1Address; }
    public void setGuarantor1Address(String value) { this.guarantor1Address = value; }

    public String getGuarantor1Occupation() { return guarantor1Occupation; }
    public void setGuarantor1Occupation(String value) { this.guarantor1Occupation = value; }

    public BigDecimal getGuarantor1MonthlyIncome() { return guarantor1MonthlyIncome; }
    public void setGuarantor1MonthlyIncome(BigDecimal value) { this.guarantor1MonthlyIncome = value; }

    public String getGuarantor2Name() { return guarantor2Name; }
    public void setGuarantor2Name(String value) { this.guarantor2Name = value; }

    public String getGuarantor2Relationship() { return guarantor2Relationship; }
    public void setGuarantor2Relationship(String value) { this.guarantor2Relationship = value; }

    public String getGuarantor2Phone() { return guarantor2Phone; }
    public void setGuarantor2Phone(String value) { this.guarantor2Phone = value; }

    public String getGuarantor2Email() { return guarantor2Email; }
    public void setGuarantor2Email(String value) { this.guarantor2Email = value; }

    public String getGuarantor2Address() { return guarantor2Address; }
    public void setGuarantor2Address(String value) { this.guarantor2Address = value; }

    public String getGuarantor2Occupation() { return guarantor2Occupation; }
    public void setGuarantor2Occupation(String value) { this.guarantor2Occupation = value; }

    public BigDecimal getGuarantor2MonthlyIncome() { return guarantor2MonthlyIncome; }
    public void setGuarantor2MonthlyIncome(BigDecimal value) { this.guarantor2MonthlyIncome = value; }
}
