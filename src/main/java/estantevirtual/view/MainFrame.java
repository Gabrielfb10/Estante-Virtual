package estantevirtual.view;

import estantevirtual.model.AudioBookModel;
import estantevirtual.model.MediaModel;
import estantevirtual.model.UserMediaModel;
import estantevirtual.model.UserModel;
import estantevirtual.model.enums.ReadingStatusEnum;
import estantevirtual.service.LibraryService;
import estantevirtual.service.MediaService;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

public class MainFrame extends JFrame {
    private final MediaService mediaService = new MediaService();
    private final LibraryService libraryService = new LibraryService();
    private final JComboBox<UserModel> userSelector = new JComboBox<>();
    private final JButton addMediaButton = new JButton("Adicionar obra");
    private final DefaultTableModel shelfModel = new DefaultTableModel(
            new String[]{"Título", "Autor", "Tipo", "Progresso", "Status", "Nota"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private List<UserMediaModel> displayedItems = List.of();
    private final JTable shelfTable = new JTable(shelfModel);
    private final JLabel shelfTitle = new JLabel();
    private final JLabel emptyShelfLabel = new JLabel("Sua estante está vazia.");
    private final JLabel experienceLabel = new JLabel();
    private long nextUserId = 1L;
    private long nextMediaId = 1L;

    public MainFrame() {
        super("Estante Virtual");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(800, 500);
        setLocationRelativeTo(null);

        JPanel top = new JPanel();
        JLabel userLabel = new JLabel("Usuário ativo");
        userLabel.setLabelFor(userSelector);
        DefaultListCellRenderer userRenderer = new DefaultListCellRenderer();
        userSelector.setRenderer((list, user, index, selected, hasFocus) -> {
            String name = user == null ? "Nenhum usuário selecionado" : user.getName();
            return userRenderer.getListCellRendererComponent(list, name, index, selected, hasFocus);
        });
        top.add(userLabel);
        top.add(userSelector);
        add(top, BorderLayout.NORTH);

        JPanel shelfPanel = new JPanel(new BorderLayout(0, 8));
        shelfPanel.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        shelfPanel.add(shelfTitle, BorderLayout.NORTH);
        shelfTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        shelfTable.setFillsViewportHeight(true);
        shelfTable.getColumnModel().getColumn(3).setPreferredWidth(145);
        shelfPanel.add(new JScrollPane(shelfTable), BorderLayout.CENTER);
        shelfPanel.add(emptyShelfLabel, BorderLayout.SOUTH);
        add(shelfPanel, BorderLayout.CENTER);

        JButton newUserButton = new JButton("Novo usuário");
        JPanel actionButtons = new JPanel(new GridLayout(0, 1, 0, 4));
        actionButtons.add(newUserButton);
        actionButtons.add(addMediaButton);
        JPanel actionsPanel = new JPanel(new BorderLayout());
        actionsPanel.setBorder(BorderFactory.createTitledBorder("Ações"));
        actionsPanel.add(actionButtons, BorderLayout.NORTH);
        add(actionsPanel, BorderLayout.EAST);

        experienceLabel.setBorder(BorderFactory.createEmptyBorder(4, 12, 8, 12));
        add(experienceLabel, BorderLayout.SOUTH);

        newUserButton.addActionListener(event -> createUser());
        addMediaButton.addActionListener(event -> addMedia());
        userSelector.addActionListener(event -> refreshView());
        refreshView();
    }

    private void createUser() {
        String name = JOptionPane.showInputDialog(this, "Informe o nome do usuário:");
        if (name == null) {
            return;
        }
        if (name.isBlank()) {
            JOptionPane.showMessageDialog(this, "Informe um nome de usuário!");
            return;
        }

        UserModel user = new UserModel(nextUserId++, name.strip());
        userSelector.addItem(user);
        userSelector.setSelectedItem(user);
    }

    private void refreshView() {
        UserModel user = (UserModel) userSelector.getSelectedItem();
        addMediaButton.setEnabled(user != null);
        UserMediaModel selected = getSelectedMedia();
        shelfTable.clearSelection();
        displayedItems = user == null ? List.of() : List.copyOf(user.getShelf());
        shelfModel.setRowCount(0);
        for (UserMediaModel item : displayedItems) {
            addShelfRow(item);
        }
        emptyShelfLabel.setVisible(user != null && shelfModel.getRowCount() == 0);

        if (user == null) {
            shelfTitle.setText("Cadastre um usuário para começar.");
            experienceLabel.setText("Nível — · XP —");
            return;
        }

        shelfTitle.setText("Estante de " + user.getName());
        experienceLabel.setText("Nível " + user.getLevel() + " · XP " + user.getXp());

        int modelRow = selected == null ? -1 : displayedItems.indexOf(selected);
        if (modelRow >= 0) {
            int viewRow = shelfTable.convertRowIndexToView(modelRow);
            if (viewRow >= 0) {
                shelfTable.setRowSelectionInterval(viewRow, viewRow);
            }
        }
    }

    private void addMedia() {
        UserModel user = (UserModel) userSelector.getSelectedItem();
        if (user == null) {
            return;
        }

        JComboBox<String> typeField = new JComboBox<>(new String[]{"Livro", "Audiolivro"});
        JTextField titleField = new JTextField(20);
        JTextField authorField = new JTextField(20);
        JTextField genreField = new JTextField(20);
        JTextField descriptionField = new JTextField(20);
        JTextField sizeField = new JTextField(20);
        JLabel sizeLabel = new JLabel("Quantidade de páginas");
        sizeLabel.setLabelFor(sizeField);
        typeField.addActionListener(event -> {
            if (typeField.getSelectedIndex() == 0) {
                sizeLabel.setText("Quantidade de páginas");
            } else {
                sizeLabel.setText("Duração em segundos");
            }
        });

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 6));
        form.add(new JLabel("Tipo de mídia"));
        form.add(typeField);
        form.add(new JLabel("Título"));
        form.add(titleField);
        form.add(new JLabel("Autor"));
        form.add(authorField);
        form.add(new JLabel("Gênero (opcional)"));
        form.add(genreField);
        form.add(new JLabel("Descrição (opcional)"));
        form.add(descriptionField);
        form.add(sizeLabel);
        form.add(sizeField);

        while (JOptionPane.showConfirmDialog(this, form, "Adicionar obra",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                int size = Integer.parseInt(sizeField.getText().strip());
                String title = titleField.getText().strip();
                String author = authorField.getText().strip();
                String genre = genreField.getText().strip();
                String description = descriptionField.getText().strip();

                MediaModel media;
                if (typeField.getSelectedIndex() == 0) {
                    media = mediaService.createBook(nextMediaId, title, author, genre, description, size);
                } else {
                    media = mediaService.createAudioBook(nextMediaId, title, author, genre, description, size);
                }
                libraryService.addMedia(user, media);
                nextMediaId++;
            } catch (NumberFormatException error) {
                JOptionPane.showMessageDialog(this, sizeLabel.getText() + ": informe um número inteiro válido.",
                        "Dados inválidos", JOptionPane.ERROR_MESSAGE);
                continue;
            } catch (IllegalArgumentException error) {
                JOptionPane.showMessageDialog(this, error.getMessage(), "Dados inválidos", JOptionPane.ERROR_MESSAGE);
                continue;
            }

            refreshView();
            return;
        }
    }

