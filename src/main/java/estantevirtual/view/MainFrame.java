package estantevirtual.view;

import estantevirtual.model.AudioBookModel;
import estantevirtual.model.MediaModel;
import estantevirtual.model.UserMediaModel;
import estantevirtual.model.UserModel;
import estantevirtual.model.enums.ReadingStatusEnum;
import estantevirtual.service.LibraryService;
import estantevirtual.service.MediaService;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Cursor;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;

import static estantevirtual.view.ShelfStyle.*;

public class MainFrame extends JFrame {
    private static final Locale PORTUGUESE = Locale.forLanguageTag("pt-BR");
    private final MediaService mediaService = new MediaService();
    private final LibraryService libraryService = new LibraryService();
    private final List<MediaModel> catalog = new ArrayList<>();
    private final Map<Long, BufferedImage> covers = new HashMap<>();
    private final JComboBox<UserModel> userSelector = new JComboBox<>();
    private final JButton addMediaButton = primary("Adicionar obra");
    private final JLabel levelLabel = label("—", 26, true, INK);
    private final JLabel xpLabel = label("—", 13, false, MUTED);
    private final JProgressBar xpBar = progressBar(10, 0);
    private final JLabel pagesLabel = label("—", 26, true, INK);
    private final JLabel listeningLabel = label("—", 26, true, INK);
    private final JLabel feedback = label(" ", 13, false, MUTED);
    private final JTextField catalogSearch = new JTextField(23);
    private final GalleryPage shelfPage = new GalleryPage();
    private final GalleryPage catalogPage = new GalleryPage();
    private final JTabbedPane tabs = new JTabbedPane();
    private final CardLayout pages = new CardLayout();
    private final JPanel content = new JPanel(pages);
    private final JPanel details = new JPanel(new BorderLayout(22, 16));
    private ReadingStatusEnum shelfFilter;
    private UserMediaModel openItem;
    private long nextUserId = 1L;
    private long nextMediaId = 1L;

