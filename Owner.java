import java.util.ArrayList;

/** A pet owner. Demonstrates encapsulation with validation in setters. */
public class Owner {
    private static int counter = 1;

    private final int ownerId;
    private String name;
    private String phone;
    private String address;
    private final ArrayList<Pet> pets = new ArrayList<>();

    public Owner(String name, String phone, String address) throws InvalidInputException {
        setName(name);          // validate first so a failed attempt does not use up an ID
        setPhone(phone);
        setAddress(address);
        this.ownerId = counter++;
    }

    public int getOwnerId() { return ownerId; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getAddress() { return address; }
    public ArrayList<Pet> getPets() { return pets; }

    public void setName(String name) throws InvalidInputException {
        if (name == null || name.trim().isEmpty() || !name.matches("[A-Za-z .]+")) {
            throw new InvalidInputException("Owner name must contain only letters and spaces.");
        }
        this.name = name.trim();
    }

    public void setPhone(String phone) throws InvalidInputException {
        if (phone == null || !phone.matches("\\d{10}")) {
            throw new InvalidInputException("Phone number must be exactly 10 digits.");
        }
        this.phone = phone;
    }

    public void setAddress(String address) throws InvalidInputException {
        if (address == null || address.trim().isEmpty()) {
            throw new InvalidInputException("Address cannot be empty.");
        }
        this.address = address.trim();
    }

    public void addPet(Pet pet) { pets.add(pet); }

    @Override
    public String toString() {
        return String.format("Owner[ID=%d, Name=%s, Phone=%s, Address=%s, Pets=%d]",
                ownerId, name, phone, address, pets.size());
    }
}
