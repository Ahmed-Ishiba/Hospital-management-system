/*
 * Role.java - the five staff roles recognised by CareFlow.
 * AuthorizationService maps each role to its set of permissions.
 */
package careflow.security;
public enum Role {
    ADMINISTRATOR,
    RECEPTIONIST,
    DOCTOR,
    PHARMACIST,
    ACCOUNTANT
}
