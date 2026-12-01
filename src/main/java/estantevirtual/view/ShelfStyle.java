package estantevirtual.view;

import java.awt.Color;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;

final class ShelfStyle {
    static final Color BACKGROUND = new Color(0xF4F5FA);
    static final Color SURFACE = Color.WHITE;
    static final Color INK = new Color(0x1A1D32);
    static final Color MUTED = new Color(0x5B6279);
    static final Color ACCENT = new Color(0x4A40B4);
    static final Color LINE = new Color(0xE2E4EE);
    static final Color DANGER = new Color(0x9D2944);

    private ShelfStyle() {
    }

    static JLabel label(String text, float size, boolean bold, Color color) {
        JLabel label = new JLabel(text);
        label.putClientProperty("html.disable", true);
        label.setFont(label.getFont().deriveFont(bold ? Font.BOLD : Font.PLAIN, size));
        label.setForeground(color);
        return label;
    }

    static JButton button(String text) {
        JButton button = new JButton(text);
        button.setMargin(new java.awt.Insets(7, 12, 7, 12));
        button.putClientProperty("JButton.buttonType", "roundRect");
        return button;
    }

    static JButton primary(String text) {
        JButton button = button(text);
        button.setBackground(ACCENT);
        button.setForeground(Color.WHITE);
        return button;
    }

    static void surface(JPanel panel, int padding) {
        panel.setOpaque(true);
        panel.setBackground(SURFACE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE, 1, true),
                BorderFactory.createEmptyBorder(padding, padding, padding, padding)));
    }

    static JProgressBar progressBar(int maximum, int value) {
        JProgressBar progress = new JProgressBar(0, maximum);
        progress.setValue(value);
        progress.setForeground(ACCENT);
        progress.setBackground(new Color(0xE8E6F6));
        return progress;
    }
}
