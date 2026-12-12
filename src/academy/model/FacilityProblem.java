
package academy.model;

public class FacilityProblem {

    private String problemId;
    private String description;
    private String location;
    private String reportedBy;
    private String dateReported;
    private String status;

    // Soft Delete / Archive fields
    private boolean deleted;
    private String deletedDate;

    public FacilityProblem(String problemId, String description,
                           String location, String reportedBy,
                           String dateReported, String status) {

        this.problemId = problemId;
        this.description = description;
        this.location = location;
        this.reportedBy = reportedBy;
        this.dateReported = dateReported;
        this.status = status;

        // Default values for new reports
        this.deleted = false;
        this.deletedDate = null;
    }

    public String getProblemId() {
        return problemId;
    }

    public String getDescription() {
        return description;
    }

    public String getLocation() {
        return location;
    }

    public String getReportedBy() {
        return reportedBy;
    }

    public String getDateReported() {
        return dateReported;
    }

    public String getStatus() {
        return status;
    }

    public boolean isDeleted() {
        return deleted;
    }

    public String getDeletedDate() {
        return deletedDate;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    // Archive a facility problem
    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }

    public void setDeletedDate(String deletedDate) {
        this.deletedDate = deletedDate;
    }

    @Override
    public String toString() {
        return problemId + " - " + description;
    }
}
