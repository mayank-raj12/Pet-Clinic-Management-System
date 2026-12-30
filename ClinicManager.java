import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;

/** Holds all data (ArrayLists) and the business logic of the clinic. */
public class ClinicManager {
    private final ArrayList<Owner> owners = new ArrayList<>();
    private final ArrayList<Pet> pets = new ArrayList<>();
    private final ArrayList<Doctor> doctors = new ArrayList<>();
    private final ArrayList<Appointment> appointments = new ArrayList<>();
    private final ArrayList<Treatment> treatments = new ArrayList<>();

    public ClinicManager() {
        doctors.add(new Doctor(1, "Dr. Ananya Rao", "General Veterinary Medicine"));
        doctors.add(new Doctor(2, "Dr. Karthik Shetty", "Surgery"));
        doctors.add(new Doctor(3, "Dr. Meera Nair", "Avian and Exotic Pets"));
    }

    // ------------------------------------------------------------------ owners
    public Owner registerOwner(String name, String phone, String address) throws InvalidInputException {
        Owner owner = new Owner(name, phone, address);
        owners.add(owner);
        return owner;
    }

    public Owner findOwner(int ownerId) throws InvalidInputException {
        for (Owner o : owners) {
            if (o.getOwnerId() == ownerId) return o;
        }
        throw new InvalidInputException("No owner found with ID " + ownerId + ".");
    }

    public ArrayList<Owner> getOwners() { return owners; }

    // -------------------------------------------------------------------- pets
    /** Polymorphism: a Pet reference holds a Dog, Cat or Bird object. */
    public Pet registerPet(int ownerId, PetType type, String name, double age) throws InvalidInputException {
        Owner owner = findOwner(ownerId);
        Pet pet;
        switch (type) {
            case DOG:  pet = new Dog(name, age, owner);  break;
            case CAT:  pet = new Cat(name, age, owner);  break;
            case BIRD: pet = new Bird(name, age, owner); break;
            default: throw new InvalidInputException("Unsupported pet type.");
        }
        pets.add(pet);
        owner.addPet(pet);
        return pet;
    }

    public Pet findPet(int petId) throws PetNotFoundException {
        for (Pet p : pets) {
            if (p.getPetId() == petId) return p;
        }
        throw new PetNotFoundException("No pet found with ID " + petId + ".");
    }

    public ArrayList<Pet> searchPetsByName(String keyword) {
        ArrayList<Pet> result = new ArrayList<>();
        for (Pet p : pets) {
            if (p.getName().toLowerCase().contains(keyword.trim().toLowerCase())) result.add(p);
        }
        return result;
    }

    public void addVaccination(int petId, String vaccine) throws PetNotFoundException, InvalidInputException {
        findPet(petId).addVaccination(vaccine);
    }

    public ArrayList<Pet> getPets() { return pets; }

    // ----------------------------------------------------------------- doctors
    public Doctor findDoctor(int doctorId) throws InvalidInputException {
        for (Doctor d : doctors) {
            if (d.getDoctorId() == doctorId) return d;
        }
        throw new InvalidInputException("No doctor found with ID " + doctorId + ".");
    }

    public ArrayList<Doctor> getDoctors() { return doctors; }

    // ------------------------------------------------------------ appointments
    public Appointment bookAppointment(int petId, int doctorId, String dateText, String timeText)
            throws PetNotFoundException, InvalidInputException {
        Pet pet = findPet(petId);
        Doctor doctor = findDoctor(doctorId);
        LocalDate date;
        LocalTime time;
        try {
            date = LocalDate.parse(dateText.trim());
            time = LocalTime.parse(timeText.trim());
        } catch (DateTimeParseException e) {
            throw new InvalidInputException("Use date format yyyy-MM-dd and time format HH:mm (24-hour).");
        }
        if (date.isBefore(LocalDate.now())) {
            throw new InvalidInputException("Appointment date cannot be in the past.");
        }
        for (Appointment a : appointments) {
            if (a.getStatus() == Status.SCHEDULED && a.getDoctor().getDoctorId() == doctorId
                    && a.getDate().equals(date) && a.getTime().equals(time)) {
                throw new InvalidInputException(doctor.getName() + " is already booked at that date and time.");
            }
        }
        Appointment appt = new Appointment(pet, doctor, date, time);
        appointments.add(appt);
        return appt;
    }

    public Appointment findAppointment(int appointmentId) throws InvalidInputException {
        for (Appointment a : appointments) {
            if (a.getAppointmentId() == appointmentId) return a;
        }
        throw new InvalidInputException("No appointment found with ID " + appointmentId + ".");
    }

    /** Cancel or complete a scheduled appointment. */
    public void changeAppointmentStatus(int appointmentId, Status newStatus) throws InvalidInputException {
        Appointment a = findAppointment(appointmentId);
        if (a.getStatus() != Status.SCHEDULED) {
            throw new InvalidInputException("Appointment is already " + a.getStatus() + " and cannot be changed.");
        }
        a.setStatus(newStatus);
    }

    public ArrayList<Appointment> getAppointments() { return appointments; }

