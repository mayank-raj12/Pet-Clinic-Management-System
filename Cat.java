/** A cat: overrides the abstract methods of Pet. */
public class Cat extends Pet {
    public Cat(String name, double age, Owner owner) throws InvalidInputException {
        super(name, age, PetType.CAT, owner);
    }

    @Override
    public double getConsultationFee() { return 400.0; }

    @Override
    public String getSpecialCare() { return "Indoor grooming, deworming and feline vaccination."; }
}
