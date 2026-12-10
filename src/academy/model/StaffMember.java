package academy.model;

/** A non-instructor staff member managed by the administrator. */
public class StaffMember {
    private final String id;
    private final String roleCode;
    private String name;
    private String email;
    private String phone;
    private String detail;

    public StaffMember(String id, String roleCode, String name, String email, String phone, String detail) {
        this.id = id;
        this.roleCode = roleCode;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.detail = detail;
    }

    public String getId() { return id; }
    public String getRoleCode() { return roleCode; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getDetail() { return detail; }
    public void setName(String name) { this.name = name; }
    public void setEmail(String email) { this.email = email; }
    public void setPhone(String phone) { this.phone = phone; }
    public void setDetail(String detail) { this.detail = detail; }
}
