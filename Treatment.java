/** Treatment record linked to an appointment. */
public class Treatment {
    private static int counter = 9001;

    private final int treatmentId;
    private final Appointment appointment;
    private final String diagnosis;
    private final String medicines;
    private final double cost;

    public Treatment(Appointment appointment, String diagnosis, String medicines, double cost)
            throws InvalidInputException {
        if (diagnosis == null || diagnosis.trim().isEmpty()) {
            throw new InvalidInputException("Diagnosis cannot be empty.");
        }
        if (cost < 0) {
            throw new InvalidInputException("Treatment cost cannot be negative.");
        }
        this.treatmentId = counter++;
        this.appointment = appointment;
        this.diagnosis = diagnosis.trim();
        this.medicines = (medicines == null || medicines.trim().isEmpty()) ? "None" : medicines.trim();
        this.cost = cost;
    }

    public int getTreatmentId() { return treatmentId; }
    public Appointment getAppointment() { return appointment; }
    public String getDiagnosis() { return diagnosis; }
    public String getMedicines() { return medicines; }
    public double getCost() { return cost; }

    @Override
    public String toString() {
        return String.format("Treatment[ID=%d, Appointment=%d, Pet=%s, Diagnosis=%s, Medicines=%s, Cost=Rs.%.2f]",
                treatmentId, appointment.getAppointmentId(), appointment.getPet().getName(),
                diagnosis, medicines, cost);
    }
}
