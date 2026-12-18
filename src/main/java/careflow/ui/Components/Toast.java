package careflow.ui.components;

// Shows a temporary non-blocking notification near the bottom of the window.

import careflow.ui.theme.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public final class Toast {

    private Toast() {
    }

    public static void show(
            Window owner,
            String message,
            int durationMillis) {

        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(
                    () -> show(owner, message, durationMillis)
            );
            return;
        }

        JWindow window = new JWindow(owner);

        JLabel label = new JLabel(message);
        label.setForeground(Color.WHITE);
        label.setFont(Theme.BODY_FONT);
        label.setBorder(new EmptyBorder(12, 18, 12, 18));

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Theme.PRIMARY_DARK);
        panel.add(label, BorderLayout.CENTER);

        window.setContentPane(panel);
        window.pack();

        if (owner != null && owner.isShowing()) {
            Point location = owner.getLocationOnScreen();

            int x = location.x + (owner.getWidth() - window.getWidth()) / 2;
            int y = location.y + owner.getHeight() - window.getHeight() - 35;

            window.setLocation(x, y);
        } else {
            window.setLocationRelativeTo(null);
        }

        window.setVisible(true);

        Timer timer = new Timer(
                Math.max(500, durationMillis),
                event -> window.dispose()
        );

        timer.setRepeats(false);
        timer.start();
    }

    public static void success(Window owner, String message) {
        show(owner, message, 2500);
    }

    public static void error(Window owner, String message) {
        show(owner, message, 3500);
    }
}