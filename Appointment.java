import java.time.LocalDate;
import java.time.LocalTime;

/** An appointment booking a pet with a doctor. Uses the Status enum. */
public class Appointment {
    private static int counter = 5001;

    private final int appointmentId;
    private final Pet pet;
    private final Doctor doctor;
    private final LocalDate date;
    private final LocalTime time;
    private Status status;

    public Appointment(Pet pet, Doctor doctor, LocalDate date, LocalTime time) {
        this.appointmentId = counter++;
        this.pet = pet;
        this.doctor = doctor;
        this.date = date;
        this.time = time;
        this.status = Status.SCHEDULED;
    }

    public int getAppointmentId() { return appointmentId; }
    public Pet getPet() { return pet; }
    public Doctor getDoctor() { return doctor; }
    public LocalDate getDate() { return date; }
    public LocalTime getTime() { return time; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    @Override
    public String toString() {
        return String.format("Appointment[ID=%d, Pet=%s (ID %d), Doctor=%s, Date=%s, Time=%s, Status=%s]",
                appointmentId, pet.getName(), pet.getPetId(), doctor.getName(), date, time, status);
    }
}
