package academy.facilities;

public class FacilityProblem {

    private String problemId;
    private String description;
    private String location;
    private String reportedBy;
    private String dateReported;
    private String status;

    public FacilityProblem(String problemId, String description,
                           String location, String reportedBy,
                           String dateReported, String status) {

        this.problemId = problemId;
        this.description = description;
        this.location = location;
        this.reportedBy = reportedBy;
        this.dateReported = dateReported;
        this.status = status;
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

    public void setDescription(String description) {
        this.description = description;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return problemId + " - " + description;
    }
}
