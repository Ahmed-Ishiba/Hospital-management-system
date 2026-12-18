package careflow.ui.components;

// Displays a compact colored label for record and workflow statuses.

import careflow.ui.theme.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Locale;

public class StatusBadge extends JLabel {

    public StatusBadge(String status) {
        super(status == null ? "UNKNOWN" : status);

        setFont(new Font("SansSerif", Font.BOLD, 11));
        setOpaque(true);
        setBorder(new EmptyBorder(5, 9, 5, 9));
        setHorizontalAlignment(SwingConstants.CENTER);

        applyStatusColor(status);
    }

    private void applyStatusColor(String status) {
        String normalized = status == null
                ? ""
                : status.toUpperCase(Locale.ROOT);

        switch (normalized) {
            case "ACTIVE", "COMPLETED", "PAID", "DONE",
                    "AVAILABLE", "SUCCESS" -> {
                setBackground(new Color(224, 243, 233));
                setForeground(Theme.SUCCESS);
            }

            case "PENDING", "BOOKED", "WAITING", "CALLED",
                    "IN_PROGRESS", "IN_CONSULTATION" -> {
                setBackground(new Color(255, 243, 220));
                setForeground(new Color(155, 105, 25));
            }

            case "CANCELLED", "INACTIVE", "NO_SHOW", "NO_RESPONSE",
                    "FAILED", "REJECTED" -> {
                setBackground(new Color(250, 228, 228));
                setForeground(Theme.DANGER);
            }

            default -> {
                setBackground(new Color(230, 237, 245));
                setForeground(Theme.INFO);
            }
        }
    }
}