    // -------------------------------------------------------------- treatments
    public Treatment recordTreatment(int appointmentId, String diagnosis, String medicines, double cost)
            throws InvalidInputException {
        Appointment a = findAppointment(appointmentId);
        if (a.getStatus() == Status.CANCELLED) {
            throw new InvalidInputException("Cannot record treatment for a cancelled appointment.");
        }
        if (findTreatmentFor(appointmentId) != null) {
            throw new InvalidInputException("Treatment already recorded for this appointment.");
        }
        Treatment t = new Treatment(a, diagnosis, medicines, cost);
        treatments.add(t);
        a.setStatus(Status.COMPLETED);
        return t;
    }

    public Treatment findTreatmentFor(int appointmentId) {
        for (Treatment t : treatments) {
            if (t.getAppointment().getAppointmentId() == appointmentId) return t;
        }
        return null;
    }

    public ArrayList<Treatment> getTreatments() { return treatments; }

    // ------------------------------------------------- billing (overloading)
    /** Consultation charge only (base fee + senior surcharge). */
    public double calculateBill(Pet pet) {
        return pet.getTotalConsultationFee();
    }

    /** Consultation charge plus a given treatment cost. */
    public double calculateBill(Pet pet, double treatmentCost) {
        return pet.getTotalConsultationFee() + treatmentCost;
    }

    /** Full bill for an appointment: consultation + recorded treatment (if any). */
    public double calculateBill(int appointmentId) throws InvalidInputException {
        Appointment a = findAppointment(appointmentId);
        if (a.getStatus() == Status.CANCELLED) {
            throw new InvalidInputException("No bill for a cancelled appointment.");
        }
        Treatment t = findTreatmentFor(appointmentId);
        return (t == null) ? calculateBill(a.getPet()) : calculateBill(a.getPet(), t.getCost());
    }

    /** Total billed to an owner across all completed appointments. */
    public double ownerBillingTotal(int ownerId) throws InvalidInputException {
        findOwner(ownerId);
        double total = 0;
        for (Appointment a : appointments) {
            if (a.getPet().getOwner().getOwnerId() == ownerId && a.getStatus() == Status.COMPLETED) {
                total += calculateBill(a.getAppointmentId());
            }
        }
        return total;
    }

    // --------------------------------------------------- delete / clear history
    /** Deletes an owner and cascades to their pets, appointments, and treatments. */
    public Owner deleteOwner(int ownerId) throws InvalidInputException {
        Owner owner = findOwner(ownerId);
        ArrayList<Pet> ownedPets = new ArrayList<>(owner.getPets());
        for (Pet p : ownedPets) {
            removeAppointmentsAndTreatmentsForPet(p.getPetId());
            pets.remove(p);
        }
        owners.remove(owner);
        return owner;
    }

    /** Deletes a pet and cascades to its appointments and treatments. */
    public Pet deletePet(int petId) throws PetNotFoundException {
        Pet pet = findPet(petId);
        removeAppointmentsAndTreatmentsForPet(petId);
        pet.getOwner().getPets().remove(pet);
        pets.remove(pet);
        return pet;
    }

    /** Deletes an appointment and any treatment linked to it. */
    public Appointment deleteAppointment(int appointmentId) throws InvalidInputException {
        Appointment appt = findAppointment(appointmentId);
        treatments.removeIf(t -> t.getAppointment().getAppointmentId() == appointmentId);
        appointments.remove(appt);
        return appt;
    }

    /** Deletes a single treatment record by treatment ID. */
    public Treatment deleteTreatment(int treatmentId) throws InvalidInputException {
        for (Treatment t : treatments) {
            if (t.getTreatmentId() == treatmentId) {
                treatments.remove(t);
                return t;
            }
        }
        throw new InvalidInputException("No treatment found with ID " + treatmentId + ".");
    }

    /** Clears all owners (and cascades to pets, appointments, and treatments). */
    public int clearOwners() {
        int count = owners.size();
        clearAll();
        return count;
    }

    /** Clears all pets (and cascades to appointments and treatments). */
    public int clearPets() {
        int count = pets.size();
        for (Owner o : owners) {
            o.getPets().clear();
        }
        treatments.clear();
        appointments.clear();
        pets.clear();
        return count;
    }

    /** Clears all appointments (and cascades to treatments). */
    public int clearAppointments() {
        int count = appointments.size();
        treatments.clear();
        appointments.clear();
        return count;
    }

    /** Clears all recorded treatments. */
    public int clearTreatments() {
        int count = treatments.size();
        treatments.clear();
        return count;
    }

    /** Clears billing history (all treatments and all completed/cancelled appointments). */
    public int clearBilling() {
        int txCount = treatments.size();
        int beforeAppts = appointments.size();
        treatments.clear();
        appointments.removeIf(a -> a.getStatus() == Status.COMPLETED || a.getStatus() == Status.CANCELLED);
        return txCount + (beforeAppts - appointments.size());
    }

    /** Clears all clinic records for this account. */
    public void clearAll() {
        treatments.clear();
        appointments.clear();
        pets.clear();
        owners.clear();
    }

    private void removeAppointmentsAndTreatmentsForPet(int petId) {
        treatments.removeIf(t -> t.getAppointment().getPet().getPetId() == petId);
        appointments.removeIf(a -> a.getPet().getPetId() == petId);
    }
}
