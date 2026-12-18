package careflow.ui.theme;

// Central visual theme shared by CareFlow screens and reusable components.

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public final class Theme {

    public static final Color PRIMARY = new Color(36, 91, 140);
    public static final Color PRIMARY_DARK = new Color(27, 67, 105);
    public static final Color SECONDARY = new Color(92, 108, 124);

    public static final Color BACKGROUND = new Color(245, 247, 250);
    public static final Color SURFACE = Color.WHITE;
    public static final Color BORDER = new Color(220, 226, 232);

    public static final Color TEXT = new Color(40, 50, 60);
    public static final Color MUTED_TEXT = new Color(110, 120, 130);

    public static final Color SUCCESS = new Color(39, 145, 91);
    public static final Color WARNING = new Color(220, 153, 45);
    public static final Color DANGER = new Color(190, 65, 65);
    public static final Color INFO = new Color(52, 130, 180);

    public static final Font TITLE_FONT =
            new Font("SansSerif", Font.BOLD, 24);

    public static final Font HEADING_FONT =
            new Font("SansSerif", Font.BOLD, 17);

    public static final Font BODY_FONT =
            new Font("SansSerif", Font.PLAIN, 13);

    public static final Font SMALL_FONT =
            new Font("SansSerif", Font.PLAIN, 11);

    public static final int GAP_SMALL = 8;
    public static final int GAP_MEDIUM = 16;
    public static final int GAP_LARGE = 24;

    private Theme() {
    }

    public static JButton primaryButton(String text) {
        JButton button = new JButton(text);
        button.setFont(BODY_FONT);
        button.setForeground(Color.WHITE);
        button.setBackground(PRIMARY);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(9, 16, 9, 16));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    public static JButton secondaryButton(String text) {
        JButton button = new JButton(text);
        button.setFont(BODY_FONT);
        button.setForeground(TEXT);
        button.setBackground(SURFACE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(8, 15, 8, 15)
        ));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    public static JPanel card() {
        JPanel panel = new JPanel();
        panel.setBackground(SURFACE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(GAP_MEDIUM, GAP_MEDIUM,
                        GAP_MEDIUM, GAP_MEDIUM)
        ));
        return panel;
    }

    public static JLabel sectionHeader(String text) {
        JLabel label = new JLabel(text);
        label.setFont(HEADING_FONT);
        label.setForeground(TEXT);
        return label;
    }

    public static JPanel page() {
        JPanel panel = new JPanel(new BorderLayout(GAP_MEDIUM, GAP_MEDIUM));
        panel.setBackground(BACKGROUND);
        panel.setBorder(new EmptyBorder(
                GAP_LARGE, GAP_LARGE, GAP_LARGE, GAP_LARGE
        ));
        return panel;
    }
}