package careflow.ui.components;

// Small helper that turns a Swing date spinner into java.time.LocalDate and back.

import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

public final class DateInput {

    private DateInput() {
    }

    public static JSpinner create(LocalDate initial) {
        JSpinner spinner = new JSpinner(new SpinnerDateModel());
        spinner.setEditor(new JSpinner.DateEditor(spinner, "yyyy-MM-dd"));
        set(spinner, initial);
        return spinner;
    }

    public static LocalDate get(JSpinner spinner) {
        Date date = (Date) spinner.getValue();
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    public static void set(JSpinner spinner, LocalDate value) {
        spinner.setValue(Date.from(value.atStartOfDay(ZoneId.systemDefault()).toInstant()));
    }
}
