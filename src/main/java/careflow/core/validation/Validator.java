package careflow.core.validation;

// Shared validation rules used by the application's services and forms.

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.regex.Pattern;

public final class Validator {

    private static final Pattern EGYPTIAN_PHONE =Pattern.compile("^01[0125][0-9]{8}$");

    private Validator() {}

    public static boolean isValidName(String name) {
        return name != null && !name.isBlank();
    }

    public static boolean isValidPhone(String phone) {
        return phone != null&& EGYPTIAN_PHONE.matcher(phone.trim()).matches();
    }

    public static boolean isValidDate(LocalDate date) {
        return date != null && !date.isAfter(LocalDate.now());
    }

    public static boolean isValidMoney(BigDecimal amount) {
        return amount != null && amount.signum() >= 0;
    }

    public static boolean isPositiveMoney(BigDecimal amount) {
        return amount != null && amount.signum() > 0;
    }

    public static boolean isValidRequiredText(String value) {
        return value != null && !value.isBlank();
    }
}