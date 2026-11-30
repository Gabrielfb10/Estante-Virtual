package estantevirtual;

import estantevirtual.view.MainFrame;
import javax.swing.SwingUtilities;

public class EstanteVirtual {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MainFrame janela = new MainFrame();
            janela.setVisible(true);
        });
    }
}
