package model;

import java.time.LocalDate;

public class Loan {
    private String loanId;
    private String copyId;
    private String memberId;
    private String issuedByMemberId;
    private LocalDate borrowDate;
    private LocalDate dueDate;
    private LocalDate returnDate;
    private int renewalCount;

    public Loan() {}

    public Loan(String loanId, String copyId, String memberId, String issuedByMemberId,
                LocalDate borrowDate, LocalDate dueDate, LocalDate returnDate, int renewalCount) {
        this.loanId = loanId;
        this.copyId = copyId;
        this.memberId = memberId;
        this.issuedByMemberId = issuedByMemberId;
        this.borrowDate = borrowDate;
        this.dueDate = dueDate;
        this.returnDate = returnDate;
        this.renewalCount = renewalCount;
    }

    public String getLoanId() { return loanId; }
    public void setLoanId(String loanId) { this.loanId = loanId; }

    public String getCopyId() { return copyId; }
    public void setCopyId(String copyId) { this.copyId = copyId; }

    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }

    public String getIssuedByMemberId() { return issuedByMemberId; }
    public void setIssuedByMemberId(String issuedByMemberId) { this.issuedByMemberId = issuedByMemberId; }

    public LocalDate getBorrowDate() { return borrowDate; }
    public void setBorrowDate(LocalDate borrowDate) { this.borrowDate = borrowDate; }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }

    public LocalDate getReturnDate() { return returnDate; }
    public void setReturnDate(LocalDate returnDate) { this.returnDate = returnDate; }

    public int getRenewalCount() { return renewalCount; }
    public void setRenewalCount(int renewalCount) { this.renewalCount = renewalCount; }
}