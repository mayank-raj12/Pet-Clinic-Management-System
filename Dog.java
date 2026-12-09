/** A dog: overrides the abstract methods of Pet. */
public class Dog extends Pet {
    public Dog(String name, double age, Owner owner) throws InvalidInputException {
        super(name, age, PetType.DOG, owner);
    }

    @Override
    public double getConsultationFee() { return 500.0; }

    @Override
    public String getSpecialCare() { return "Regular walks, rabies and distemper vaccination."; }
}
