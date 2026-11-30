package estantevirtual;

import com.formdev.flatlaf.FlatLightLaf;
import estantevirtual.view.MainFrame;
import javax.swing.SwingUtilities;

public class EstanteVirtual {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FlatLightLaf.setup();
            MainFrame janela = new MainFrame();
            janela.setVisible(true);
        });
    }
}
