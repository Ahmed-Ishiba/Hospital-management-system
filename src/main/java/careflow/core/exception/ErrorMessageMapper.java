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
            case NOT_SUFFICIENT_STOCK, STOCK_SHORT ->
                    "There is not enough stock to complete this operation.";
            case INVALID_AMOUNT -> "The amount entered is not valid.";
            case INVALID_TRANSITION -> "This action is not allowed in the current state.";
            case OVERPAYMENT -> "The amount exceeds the outstanding balance.";
            case DUPLICATE_REFERENCE -> "This payment reference has already been used.";
            case INVOICE_PAID -> "This invoice has already been paid.";
            case DISCOUNT_LIMIT -> "The discount exceeds the allowed limit.";
            case DUPLICATE_PATIENT -> "A patient with the same name, birth date and phone already exists.";
            case PATIENT_INACTIVE -> "The patient record is inactive.";
            case DOCTOR_INACTIVE -> "The doctor is not accepting new appointments.";
            case OUTSIDE_SCHEDULE -> "The chosen time is outside the doctor's working schedule.";
            case SLOT_TAKEN -> "That time slot is already booked.";
            case PERSISTENCE_ERROR ->"The data could not be saved. Please try again.";
            case INTERNAL_ERROR -> "An unexpected system error occurred.";
        };
    }
}