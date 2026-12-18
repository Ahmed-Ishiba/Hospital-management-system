package careflow.core.exception;

// Converts operation result codes into readable messages for the GUI.

import careflow.core.validation.ResultCode;

public final class ErrorMessageMapper {

    private ErrorMessageMapper() {
    }

    public static String toMessage(ResultCode code, String originalMessage) {
        if (originalMessage != null && !originalMessage.isBlank()) {
            return originalMessage;
        }

        if (code == null) {
            return "An unexpected error occurred.";
        }

        return switch (code) {
            case SUCCESS -> "Operation completed successfully.";
            case VALIDATION_ERROR -> "Please check the entered information.";
            case UNAUTHORIZED, NOT_AUTHORIZED ->"You are not authorized to perform this operation.";
            case NOT_FOUND -> "The requested record was not found.";
            case ALREADY_EXISTS -> "This record already exists.";
            case PERSISTENCE_ERROR ->"The data could not be saved. Please try again.";
            case INTERNAL_ERROR -> "An unexpected system error occurred.";
        };
    }
}