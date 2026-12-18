package careflow.core.exception;

// Indicates that the current user is not allowed to perform an operation.

public class NotAuthorizedException extends HospitalException {

    public NotAuthorizedException(String message) {
        super(message);
    }
}