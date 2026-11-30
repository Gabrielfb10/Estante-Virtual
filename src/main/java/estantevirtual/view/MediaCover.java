package estantevirtual.view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import javax.swing.JComponent;

final class MediaCover extends JComponent {
    private final boolean audio;
    private final BufferedImage image;

    MediaCover(boolean audio, BufferedImage image, int height) {
        this.audio = audio;
        this.image = image;
        setPreferredSize(new Dimension(174, height));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.clip(new RoundRectangle2D.Double(0, 0, width, height, 18, 18));
            g.setPaint(new GradientPaint(0, 0, audio ? new Color(0x125B67) : new Color(0x303477),
                    width, height, audio ? new Color(0x2A998C) : new Color(0x706AC5)));
            g.fillRect(0, 0, width, height);
            if (image != null) {
                drawImage(g, width, height);
                return;
            }
            drawIllustration(g, width, height);
        } finally {
            g.dispose();
        }
    }

    private void drawImage(Graphics2D g, int width, int height) {
        g.setColor(new Color(0xF0F1F7));
        g.fillRect(0, 0, width, height);
        double scale = Math.min((double) width / image.getWidth(), (double) height / image.getHeight());
        int imageWidth = Math.max(1, (int) (image.getWidth() * scale));
        int imageHeight = Math.max(1, (int) (image.getHeight() * scale));
        g.drawImage(image, (width - imageWidth) / 2, (height - imageHeight) / 2, imageWidth, imageHeight, null);
    }

    private void drawIllustration(Graphics2D g, int width, int height) {
        g.setColor(new Color(255, 255, 255, 30));
        g.fillOval(width / 2, -height / 2, height * 2, height * 2);
        g.fillOval(-height / 2, height / 2, height, height);
        double scale = Math.min(width, height) / 120.0;
        g.translate(width / 2.0, height / 2.0);
        g.scale(scale, scale);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (audio) {
            int[] bars = {10, 20, 32, 42, 27, 15, 8};
            for (int i = 0; i < bars.length; i++) {
                int x = (i - 3) * 8;
                g.drawLine(x, -bars[i] / 2, x, bars[i] / 2);
            }
        } else {
            Path2D book = new Path2D.Double();
            book.moveTo(0, -16);
            book.quadTo(-10, -24, -24, -19);
            book.lineTo(-24, 15);
            book.quadTo(-10, 10, 0, 18);
            book.quadTo(10, 10, 24, 15);
            book.lineTo(24, -19);
            book.quadTo(10, -24, 0, -16);
            g.draw(book);
            g.drawLine(0, -16, 0, 18);
        }
    }
}
