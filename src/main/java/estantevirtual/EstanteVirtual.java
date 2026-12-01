package estantevirtual;

import com.formdev.flatlaf.FlatLightLaf;
import estantevirtual.repository.JsonLibraryRepository;
import estantevirtual.view.MainFrame;
import java.io.IOException;
import java.nio.file.Path;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class EstanteVirtual {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FlatLightLaf.setup();
            try {
                openLibrary();
            } catch (IOException error) {
                JOptionPane.showMessageDialog(null, error.getMessage(), "Não foi possível abrir a estante",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private static void openLibrary() throws IOException {
        JsonLibraryRepository repository = new JsonLibraryRepository(Path.of("dados"));
        new MainFrame(repository, repository.load()).setVisible(true);
    }
}
