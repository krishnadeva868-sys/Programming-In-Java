/** Business-rule or validation failure with a message that is safe to show to the user. */
public class FeeException extends Exception {
    public FeeException(String message) { super(message); }
}
