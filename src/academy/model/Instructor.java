package academy.model;

/** An instructor who teaches classes. */
public class Instructor {
    private String id;
    private String name;
    private String speciality;
    private String phone;
    private String email;

    public Instructor(String id, String name, String speciality) {
        this(id, name, speciality, "", "");
    }

    public Instructor(String id, String name, String speciality, String phone, String email) {
        this.id = id;
        this.name = name;
        this.speciality = speciality;
        this.phone = phone;
        this.email = email;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getSpeciality() { return speciality; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public void setName(String name) { this.name = name; }
    public void setSpeciality(String speciality) { this.speciality = speciality; }
    public void setPhone(String phone) { this.phone = phone; }
    public void setEmail(String email) { this.email = email; }

    @Override public String toString() { return name; }
}
