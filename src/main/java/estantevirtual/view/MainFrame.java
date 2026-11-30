package estantevirtual.view;

import estantevirtual.model.UserMediaModel;
import estantevirtual.model.UserModel;
import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

public class MainFrame extends JFrame {
    private final JComboBox<UserModel> userSelector = new JComboBox<>();
    private final DefaultListModel<String> shelfItems = new DefaultListModel<>();
    private final JLabel shelfTitle = new JLabel();
    private final JLabel experienceLabel = new JLabel();
    private long nextUserId = 1L;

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
        shelfPanel.add(new JScrollPane(new JList<>(shelfItems)), BorderLayout.CENTER);
        add(shelfPanel, BorderLayout.CENTER);

        JButton newUserButton = new JButton("Novo usuário");
        JPanel actionsPanel = new JPanel(new BorderLayout());
        actionsPanel.setBorder(BorderFactory.createTitledBorder("Ações"));
        actionsPanel.add(newUserButton, BorderLayout.NORTH);
        add(actionsPanel, BorderLayout.EAST);

        experienceLabel.setBorder(BorderFactory.createEmptyBorder(4, 12, 8, 12));
        add(experienceLabel, BorderLayout.SOUTH);

        newUserButton.addActionListener(event -> createUser());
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
        shelfItems.clear();

        if (user == null) {
            shelfTitle.setText("Cadastre um usuário para começar.");
            experienceLabel.setText("Nível — · XP —");
            return;
        }

        shelfTitle.setText("Estante de " + user.getName());
        for (UserMediaModel item : user.getShelf()) {
            shelfItems.addElement(item.getMedia().getTitle());
        }
        experienceLabel.setText("Nível " + user.getLevel() + " · XP " + user.getXp());
    }
}
