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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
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
    private final JButton addExistingMediaButton = new JButton("Adicionar obra existente");
    private final JButton progressButton = new JButton("Atualizar progresso");
    private final JButton ratingButton = new JButton("Avaliar obra");
    private final JButton statusButton = new JButton("Alterar status");
    private final JButton removeButton = new JButton("Remover obra");
    private final List<MediaModel> catalog = new ArrayList<>();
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
        actionButtons.add(addExistingMediaButton);
        actionButtons.add(progressButton);
        actionButtons.add(ratingButton);
        actionButtons.add(statusButton);
        actionButtons.add(removeButton);
        JPanel actionsPanel = new JPanel(new BorderLayout());
        actionsPanel.setBorder(BorderFactory.createTitledBorder("Ações"));
        actionsPanel.add(actionButtons, BorderLayout.NORTH);
        add(actionsPanel, BorderLayout.EAST);

        experienceLabel.setBorder(BorderFactory.createEmptyBorder(4, 12, 8, 12));
        add(experienceLabel, BorderLayout.SOUTH);

        newUserButton.addActionListener(event -> createUser());
        addMediaButton.addActionListener(event -> addMedia());
        addExistingMediaButton.addActionListener(event -> addExistingMedia());
        progressButton.addActionListener(event -> updateProgress());
        ratingButton.addActionListener(event -> rateMedia());
        statusButton.addActionListener(event -> changeStatus());
        removeButton.addActionListener(event -> removeMedia());
        shelfTable.getSelectionModel().addListSelectionListener(event -> updateSelectionActions());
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
        addExistingMediaButton.setEnabled(user != null && !availableMedia(user).isEmpty());
        UserMediaModel selected = getSelectedMedia();
        shelfTable.clearSelection();
        displayedItems = user == null ? List.of() : List.copyOf(user.getShelf());
        shelfModel.setRowCount(0);
        for (UserMediaModel item : displayedItems) {
            addShelfRow(item);
        }
        emptyShelfLabel.setVisible(user != null && shelfModel.getRowCount() == 0);
        updateSelectionActions();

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
                catalog.add(media);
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

    private List<MediaModel> availableMedia(UserModel user) {
        return catalog.stream()
                .filter(media -> user.getShelf().stream().noneMatch(item -> item.getMedia() == media))
                .toList();
    }

    private void addExistingMedia() {
        UserModel user = (UserModel) userSelector.getSelectedItem();
        if (user == null) {
            return;
        }
        List<MediaModel> available = availableMedia(user);
        if (available.isEmpty()) {
            return;
        }

        JComboBox<MediaModel> mediaSelector = new JComboBox<>(available.toArray(MediaModel[]::new));
        DefaultListCellRenderer renderer = new DefaultListCellRenderer();
        mediaSelector.setRenderer((list, media, index, selected, hasFocus) -> {
            String label = media == null ? "" : media.getTitle() + " · " + media.getAuthor()
                    + " · " + media.formatSize();
            return renderer.getListCellRendererComponent(list, label, index, selected, hasFocus);
        });
        if (JOptionPane.showConfirmDialog(this, mediaSelector, "Adicionar obra existente",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            applyShelfAction(() -> libraryService.addMedia(user, (MediaModel) mediaSelector.getSelectedItem()));
        }
    }

    private void updateSelectionActions() {
        boolean hasSelection = shelfTable.getSelectedRow() >= 0;
        progressButton.setEnabled(hasSelection);
        ratingButton.setEnabled(hasSelection);
        statusButton.setEnabled(hasSelection);
        removeButton.setEnabled(hasSelection);
    }

    private void updateProgress() {
        UserMediaModel item = getSelectedMedia();
        if (item == null) {
            return;
        }
        MediaModel media = item.getMedia();
        String unit = media instanceof AudioBookModel ? "segundos" : "páginas";
        String message = "Progresso atual: " + item.getProgress() + " / " + media.getTotalUnits()
                + " " + unit + ".\nInforme a nova posição em " + unit + ".";
        editNumber("Atualizar progresso", message, Integer.toString(item.getProgress()), input -> {
            int progress;
            try {
                progress = Integer.parseInt(input);
            } catch (NumberFormatException error) {
                throw new IllegalArgumentException("Informe um número inteiro válido de " + unit + ".");
            }
            libraryService.updateProgress(item, progress);
        });
    }

    private void rateMedia() {
        UserMediaModel item = getSelectedMedia();
        if (item == null) {
            return;
        }
        String currentRating = item.getRating() == null ? "" : item.getRating().toString();
        editNumber("Avaliar obra", "Informe uma nota de 0 a 5. Exemplo: 4,5.", currentRating, input -> {
            double rating;
            try {
                rating = Double.parseDouble(input.replace(',', '.'));
            } catch (NumberFormatException error) {
                throw new IllegalArgumentException("Informe uma nota numérica de 0 a 5.");
            }
            libraryService.rateMedia(item, rating);
        });
    }

    private void editNumber(String title, String prompt, String initialValue,
                            Consumer<String> update) {
        JTextField field = new JTextField(initialValue, 12);
        while (JOptionPane.showConfirmDialog(this, new Object[]{prompt, field}, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            if (applyShelfAction(() -> update.accept(field.getText().strip()))) {
                return;
            }
        }
    }

    private void changeStatus() {
        UserMediaModel item = getSelectedMedia();
        if (item == null) {
            return;
        }
        ReadingStatusEnum[] statuses = ReadingStatusEnum.values();
        List<String> labels = Arrays.stream(statuses).map(this::statusLabel).toList();
        String selected = (String) JOptionPane.showInputDialog(this,
                "Status atual: " + statusLabel(item.getStatus())
                        + ".\nMarcar como concluído registra o progresso total e o XP correspondente.",
                "Alterar status", JOptionPane.PLAIN_MESSAGE, null, labels.toArray(String[]::new),
                statusLabel(item.getStatus()));
        if (selected != null) {
            applyShelfAction(() -> libraryService.changeStatus(item, statuses[labels.indexOf(selected)]));
        }
    }

    private void removeMedia() {
        UserMediaModel item = getSelectedMedia();
        if (item == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Remover “" + item.getMedia().getTitle() + "” da sua estante?",
                "Remover obra", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) {
            applyShelfAction(() -> libraryService.removeMedia(item));
        }
    }

    private boolean applyShelfAction(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException error) {
            JOptionPane.showMessageDialog(this, error.getMessage(), "Não foi possível concluir a ação",
                    JOptionPane.ERROR_MESSAGE);
            return false;
        }
        refreshView();
        return true;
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
