package careflow.core.exception;

// Indicates that a stored record could not be deserialized.
public class DataCorruptionException extends PersistenceException {

    private final int lineNumber;

    public DataCorruptionException(String message, int lineNumber) {
        super(message + " at line " + lineNumber);
        this.lineNumber = lineNumber;
    }

    public DataCorruptionException(String message,int lineNumber,Throwable cause) {

        super(message + " at line " + lineNumber, cause);
        this.lineNumber = lineNumber;
    }

    public int getLineNumber() {
        return lineNumber;
    }
}