import java.util.ArrayList;

/**
 * Abstract base class for all pets.
 * Demonstrates abstraction (abstract methods), encapsulation and polymorphism.
 */
public abstract class Pet {
    private static int counter = 1001;
    public static final int SENIOR_AGE = 8;
    public static final double SENIOR_SURCHARGE = 100.0;

    private final int petId;
    private String name;
    private double age;
    private final PetType type;
    private final Owner owner;
    private final ArrayList<String> vaccinations = new ArrayList<>();

    protected Pet(String name, double age, PetType type, Owner owner) throws InvalidInputException {
        setName(name);          // validate first so a failed attempt does not use up an ID
        setAge(age);
        this.type = type;
        this.owner = owner;
        this.petId = counter++;
    }

    // ---- abstract methods: every subclass must provide its own version ----
    public abstract double getConsultationFee();
    public abstract String getSpecialCare();

    // ---- getters / validated setters ----
    public int getPetId() { return petId; }
    public String getName() { return name; }
    public double getAge() { return age; }
    public PetType getType() { return type; }
    public Owner getOwner() { return owner; }
    public ArrayList<String> getVaccinations() { return vaccinations; }

    public void setName(String name) throws InvalidInputException {
        if (name == null || name.trim().isEmpty()) {
            throw new InvalidInputException("Pet name cannot be empty.");
        }
        this.name = name.trim();
    }

    public void setAge(double age) throws InvalidInputException {
        if (age < 0 || age > 40) {
            throw new InvalidInputException("Pet age must be between 0 and 40 years.");
        }
        this.age = age;
    }

    public void addVaccination(String vaccine) throws InvalidInputException {
        if (vaccine == null || vaccine.trim().isEmpty()) {
            throw new InvalidInputException("Vaccine name cannot be empty.");
        }
        vaccinations.add(vaccine.trim());
    }

    /** Base fee plus senior-pet surcharge. */
    public double getTotalConsultationFee() {
        return getConsultationFee() + (age > SENIOR_AGE ? SENIOR_SURCHARGE : 0);
    }

    @Override
    public String toString() {
        return String.format("Pet[ID=%d, Name=%s, Type=%s, Age=%.1f, Owner=%s, Base Fee=Rs.%.2f]",
                petId, name, type, age, owner.getName(), getConsultationFee());
    }
}
