package academy.model;

import java.time.LocalDate;
import java.time.YearMonth;

/**
 * A payment for one booked class session.
 *
 * Status:
 *  - "Paid"     : the session is paid
 *  - "Refunded" : the session was paid, then the booking was cancelled and refunded
 *  - "Refund"   : the refund record itself (negative amount), so revenue totals stay correct
 *
 * "month" is the month of the class session (used by the revenue reports).
 */
public class Payment {
    public static final String[] METHODS = { "Online Banking", "Debit / Credit Card", "E-Wallet", "Cash at Counter" };

    public static final String PAID = "Paid";
    public static final String REFUNDED = "Refunded";
    public static final String REFUND = "Refund";

    private String id;
    private String studentId;
    private String classId;
    private YearMonth month;
    private double amount;
    private String method;
    private LocalDate date;
    private String reference;
    private String bookingId;
    private String status;
    private String receiptFile = "";   // picture of the payment receipt, saved in data/receipts

    public Payment(String id, String studentId, String classId, YearMonth month, double amount,
                   String method, LocalDate date, String reference, String bookingId, String status) {
        this.id = id;
        this.studentId = studentId;
        this.classId = classId;
        this.month = month;
        this.amount = amount;
        this.method = method;
        this.date = date;
        this.reference = reference;
        this.bookingId = bookingId == null ? "" : bookingId;
        this.status = status == null || status.isEmpty() ? PAID : status;
    }

    /** Old format (before pay-per-session): no booking, status Paid. */
    public Payment(String id, String studentId, String classId, YearMonth month, double amount,
                   String method, LocalDate date, String reference) {
        this(id, studentId, classId, month, amount, method, date, reference, "", PAID);
    }

    public String getId() { return id; }
    public String getStudentId() { return studentId; }
    public String getClassId() { return classId; }
    public YearMonth getMonth() { return month; }
    public double getAmount() { return amount; }
    public String getMethod() { return method; }
    public LocalDate getDate() { return date; }
    public String getReference() { return reference; }
    public String getBookingId() { return bookingId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getReceiptFile() { return receiptFile; }
    public void setReceiptFile(String receiptFile) { this.receiptFile = receiptFile == null ? "" : receiptFile; }
    public boolean hasReceipt() { return !receiptFile.isEmpty(); }

    public boolean isRefundRecord() { return REFUND.equals(status); }
}
