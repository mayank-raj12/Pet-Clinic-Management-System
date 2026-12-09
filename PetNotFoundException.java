/** Thrown when a pet (or other record) cannot be found by ID. */
public class PetNotFoundException extends Exception {
    public PetNotFoundException(String message) {
        super(message);
    }
}
