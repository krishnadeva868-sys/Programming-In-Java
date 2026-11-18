/** Message is safe to show to the user. */
public class RegistrationException extends Exception {
    public RegistrationException(String message) { super(message); }
}
class DuplicateRegistrationException extends RegistrationException {
    public DuplicateRegistrationException(String message) { super(message); }
}
