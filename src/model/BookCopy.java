package model;

import java.time.LocalDate;

public class BookCopy {
    private String copyId;
    private String bookId;
    private String barcode;
    private String conditionStatus;
    private String availabilityStatus;
    private LocalDate acquiredDate;

    public BookCopy() {}

    public BookCopy(String copyId, String bookId, String barcode, String conditionStatus,
                    String availabilityStatus, LocalDate acquiredDate) {
        this.copyId = copyId;
        this.bookId = bookId;
        this.barcode = barcode;
        this.conditionStatus = conditionStatus;
        this.availabilityStatus = availabilityStatus;
        this.acquiredDate = acquiredDate;
    }

    public String getCopyId() { return copyId; }
    public void setCopyId(String copyId) { this.copyId = copyId; }

    public String getBookId() { return bookId; }
    public void setBookId(String bookId) { this.bookId = bookId; }

    public String getBarcode() { return barcode; }
    public void setBarcode(String barcode) { this.barcode = barcode; }

    public String getConditionStatus() { return conditionStatus; }
    public void setConditionStatus(String conditionStatus) { this.conditionStatus = conditionStatus; }

    public String getAvailabilityStatus() { return availabilityStatus; }
    public void setAvailabilityStatus(String availabilityStatus) { this.availabilityStatus = availabilityStatus; }

    public LocalDate getAcquiredDate() { return acquiredDate; }
    public void setAcquiredDate(LocalDate acquiredDate) { this.acquiredDate = acquiredDate; }
}