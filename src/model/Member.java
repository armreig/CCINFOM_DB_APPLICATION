package model;

import java.time.LocalDate;

public class Member {
    private String memberId;
    private String schoolIdNumber;
    private String fullName;
    private String email;
    private String phone;
    private String role;
    private String department;
    private String passwordHash;
    private String accountStatus;
    private LocalDate registeredDate;

    public Member() {}

    public Member(String memberId, String schoolIdNumber, String fullName, String email, String phone,
                  String role, String department, String passwordHash, String accountStatus, LocalDate registeredDate) {
        this.memberId = memberId;
        this.schoolIdNumber = schoolIdNumber;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.role = role;
        this.department = department;
        this.passwordHash = passwordHash;
        this.accountStatus = accountStatus;
        this.registeredDate = registeredDate;
    }

    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }

    public String getSchoolIdNumber() { return schoolIdNumber; }
    public void setSchoolIdNumber(String schoolIdNumber) { this.schoolIdNumber = schoolIdNumber; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getAccountStatus() { return accountStatus; }
    public void setAccountStatus(String accountStatus) { this.accountStatus = accountStatus; }

    public LocalDate getRegisteredDate() { return registeredDate; }
    public void setRegisteredDate(LocalDate registeredDate) { this.registeredDate = registeredDate; }
}