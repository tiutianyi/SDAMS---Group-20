package academy.model;

import java.time.LocalDate;

/** One student's attendance for one class on one date. */
public class AttendanceRecord {
    public static final String[] STATUSES = { "Present", "Absent", "Late" };

    private String id;
    private String classId;
    private String studentId;
    private LocalDate date;
    private String status;
    private String remarks;

    public AttendanceRecord(String id, String classId, String studentId, LocalDate date, String status, String remarks) {
        this.id = id;
        this.classId = classId;
        this.studentId = studentId;
        this.date = date;
        this.status = status;
        this.remarks = remarks;
    }

    public String getId() { return id; }
    public String getClassId() { return classId; }
    public String getStudentId() { return studentId; }
    public LocalDate getDate() { return date; }
    public String getStatus() { return status; }
    public String getRemarks() { return remarks; }
    public void setStatus(String status) { this.status = status; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}
