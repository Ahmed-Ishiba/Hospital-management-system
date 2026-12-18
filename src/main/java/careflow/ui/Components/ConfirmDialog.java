package careflow.ui.components;

// Displays a consistent confirmation dialog before a destructive action.

import javax.swing.*;
import java.awt.*;

public final class ConfirmDialog {

    private ConfirmDialog() {
    }

    public static boolean confirm(
            Component parent,
            String title,
            String message) {

        int result = JOptionPane.showConfirmDialog(
                parent,
                message,
                title,
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        return result == JOptionPane.YES_OPTION;
    }
}