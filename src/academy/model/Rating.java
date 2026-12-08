package academy.model;

import java.time.LocalDate;

/** A student's 1-5 star rating of an instructor. */
public class Rating {
    private String id;
    private String studentId;
    private String instructorId;
    private String classId;
    private int stars;
    private String comment;
    private LocalDate date;

    public Rating(String id, String studentId, String instructorId, String classId, int stars, String comment, LocalDate date) {
        this.id = id;
        this.studentId = studentId;
        this.instructorId = instructorId;
        this.classId = classId;
        this.stars = stars;
        this.comment = comment;
        this.date = date;
    }

    public String getId() { return id; }
    public String getStudentId() { return studentId; }
    public String getInstructorId() { return instructorId; }
    public String getClassId() { return classId; }
    public int getStars() { return stars; }
    public String getComment() { return comment; }
    public LocalDate getDate() { return date; }
}
