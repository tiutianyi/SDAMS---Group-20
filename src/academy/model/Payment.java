package academy.model;

import java.time.LocalDate;
import java.time.YearMonth;

/** A monthly class fee payment made by a student. */
public class Payment {
    public static final String[] METHODS = { "Online Banking", "Debit / Credit Card", "E-Wallet", "Cash at Counter" };

    private String id;
    private String studentId;
    private String classId;
    private YearMonth month;
    private double amount;
    private String method;
    private LocalDate date;
    private String reference;

    public Payment(String id, String studentId, String classId, YearMonth month, double amount,
                   String method, LocalDate date, String reference) {
        this.id = id;
        this.studentId = studentId;
        this.classId = classId;
        this.month = month;
        this.amount = amount;
        this.method = method;
        this.date = date;
        this.reference = reference;
    }

    public String getId() { return id; }
    public String getStudentId() { return studentId; }
    public String getClassId() { return classId; }
    public YearMonth getMonth() { return month; }
    public double getAmount() { return amount; }
    public String getMethod() { return method; }
    public LocalDate getDate() { return date; }
    public String getReference() { return reference; }
}