    private UserMediaModel getSelectedMedia() {
        int viewRow = shelfTable.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        return displayedItems.get(shelfTable.convertRowIndexToModel(viewRow));
    }

    private void addShelfRow(UserMediaModel item) {
        MediaModel media = item.getMedia();
        String type = "Livro";
        String progress = item.getProgress() + " / " + media.getTotalUnits() + " páginas";
        if (media instanceof AudioBookModel) {
            type = "Audiolivro";
            progress = formatDuration(item.getProgress()) + " / " + formatDuration(media.getTotalUnits());
        }

        String rating = "—";
        if (item.getRating() != null) {
            rating = String.format(Locale.forLanguageTag("pt-BR"), "%.1f", item.getRating());
        }

        shelfModel.addRow(new Object[]{
                media.getTitle(), media.getAuthor(), type, progress, statusLabel(item.getStatus()), rating
        });
    }

    private String statusLabel(ReadingStatusEnum status) {
        return switch (status) {
            case PLANNED -> "Planejado";
            case IN_PROGRESS -> "Em andamento";
            case COMPLETED -> "Concluído";
            case DROPPED -> "Abandonado";
        };
    }

    private String formatDuration(int totalSeconds) {
        int hours = totalSeconds / 3600;
        int minutes = (totalSeconds % 3600) / 60;
        int seconds = totalSeconds % 60;
        return String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, seconds);
    }
}
