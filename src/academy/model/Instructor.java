package academy.model;

/** An instructor who teaches classes. */
public class Instructor {
    private String id;
    private String name;
    private String speciality;

    public Instructor(String id, String name, String speciality) {
        this.id = id;
        this.name = name;
        this.speciality = speciality;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getSpeciality() { return speciality; }

    @Override public String toString() { return name; }
}
