/** A bird: overrides the abstract methods of Pet. */
public class Bird extends Pet {
    public Bird(String name, double age, Owner owner) throws InvalidInputException {
        super(name, age, PetType.BIRD, owner);
    }

    @Override
    public double getConsultationFee() { return 300.0; }

    @Override
    public String getSpecialCare() { return "Clean cage, balanced seed diet, wing and beak check."; }
}
