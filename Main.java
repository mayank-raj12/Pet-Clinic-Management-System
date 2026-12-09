import java.util.ArrayList;
import java.util.Scanner;

/** Menu-driven console UI for the Pet Clinic Management System. */
public class Main {
    private static final Scanner sc = new Scanner(System.in);
    private static final ClinicManager clinic = new ClinicManager();

    public static void main(String[] args) {
        System.out.println("=====================================");
        System.out.println("   PET CLINIC MANAGEMENT SYSTEM");
        System.out.println("=====================================");

        int choice;
        do {
            printMenu();
            choice = readInt("Enter your choice: ", -1);
            try {
                switch (choice) {
                    case 1:  registerOwner();       break;
                    case 2:  registerPet();         break;
                    case 3:  viewOwners();          break;
                    case 4:  viewPets();            break;
                    case 5:  searchPet();           break;
                    case 6:  bookAppointment();     break;
                    case 7:  updateAppointment();   break;
                    case 8:  recordTreatment();     break;
                    case 9:  calculateBill();       break;
                    case 10: viewAppointments();    break;
                    case 11: addVaccination();      break;
                    case 12: ownerBillingSummary(); break;
                    case 13: System.out.println("Thank you for using the Pet Clinic system. Goodbye!"); break;
                    default: System.out.println("Invalid choice. Please select 1-13.");
                }
            } catch (InvalidInputException | PetNotFoundException e) {
                System.out.println("ERROR: " + e.getMessage());
            }
        } while (choice != 13);
    }

    private static void printMenu() {
        System.out.println("\n------------- MAIN MENU -------------");
        System.out.println(" 1. Register owner");
        System.out.println(" 2. Register pet");
        System.out.println(" 3. View all owners");
        System.out.println(" 4. View all pets");
        System.out.println(" 5. Search pet (by ID or name)");
        System.out.println(" 6. Book appointment");
        System.out.println(" 7. Cancel / complete appointment");
        System.out.println(" 8. Record treatment");
        System.out.println(" 9. Calculate consultation charges");
        System.out.println("10. View appointment history");
        System.out.println("11. Add vaccination record");
        System.out.println("12. Owner billing summary");
        System.out.println("13. Exit");
        System.out.println("-------------------------------------");
    }

    // ---------------------------------------------------------- input helpers
    private static int readInt(String prompt, int fallback) {
        System.out.print(prompt);
        String line = sc.hasNextLine() ? sc.nextLine().trim() : "13";
        try {
            return Integer.parseInt(line);
        } catch (NumberFormatException e) {
            System.out.println("ERROR: '" + line + "' is not a valid number.");
            return fallback;
        }
    }

    private static double readDouble(String prompt) throws InvalidInputException {
        System.out.print(prompt);
        String line = sc.nextLine().trim();
        try {
            return Double.parseDouble(line);
        } catch (NumberFormatException e) {
            throw new InvalidInputException("'" + line + "' is not a valid amount.");
        }
    }

    private static int readRequiredInt(String prompt) throws InvalidInputException {
        int v = readInt(prompt, Integer.MIN_VALUE);
        if (v == Integer.MIN_VALUE) throw new InvalidInputException("A valid number is required.");
        return v;
    }

    private static String readLine(String prompt) {
        System.out.print(prompt);
        return sc.nextLine();
    }

    // -------------------------------------------------------------- features
    private static void registerOwner() throws InvalidInputException {
        String name = readLine("Owner name: ");
        String phone = readLine("Phone (10 digits): ");
        String address = readLine("Address: ");
        Owner o = clinic.registerOwner(name, phone, address);
        System.out.println("Owner registered successfully. Owner ID = " + o.getOwnerId());
    }

    private static void registerPet() throws InvalidInputException {
        int ownerId = readRequiredInt("Owner ID: ");
        clinic.findOwner(ownerId);                       // validate before asking more
        System.out.println("Pet type: 1. Dog  2. Cat  3. Bird");
        int t = readRequiredInt("Choose type: ");
        PetType type;
        switch (t) {
            case 1:  type = PetType.DOG;  break;
            case 2:  type = PetType.CAT;  break;
            case 3:  type = PetType.BIRD; break;
            default: throw new InvalidInputException("Pet type must be 1, 2 or 3.");
        }
        String name = readLine("Pet name: ");
        double age = readDouble("Pet age (years): ");
        Pet p = clinic.registerPet(ownerId, type, name, age);
        System.out.println("Pet registered successfully. Pet ID = " + p.getPetId());
        System.out.println("Care note: " + p.getSpecialCare());
    }

    private static void viewOwners() {
        ArrayList<Owner> list = clinic.getOwners();
        if (list.isEmpty()) { System.out.println("No owners registered yet."); return; }
        for (Owner o : list) {
            System.out.println(o);
            for (Pet p : o.getPets()) System.out.println("    -> " + p.getName() + " (" + p.getType() + ", ID " + p.getPetId() + ")");
        }
    }

