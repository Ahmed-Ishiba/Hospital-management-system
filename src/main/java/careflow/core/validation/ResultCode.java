/*
 * ResultCode.java - the outcome codes carried by OperationResult.
 * SUCCESS marks an accepted operation; the remaining values let services report business
 * refusals (missing records, unauthorized actions, stock shortfalls, payment problems)
 * without throwing exceptions for expected cases.
 */
package careflow.core.validation;

public enum ResultCode {
    SUCCESS,
    VALIDATION_ERROR,
    UNAUTHORIZED,
    NOT_AUTHORIZED,
    NOT_FOUND,
    ALREADY_EXISTS,
    PERSISTENCE_ERROR,
    INTERNAL_ERROR,
    NOT_SUFFICIENT_STOCK,
    INVALID_AMOUNT,
    INVALID_TRANSITION,
    STOCK_SHORT,
    OVERPAYMENT,
    DUPLICATE_REFERENCE,
    INVOICE_PAID,
    DISCOUNT_LIMIT,
    DUPLICATE_PATIENT,
    PATIENT_INACTIVE,
    DOCTOR_INACTIVE,
    OUTSIDE_SCHEDULE,
    SLOT_TAKEN
}