package model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Fine {
    private String fineId;
    private String loanId;
    private String fineReason;
    private BigDecimal amountPhp;
    private String paymentStatus;
    private LocalDate assessedDate;
    private LocalDate paidDate;

    public Fine() {}

    public Fine(String fineId, String loanId, String fineReason, BigDecimal amountPhp,
                String paymentStatus, LocalDate assessedDate, LocalDate paidDate) {
        this.fineId = fineId;
        this.loanId = loanId;
        this.fineReason = fineReason;
        this.amountPhp = amountPhp;
        this.paymentStatus = paymentStatus;
        this.assessedDate = assessedDate;
        this.paidDate = paidDate;
    }

    public String getFineId() { return fineId; }
    public void setFineId(String fineId) { this.fineId = fineId; }

    public String getLoanId() { return loanId; }
    public void setLoanId(String loanId) { this.loanId = loanId; }

    public String getFineReason() { return fineReason; }
    public void setFineReason(String fineReason) { this.fineReason = fineReason; }

    public BigDecimal getAmountPhp() { return amountPhp; }
    public void setAmountPhp(BigDecimal amountPhp) { this.amountPhp = amountPhp; }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public LocalDate getAssessedDate() { return assessedDate; }
    public void setAssessedDate(LocalDate assessedDate) { this.assessedDate = assessedDate; }

    public LocalDate getPaidDate() { return paidDate; }
    public void setPaidDate(LocalDate paidDate) { this.paidDate = paidDate; }
}