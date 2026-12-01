package estantevirtual.view;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.Rectangle;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JViewport;
import javax.swing.Scrollable;

final class ShelfGallery extends JPanel implements Scrollable {
    private static final int GAP = 16;
    private static final int MIN_CARD_WIDTH = 200;

    ShelfGallery() {
        setLayout(null);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(4, 1, 16, 8));
    }

    @Override
    public void setBounds(int x, int y, int width, int height) {
        boolean columnsChanged = columns(getWidth()) != columns(width);
        super.setBounds(x, y, width, height);
        if (columnsChanged) {
            revalidate();
        }
    }

    @Override
    public Dimension getPreferredSize() {
        int width = getParent() instanceof JViewport viewport ? viewport.getExtentSize().width : getWidth();
        if (width == 0) {
            width = 3 * (MIN_CARD_WIDTH + GAP);
        }
        int columns = columns(width);
        int rows = (getComponentCount() + columns - 1) / columns;
        Insets insets = getInsets();
        int height = rows * cardHeight() + Math.max(0, rows - 1) * GAP + insets.top + insets.bottom;
        return new Dimension(width, height);
    }

    @Override
    public void doLayout() {
        int columns = columns(getWidth());
        Insets insets = getInsets();
        int available = getWidth() - insets.left - insets.right - (columns - 1) * GAP;
        int width = Math.max(0, available / columns);
        int height = cardHeight();
        for (int index = 0; index < getComponentCount(); index++) {
            int x = insets.left + (index % columns) * (width + GAP);
            int y = insets.top + (index / columns) * (height + GAP);
            getComponent(index).setBounds(x, y, width, height);
        }
    }

    private int columns(int width) {
        Insets insets = getInsets();
        return Math.max(1, (width - insets.left - insets.right + GAP) / (MIN_CARD_WIDTH + GAP));
    }

    private int cardHeight() {
        int height = 0;
        for (Component child : getComponents()) {
            height = Math.max(height, child.getPreferredSize().height);
        }
        return height;
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }

    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) { return 24; }

    @Override
    public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
        return Math.max(24, visible.height - 24);
    }

    @Override
    public boolean getScrollableTracksViewportWidth() { return true; }

    @Override
    public boolean getScrollableTracksViewportHeight() { return false; }
}