    private static void viewPets() {
        ArrayList<Pet> list = clinic.getPets();
        if (list.isEmpty()) { System.out.println("No pets registered yet."); return; }
        for (Pet p : list) System.out.println(p);   // polymorphic toString / fee
    }

    private static void searchPet() throws InvalidInputException, PetNotFoundException {
        System.out.println("Search by: 1. Pet ID  2. Pet name");
        int opt = readRequiredInt("Choose: ");
        if (opt == 1) {
            Pet p = clinic.findPet(readRequiredInt("Pet ID: "));
            System.out.println(p);
            System.out.println("Vaccinations: " + (p.getVaccinations().isEmpty() ? "None" : p.getVaccinations()));
            System.out.println("Care note: " + p.getSpecialCare());
        } else if (opt == 2) {
            ArrayList<Pet> found = clinic.searchPetsByName(readLine("Name (or part of it): "));
            if (found.isEmpty()) throw new PetNotFoundException("No pet matches that name.");
            for (Pet p : found) System.out.println(p);
        } else {
            throw new InvalidInputException("Choose 1 or 2.");
        }
    }

    private static void bookAppointment() throws InvalidInputException, PetNotFoundException {
        int petId = readRequiredInt("Pet ID: ");
        clinic.findPet(petId);
        System.out.println("Available doctors:");
        for (Doctor d : clinic.getDoctors()) System.out.println("  " + d);
        int docId = readRequiredInt("Doctor ID: ");
        String date = readLine("Date (yyyy-MM-dd): ");
        String time = readLine("Time (HH:mm, 24-hour): ");
        Appointment a = clinic.bookAppointment(petId, docId, date, time);
        System.out.println("Appointment booked. Appointment ID = " + a.getAppointmentId());
    }

    private static void updateAppointment() throws InvalidInputException {
        int id = readRequiredInt("Appointment ID: ");
        System.out.println("1. Mark as COMPLETED   2. CANCEL");
        int opt = readRequiredInt("Choose: ");
        if (opt == 1) clinic.changeAppointmentStatus(id, Status.COMPLETED);
        else if (opt == 2) clinic.changeAppointmentStatus(id, Status.CANCELLED);
        else throw new InvalidInputException("Choose 1 or 2.");
        System.out.println("Appointment updated successfully.");
    }

    private static void recordTreatment() throws InvalidInputException {
        int id = readRequiredInt("Appointment ID: ");
        clinic.findAppointment(id);
        String diagnosis = readLine("Diagnosis: ");
        String medicines = readLine("Medicines (press Enter if none): ");
        double cost = readDouble("Treatment cost (Rs.): ");
        Treatment t = clinic.recordTreatment(id, diagnosis, medicines, cost);
        System.out.println("Treatment recorded: " + t);
    }

    private static void calculateBill() throws InvalidInputException {
        int id = readRequiredInt("Appointment ID: ");
        Appointment a = clinic.findAppointment(id);
        Pet pet = a.getPet();
        Treatment t = clinic.findTreatmentFor(id);
        double bill = clinic.calculateBill(id);
        System.out.println("\n----------- BILL -----------");
        System.out.println("Pet            : " + pet.getName() + " (" + pet.getType() + ", age " + pet.getAge() + ")");
        System.out.println("Owner          : " + pet.getOwner().getName());
        System.out.println("Base fee       : Rs." + String.format("%.2f", pet.getConsultationFee()));
        if (pet.getAge() > Pet.SENIOR_AGE) {
            System.out.println("Senior surcharge: Rs." + String.format("%.2f", Pet.SENIOR_SURCHARGE));
        }
        System.out.println("Treatment cost : Rs." + String.format("%.2f", t == null ? 0.0 : t.getCost()));
        System.out.println("TOTAL          : Rs." + String.format("%.2f", bill));
        System.out.println("----------------------------");
    }

    private static void viewAppointments() {
        ArrayList<Appointment> list = clinic.getAppointments();
        if (list.isEmpty()) { System.out.println("No appointments yet."); return; }
        for (Appointment a : list) System.out.println(a);
    }

    private static void addVaccination() throws InvalidInputException, PetNotFoundException {
        int petId = readRequiredInt("Pet ID: ");
        clinic.findPet(petId);
        String vaccine = readLine("Vaccine name: ");
        clinic.addVaccination(petId, vaccine);
        System.out.println("Vaccination record added.");
    }

    private static void ownerBillingSummary() throws InvalidInputException {
        int ownerId = readRequiredInt("Owner ID: ");
        double total = clinic.ownerBillingTotal(ownerId);
        System.out.println("Total billed to " + clinic.findOwner(ownerId).getName()
                + " (completed visits): Rs." + String.format("%.2f", total));
    }
}
