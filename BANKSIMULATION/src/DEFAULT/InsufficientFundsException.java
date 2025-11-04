package DEFAULT;
public class InsufficientFundsException extends Exception {

    // Constructor that accepts an error message
    public InsufficientFundsException(String message) {
        // Calls the constructor of the parent Exception class
        super(message);
    }

    // Optional: Another constructor that also accepts the difference (useful for logging)
    public InsufficientFundsException(String message, double needed) {
        this(message + " You need rs" + needed + " more.");
    }
}