    public MainFrame() {
        super("Estante Virtual");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(760, 630));
        setSize(1180, 850);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BACKGROUND);
        root.add(createHeader(), BorderLayout.NORTH);
        content.setBackground(BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(14, 26, 2, 26));
        content.add(createHome(), "home");
        details.setOpaque(false);
        content.add(details, "details");
        root.add(content, BorderLayout.CENTER);
        feedback.setBorder(BorderFactory.createEmptyBorder(5, 28, 10, 28));
        root.add(feedback, BorderLayout.SOUTH);
        setContentPane(root);

        userSelector.addActionListener(event -> {
            if (openItem != null && openItem.getUser() != activeUser()) {
                showHome();
            }
            feedback.setText(" ");
            refreshView();
        });
        addMediaButton.addActionListener(event -> addMedia());
        refreshView();
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, LINE),
                BorderFactory.createEmptyBorder(9, 26, 9, 26)));
        header.add(label("Estante Virtual", 23, true, INK), BorderLayout.WEST);

        DefaultListCellRenderer renderer = new DefaultListCellRenderer();
        userSelector.setRenderer((list, user, index, selected, hasFocus) ->
                renderer.getListCellRendererComponent(list, user == null ? "Nenhum usuário" : user.getName(),
                        index, selected, hasFocus));
        userSelector.setPreferredSize(new Dimension(144, 34));
        JLabel userLabel = label("Usuário ativo", 13, false, MUTED);
        userLabel.setLabelFor(userSelector);

        JButton newUserButton = button("Novo usuário");
        newUserButton.addActionListener(event -> createUser());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 9, 0));
        actions.setOpaque(false);
        actions.add(userLabel);
        actions.add(userSelector);
        actions.add(newUserButton);
        actions.add(addMediaButton);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel createHome() {
        JPanel home = new JPanel(new BorderLayout(0, 13));
        home.setOpaque(false);
        home.add(createDashboard(), BorderLayout.NORTH);

        JPanel shelf = new JPanel(new BorderLayout(0, 8));
        shelf.setOpaque(false);
        shelf.add(createFilters(), BorderLayout.NORTH);
        shelf.add(shelfPage.panel, BorderLayout.CENTER);

        JPanel catalogTab = new JPanel(new BorderLayout(0, 8));
        catalogTab.setOpaque(false);
        catalogSearch.putClientProperty("JTextField.placeholderText", "Buscar por título ou autor");
        catalogSearch.getAccessibleContext().setAccessibleName("Buscar por título ou autor");
        catalogSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { refreshCatalog(); }
            @Override public void removeUpdate(DocumentEvent event) { refreshCatalog(); }
            @Override public void changedUpdate(DocumentEvent event) { refreshCatalog(); }
        });
        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.LEADING, 0, 4));
        searchRow.setOpaque(false);
        searchRow.add(catalogSearch);
        catalogTab.add(searchRow, BorderLayout.NORTH);
        catalogTab.add(catalogPage.panel, BorderLayout.CENTER);

        tabs.addTab("Minha estante", shelf);
        tabs.addTab("Catálogo", catalogTab);
        home.add(tabs, BorderLayout.CENTER);
        return home;
    }

    private JPanel createDashboard() {
        JPanel dashboard = new JPanel(new GridBagLayout());
        dashboard.setOpaque(false);
        JPanel xpCard = statCard("Nível atual", levelLabel);
        JPanel quota = new JPanel(new BorderLayout(0, 7));
        quota.setOpaque(false);
        quota.add(xpLabel, BorderLayout.NORTH);
        xpBar.setPreferredSize(new Dimension(160, 9));
        xpBar.getAccessibleContext().setAccessibleName("Progresso para o próximo nível");
        quota.add(xpBar, BorderLayout.CENTER);
        xpCard.add(quota, BorderLayout.SOUTH);

        GridBagConstraints cell = new GridBagConstraints();
        cell.fill = GridBagConstraints.BOTH;
        cell.weightx = 2.1;
        cell.insets = new Insets(0, 0, 0, 12);
        dashboard.add(xpCard, cell);
        cell.weightx = 1;
        dashboard.add(statCard("Páginas lidas", pagesLabel), cell);
        cell.insets = new Insets(0, 0, 0, 0);
        dashboard.add(statCard("Tempo ouvido", listeningLabel), cell);
        return dashboard;
    }

    private JPanel statCard(String heading, JLabel value) {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        surface(card, 14);
        card.add(label(heading, 13, true, MUTED), BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private JPanel createFilters() {
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEADING, 7, 4));
        filters.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        addFilter(filters, group, "Todos", null);
        for (ReadingStatusEnum status : ReadingStatusEnum.values()) {
            addFilter(filters, group, statusLabel(status), status);
        }
        return filters;
    }

    private void addFilter(JPanel filters, ButtonGroup group, String title, ReadingStatusEnum status) {
        JToggleButton filter = new JToggleButton(title, status == null);
        filter.putClientProperty("JButton.buttonType", "roundRect");
        filter.setMargin(new Insets(5, 12, 5, 12));
        filter.addActionListener(event -> {
            shelfFilter = status;
            refreshShelf();
        });
        group.add(filter);
        filters.add(filter);
    }

    private UserModel activeUser() {
        return (UserModel) userSelector.getSelectedItem();
    }

    private void createUser() {
        String name = JOptionPane.showInputDialog(this, "Informe o nome do usuário:");
        if (name == null) {
            return;
        }
        if (name.isBlank()) {
            showError("Informe um nome de usuário.");
            return;
        }
        UserModel user = new UserModel(nextUserId++, name.strip());
        userSelector.addItem(user);
        userSelector.setSelectedItem(user);
    }

    private void refreshView() {
        UserModel user = activeUser();
        addMediaButton.setEnabled(user != null);
        levelLabel.setText(user == null ? "—" : Integer.toString(user.getLevel()));
        xpLabel.setText(user == null ? "Selecione um usuário"
                : user.getXp() + " / " + user.getXpForNextLevel() + " XP para o próximo nível");
        xpBar.setMaximum(user == null ? 10 : user.getXpForNextLevel());
        xpBar.setValue(user == null ? 0 : user.getXp());
        pagesLabel.setText(user == null ? "—" : String.format(PORTUGUESE, "%,d", user.getPagesRead()));
        listeningLabel.setText(user == null ? "—" : formatDuration(user.getSecondsListened()));
        refreshShelf();
        refreshCatalog();
        if (openItem != null) {
            refreshDetails();
        }
    }

    private void refreshShelf() {
        UserModel user = activeUser();
        if (user == null) {
            shelfPage.empty("Crie um usuário para começar", "Cada usuário tem sua própria estante.",
                    "Novo usuário", this::createUser);
            return;
        }
        List<UserMediaModel> items = user.getShelf().stream()
                .filter(item -> shelfFilter == null || item.getStatus() == shelfFilter)
                .toList();
        if (items.isEmpty()) {
            if (user.getShelf().isEmpty()) {
                shelfPage.empty("Sua estante está vazia", "Cadastre um livro ou audiolivro para começar.",
                        "Adicionar obra", this::addMedia);
            } else {
                shelfPage.empty("Nenhuma obra neste status", "Selecione outro filtro para ver suas obras.",
                        null, null);
            }
            return;
        }

        shelfPage.showCards(items.stream().map(item ->
                mediaCard(item.getMedia(), item, "Ver detalhes", () -> showDetails(item), true)).toList());
    }

    private void refreshCatalog() {
        UserModel user = activeUser();
        String query = catalogSearch.getText().strip().toLowerCase(PORTUGUESE);
        List<MediaModel> results = catalog.stream().filter(media ->
                media.getTitle().toLowerCase(PORTUGUESE).contains(query)
                        || media.getAuthor().toLowerCase(PORTUGUESE).contains(query)).toList();
        if (results.isEmpty()) {
            if (catalog.isEmpty()) {
                catalogPage.empty("O catálogo ainda não tem obras",
                        "As obras cadastradas ficam disponíveis para todos os usuários.",
                        user == null ? "Novo usuário" : "Adicionar obra",
                        user == null ? this::createUser : this::addMedia);
            } else {
                catalogPage.empty("Nenhuma obra encontrada", "Tente outro título ou autor.", null, null);
            }
            return;
        }

        Map<MediaModel, UserMediaModel> byMedia = new HashMap<>();
        if (user != null) {
            user.getShelf().forEach(item -> byMedia.put(item.getMedia(), item));
        }
        catalogPage.showCards(results.stream().map(media -> {
            UserMediaModel item = byMedia.get(media);
            if (item != null) {
                return mediaCard(media, item, "Ver na estante", () -> showDetails(item), true);
            }
            return mediaCard(media, null, "Adicionar à estante", () ->
                    applyShelfAction(() -> libraryService.addMedia(user, media), "Obra adicionada à estante."),
                    user != null);
        }).toList());
    }

    private JPanel mediaCard(MediaModel media, UserMediaModel item, String actionLabel, Runnable action,
                             boolean actionEnabled) {
        JPanel card = new JPanel(new BorderLayout(0, 9));
        surface(card, 11);
        MediaCover cover = new MediaCover(media instanceof AudioBookModel, covers.get(media.getId()), 136);
        if (actionEnabled) {
            cover.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            cover.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent event) {
                    if (SwingUtilities.isLeftMouseButton(event) && event.getClickCount() == 1) {
                        action.run();
                    }
                }
            });
        }
        card.add(cover, BorderLayout.NORTH);

        JPanel info = verticalPanel();
        JLabel title = label(media.getTitle(), 15, true, INK);
        title.setToolTipText(media.getTitle());
        JLabel author = label(media.getAuthor(), 12, false, MUTED);
        author.setToolTipText(media.getAuthor());
        info.add(title);
        info.add(Box.createVerticalStrut(3));
        info.add(author);
        info.add(Box.createVerticalStrut(7));
        info.add(label(mediaType(media) + " · " + media.formatSize(), 11, false, MUTED));
        info.add(Box.createVerticalStrut(6));
        if (item != null) {
            info.add(statusBadge(item.getStatus()));
            info.add(Box.createVerticalStrut(7));
            info.add(label(progressText(item), 11, false, MUTED));
            JProgressBar progress = mediaProgressBar(item);
            progress.setMaximumSize(new Dimension(Integer.MAX_VALUE, 8));
            progress.setAlignmentX(LEFT_ALIGNMENT);
            info.add(Box.createVerticalStrut(4));
            info.add(progress);
            info.add(Box.createVerticalStrut(6));
            info.add(label(ratingText(item), 11, false, MUTED));
        } else {
            info.add(Box.createVerticalStrut(60));
        }
        card.add(info, BorderLayout.CENTER);

        JButton button = button(actionLabel);
        button.getAccessibleContext().setAccessibleName(actionLabel + " — " + media.getTitle());
        button.setEnabled(actionEnabled);
        button.addActionListener(event -> action.run());
        card.add(button, BorderLayout.SOUTH);
        return card;
    }

    private void showDetails(UserMediaModel item) {
        openItem = item;
        refreshDetails();
        pages.show(content, "details");
    }

    private void showHome() {
        openItem = null;
        pages.show(content, "home");
    }

    private void refreshDetails() {
        UserMediaModel item = openItem;
        MediaModel media = item.getMedia();
        details.removeAll();

        JButton back = button("‹ Voltar");
        back.addActionListener(event -> showHome());
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEADING, 0, 0));
        top.setOpaque(false);
        top.add(back);
        details.add(top, BorderLayout.NORTH);

        JPanel coverCard = new JPanel(new BorderLayout(0, 12));
        surface(coverCard, 14);
        MediaCover cover = new MediaCover(media instanceof AudioBookModel, covers.get(media.getId()), 275);
        coverCard.add(cover, BorderLayout.NORTH);
        coverCard.add(label(mediaType(media) + " · " + media.formatSize(), 13, false, MUTED), BorderLayout.CENTER);
        JPanel left = new JPanel(new BorderLayout());
        left.setOpaque(false);
        left.setPreferredSize(new Dimension(248, 320));
        left.add(coverCard, BorderLayout.NORTH);
        details.add(left, BorderLayout.WEST);

        JPanel itemPanel = verticalPanel();
        surface(itemPanel, 22);
        itemPanel.add(label(media.getTitle(), 29, true, INK));
        itemPanel.add(Box.createVerticalStrut(5));
        itemPanel.add(label(media.getAuthor(), 15, false, MUTED));
        if (media.getGenre() != null && !media.getGenre().isBlank()) {
            itemPanel.add(Box.createVerticalStrut(5));
            itemPanel.add(label(media.getGenre(), 13, false, MUTED));
        }
        if (media.getDescription() != null && !media.getDescription().isBlank()) {
            JTextArea description = new JTextArea(media.getDescription(), 3, 28);
            description.setFont(itemPanel.getFont().deriveFont(13f));
            description.setForeground(MUTED);
            description.setEditable(false);
            description.setLineWrap(true);
            description.setWrapStyleWord(true);
            description.setBackground(SURFACE);
            description.setAlignmentX(LEFT_ALIGNMENT);
            JScrollPane descriptionScroll = new JScrollPane(description);
            descriptionScroll.setBorder(BorderFactory.createEmptyBorder());
            descriptionScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));
            descriptionScroll.setAlignmentX(LEFT_ALIGNMENT);
            itemPanel.add(Box.createVerticalStrut(12));
            itemPanel.add(descriptionScroll);
        }

        itemPanel.add(Box.createVerticalStrut(23));
        itemPanel.add(statusBadge(item.getStatus()));
        itemPanel.add(Box.createVerticalStrut(12));
        itemPanel.add(label(progressText(item), 14, true, INK));
        itemPanel.add(Box.createVerticalStrut(6));
        JProgressBar progress = mediaProgressBar(item);
        progress.setMaximumSize(new Dimension(Integer.MAX_VALUE, 10));
        progress.setAlignmentX(LEFT_ALIGNMENT);
        itemPanel.add(progress);
        itemPanel.add(Box.createVerticalStrut(13));
        itemPanel.add(label(ratingText(item), 14, false, MUTED));
        itemPanel.add(Box.createVerticalStrut(14));

        JPanel actions = new JPanel(new GridLayout(2, 2, 8, 8));
        actions.setOpaque(false);
        actions.setAlignmentX(LEFT_ALIGNMENT);
        JButton advance = primary("Atualizar progresso");
        advance.addActionListener(event -> updateProgress(item));
        actions.add(advance);
        JButton rate = button("Avaliar obra");
        rate.addActionListener(event -> rateMedia(item));
        actions.add(rate);
        JButton status = button("Alterar status");
        status.addActionListener(event -> changeStatus(item));
        actions.add(status);
        JButton remove = button("Remover obra");
        remove.setForeground(DANGER);
        remove.addActionListener(event -> removeMedia(item));
        actions.add(remove);
        actions.setMaximumSize(new Dimension(450, actions.getPreferredSize().height));
        itemPanel.add(actions);
        JPanel right = new JPanel(new BorderLayout());
        right.setOpaque(false);
        right.add(itemPanel, BorderLayout.NORTH);
        details.add(right, BorderLayout.CENTER);
        details.revalidate();
        details.repaint();
    }

    private void addMedia() {
        UserModel user = activeUser();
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
        typeField.addActionListener(event -> sizeLabel.setText(typeField.getSelectedIndex() == 0
                ? "Quantidade de páginas" : "Duração em segundos"));
        JButton chooseCover = button("Escolher imagem…");
        BufferedImage[] selectedCover = new BufferedImage[1];
        chooseCover.addActionListener(event -> {
            BufferedImage image = chooseCover();
            if (image != null) {
                selectedCover[0] = image;
                chooseCover.setText("Capa escolhida");
            }
        });

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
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
        form.add(new JLabel("Capa (opcional)"));
        form.add(chooseCover);

        while (JOptionPane.showConfirmDialog(this, form, "Adicionar obra",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                int size = Integer.parseInt(sizeField.getText().strip());
                String title = titleField.getText().strip();
                String author = authorField.getText().strip();
                String genre = genreField.getText().strip();
                String description = descriptionField.getText().strip();
                MediaModel media = typeField.getSelectedIndex() == 0
                        ? mediaService.createBook(nextMediaId, title, author, genre, description, size)
                        : mediaService.createAudioBook(nextMediaId, title, author, genre, description, size);
                libraryService.addMedia(user, media);
                catalog.add(media);
                if (selectedCover[0] != null) {
                    covers.put(media.getId(), selectedCover[0]);
                }
                nextMediaId++;
                refreshView();
                feedback.setText("Obra adicionada à estante.");
                return;
            } catch (NumberFormatException error) {
                showError(sizeLabel.getText() + ": informe um número inteiro válido.");
            } catch (IllegalArgumentException error) {
                showError(error.getMessage());
            }
        }
    }

    private BufferedImage chooseCover() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Escolher capa");
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new FileNameExtensionFilter("Imagens PNG e JPEG", "png", "jpg", "jpeg"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File file = chooser.getSelectedFile();
        try (var stream = ImageIO.createImageInputStream(file)) {
            if (stream == null) {
                throw new IOException("Imagem indisponível.");
            }
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) {
                throw new IOException("Formato de imagem desconhecido.");
            }
            var reader = readers.next();
            try {
                reader.setInput(stream);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                int step = Math.max(1, Math.max(width, height) / 600);
                var param = reader.getDefaultReadParam();
                param.setSourceSubsampling(step, step, 0, 0);
                return reader.read(0, param);
            } finally {
                reader.dispose();
            }
        } catch (IOException error) {
            showError("Não foi possível ler a capa. Escolha uma imagem PNG ou JPEG válida.");
            return null;
        }
    }

    private void updateProgress(UserMediaModel item) {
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
        }, "Progresso atualizado.");
    }

    private void rateMedia(UserMediaModel item) {
        String currentRating = item.getRating() == null ? "" : item.getRating().toString();
        editNumber("Avaliar obra", "Informe uma nota de 0 a 5. Exemplo: 4,5.", currentRating, input -> {
            double rating;
            try {
                rating = Double.parseDouble(input.replace(',', '.'));
            } catch (NumberFormatException error) {
                throw new IllegalArgumentException("Informe uma nota numérica de 0 a 5.");
            }
            libraryService.rateMedia(item, rating);
        }, "Avaliação salva.");
    }

    private void editNumber(String title, String prompt, String initialValue, Consumer<String> update,
                            String successMessage) {
        JTextField field = new JTextField(initialValue, 12);
        while (JOptionPane.showConfirmDialog(this, new Object[]{prompt, field}, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            if (applyShelfAction(() -> update.accept(field.getText().strip()), successMessage)) {
                return;
            }
        }
    }

    private void changeStatus(UserMediaModel item) {
        ReadingStatusEnum[] statuses = ReadingStatusEnum.values();
        List<String> labels = Arrays.stream(statuses).map(MainFrame::statusLabel).toList();
        String selected = (String) JOptionPane.showInputDialog(this,
                "Status atual: " + statusLabel(item.getStatus())
                        + ".\nMarcar como concluído registra o progresso total e o XP correspondente.",
                "Alterar status", JOptionPane.PLAIN_MESSAGE, null, labels.toArray(String[]::new),
                statusLabel(item.getStatus()));
        if (selected != null) {
            applyShelfAction(() -> libraryService.changeStatus(item, statuses[labels.indexOf(selected)]),
                    "Status atualizado.");
        }
    }

    private void removeMedia(UserMediaModel item) {
        int answer = JOptionPane.showConfirmDialog(this,
                "Remover “" + item.getMedia().getTitle() + "” da sua estante?",
                "Remover obra", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) {
            applyShelfAction(() -> {
                libraryService.removeMedia(item);
                showHome();
            }, "Obra removida da estante.");
        }
    }

    private boolean applyShelfAction(Runnable action, String successMessage) {
        try {
            action.run();
        } catch (IllegalArgumentException error) {
            showError(error.getMessage());
            return false;
        }
        refreshView();
        feedback.setText(successMessage);
        return true;
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Não foi possível concluir a ação",
                JOptionPane.ERROR_MESSAGE);
    }

    private static JPanel verticalPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        return panel;
    }

    private static String mediaType(MediaModel media) {
        return media instanceof AudioBookModel ? "Audiolivro" : "Livro";
    }

    private static JProgressBar mediaProgressBar(UserMediaModel item) {
        JProgressBar bar = progressBar(Math.max(1, item.getMedia().getTotalUnits()), item.getProgress());
        bar.getAccessibleContext().setAccessibleName(progressText(item));
        return bar;
    }

    private static String progressText(UserMediaModel item) {
        int total = item.getMedia().getTotalUnits();
        String units = item.getMedia() instanceof AudioBookModel
                ? formatDuration(item.getProgress()) + " / " + formatDuration(total)
                : item.getProgress() + " / " + total + " páginas";
        return units + " · " + Math.round(item.getProgressPercentage()) + "%";
    }

    private static String ratingText(UserMediaModel item) {
        return item.getRating() == null ? "Sem avaliação"
                : String.format(PORTUGUESE, "Nota %.1f de 5", item.getRating());
    }

    private static JLabel statusBadge(ReadingStatusEnum status) {
        Color foreground = switch (status) {
            case PLANNED -> new Color(0x3F4896);
            case IN_PROGRESS -> new Color(0x85600E);
            case COMPLETED -> new Color(0x16654F);
            case DROPPED -> new Color(0x8F3756);
        };
        Color background = switch (status) {
            case PLANNED -> new Color(0xEDEDF9);
            case IN_PROGRESS -> new Color(0xFFF3CF);
            case COMPLETED -> new Color(0xDCF2E9);
            case DROPPED -> new Color(0xF8E5ED);
        };
        JLabel badge = label(statusLabel(status), 11, true, foreground);
        badge.setOpaque(true);
        badge.setBackground(background);
        badge.setBorder(BorderFactory.createEmptyBorder(3, 7, 3, 7));
        return badge;
    }

    private static String statusLabel(ReadingStatusEnum status) {
        return switch (status) {
            case PLANNED -> "Planejado";
            case IN_PROGRESS -> "Em andamento";
            case COMPLETED -> "Concluído";
            case DROPPED -> "Abandonado";
        };
    }

    private static String formatDuration(long totalSeconds) {
        long hours = totalSeconds / 3600;
        long minutes = totalSeconds / 60 % 60;
        long seconds = totalSeconds % 60;
        return String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, seconds);
    }

    private static final class GalleryPage {
        private final CardLayout layout = new CardLayout();
        private final JPanel panel = new JPanel(layout);
        private final ShelfGallery gallery = new ShelfGallery();
        private final JPanel placeholder = new JPanel(new GridBagLayout());

        GalleryPage() {
            panel.setOpaque(false);
            placeholder.setOpaque(false);
            JScrollPane scroll = new JScrollPane(gallery);
            scroll.setBorder(BorderFactory.createEmptyBorder());
            scroll.getViewport().setBackground(BACKGROUND);
            scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            panel.add(scroll, "cards");
            panel.add(placeholder, "empty");
        }

        void showCards(List<JPanel> cards) {
            gallery.removeAll();
            cards.forEach(gallery::add);
            gallery.revalidate();
            gallery.repaint();
            layout.show(panel, "cards");
        }

        void empty(String heading, String description, String actionLabel, Runnable action) {
            placeholder.removeAll();
            JPanel emptyCard = verticalPanel();
            surface(emptyCard, 22);
            JLabel title = label(heading, 20, true, INK);
            JLabel explanation = label(description, 13, false, MUTED);
            title.setAlignmentX(CENTER_ALIGNMENT);
            explanation.setAlignmentX(CENTER_ALIGNMENT);
            emptyCard.add(title);
            emptyCard.add(Box.createVerticalStrut(7));
            emptyCard.add(explanation);
            if (action != null) {
                JButton button = primary(actionLabel);
                button.setAlignmentX(CENTER_ALIGNMENT);
                button.addActionListener(event -> action.run());
                emptyCard.add(Box.createVerticalStrut(15));
                emptyCard.add(button);
            }
            placeholder.add(emptyCard);
            placeholder.revalidate();
            placeholder.repaint();
            layout.show(panel, "empty");
        }
    }
}
