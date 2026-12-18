/*
enum to define permissions of any user
*/

package careflow.security;

public enum Permission {

    // Administration
    MANAGE_USERS,
    MANAGE_STAFF,
    MANAGE_CONFIGURATION,

    // Patients
    VIEW_PATIENTS,
    MANAGE_PATIENTS,

    // Doctors and appointments
    VIEW_DOCTORS,
    MANAGE_DOCTORS,
    VIEW_APPOINTMENTS,
    MANAGE_APPOINTMENTS,

    // Queue and consultation
    VIEW_QUEUE,
    MANAGE_QUEUE,
    VIEW_MEDICAL_RECORDS,
    MANAGE_MEDICAL_RECORDS,

    // Pharmacy
    VIEW_INVENTORY,
    MANAGE_INVENTORY,
    DISPENSE_MEDICATION,

    // Billing
    VIEW_BILLING,
    MANAGE_BILLING,

    // Reports and dashboard
    VIEW_DASHBOARD,
    VIEW_REPORTS
}