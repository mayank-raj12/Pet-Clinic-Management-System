/** Thrown when user input fails validation (bad age, phone, date, empty name...). */
public class InvalidInputException extends Exception {
    public InvalidInputException(String message) {
        super(message);
    }
}
