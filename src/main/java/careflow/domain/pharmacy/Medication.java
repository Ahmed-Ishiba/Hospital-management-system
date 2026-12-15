/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member D - pharmacy, prescriptions and billing
 *
 * TODO(D): implement this file.
 * - fields: code, name, form, strength, unitPrice (BigDecimal), active
 * - rename(...), deactivate(); catalogue entry used by stock and prescriptions
 * Keep the rules in the owner's module; do not edit files owned by other members.
 */
package careflow.domain.pharmacy;

import java.math.*;
import java.util.Objects;

public final class Medication {
    private final String code;
    private String name;
    private final String form;
    private final String strength;
    private BigDecimal unitPrice;
    private boolean active;

    public Medication(String code, String name, String form, String strength, BigDecimal unitPrice) {
        this.code = requireText(code, "code");
        this.name = requireText(name, "name");
        this.form = requireText(form, "form");
        this.strength = requireText(strength, "strength");
        this.unitPrice = requirePrice(unitPrice, "unitPrice");
        this.active = true;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getForm() {
        return form;
    }

    public String getStrength() {
        return strength;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public boolean isActive() {
        return active;
    }

    public void rename(String newName) {
        this.name = requireText(newName, "newName");
    }

    public void changeUnitPrice(BigDecimal newUnitPrice) {
        this.unitPrice = requirePrice(newUnitPrice, "newUnitPrice");
    }

    public void deactivate() {
        this.active = false;
    }

    public void activate() {
        this.active = true;
    }

    public String describe() {
        return name + " " + strength + " (" + form + ")";
    }

    private String requireText(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be null or empty");
        }
        return value;
    }

    private static BigDecimal requirePrice(BigDecimal value, String fieldName) {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(fieldName + " cannot be null or negative");
        }
        return value;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Medication medication && code.equals(medication.code);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(code);
    }

    @Override
    public String toString() {
        return code + " " + describe();
    }

}
