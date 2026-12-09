/** A veterinary doctor. */
public class Doctor {
    private final int doctorId;
    private final String name;
    private final String specialization;

    public Doctor(int doctorId, String name, String specialization) {
        this.doctorId = doctorId;
        this.name = name;
        this.specialization = specialization;
    }

    public int getDoctorId() { return doctorId; }
    public String getName() { return name; }
    public String getSpecialization() { return specialization; }

    @Override
    public String toString() {
        return String.format("Doctor[ID=%d, Name=%s, Specialization=%s]", doctorId, name, specialization);
    }
}
