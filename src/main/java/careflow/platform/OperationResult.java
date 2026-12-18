package careflow.core.validation;

public class OperationResult<T> {

    private final boolean ok;
    private final ResultCode code;
    private final String message;
    private final T value;

    private OperationResult(
            boolean ok,
            ResultCode code,
            String message,
            T value) {

        this.ok = ok;
        this.code = code;
        this.message = message;
        this.value = value;
    }

    // Successful operation
    public static <T> OperationResult<T> success(
            T value,
            String message) {

        return new OperationResult<>(
                true,
                ResultCode.SUCCESS,
                message,
                value
        );
    }

    // Failed operation
    public static <T> OperationResult<T> failure(
            ResultCode code,
            String message) {

        return new OperationResult<>(
                false,
                code,
                message,
                null
        );
    }

    // Accessors
    public boolean ok() {
        return ok;
    }

    public ResultCode code() {
        return code;
    }

    public String message() {
        return message;
    }

    public T value() {
        return value;
    }

    // Compatibility with your existing code
    public boolean isSuccessful() {
        return ok;
    }

    public T getData() {
        return value;
    }

    public String getMessage() {
        return message;
    }
}