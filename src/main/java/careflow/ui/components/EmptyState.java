package careflow.ui.components;

// A reusable panel displayed when a screen has no records to show.

import careflow.ui.theme.Theme;

import javax.swing.*;
import java.awt.*;

public class EmptyState extends JPanel {

    public EmptyState(String title, String description) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Theme.SURFACE);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.HEADING_FONT);
        titleLabel.setForeground(Theme.TEXT);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel descriptionLabel = new JLabel(description);
        descriptionLabel.setFont(Theme.BODY_FONT);
        descriptionLabel.setForeground(Theme.MUTED_TEXT);
        descriptionLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        add(Box.createVerticalGlue());
        add(titleLabel);
        add(Box.createVerticalStrut(8));
        add(descriptionLabel);
        add(Box.createVerticalGlue());
    }
}