package com.mycompany.hospitalsystem.gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

import com.mycompany.hospitalsystem.backend.hospitalFacade.HospitalFacade;
import com.mycompany.hospitalsystem.backend.userManagement.User;

public final class HomeFrame extends JFrame {

    private static final Color SIDEBAR_COLOR = new Color(15, 42, 64);
    private static final Color SIDEBAR_ACTIVE = new Color(34, 82, 116);
    private static final Color PAGE_BACKGROUND = new Color(244, 247, 250);
    private static final Color TEXT_COLOR = new Color(37, 59, 80);

    private final HospitalFacade hospitalFacade;
    private final User user;
    private final List<String> visiblePanels;
    private final CardLayout panelLayout = new CardLayout();
    private final JPanel panelCards = new JPanel(panelLayout);
    private final JLabel pageTitle = new JLabel();
    private final JLabel pageSubtitle = new JLabel();
    private final Map<String, JButton> navigationButtons = new LinkedHashMap<>();

    public HomeFrame(HospitalFacade hospitalFacade, User user) {
        if (hospitalFacade == null || user == null) {
            throw new IllegalArgumentException("Hospital facade and user are required");
        }

        this.hospitalFacade = hospitalFacade;
        this.user = user;
        visiblePanels = panelsForRole(user.getRole());

        setTitle("JAM - Hospital System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(980, 640));
        setSize(1220, 780);
        setLayout(new BorderLayout());
        add(createSidebar(), BorderLayout.WEST);
        add(createMainArea(), BorderLayout.CENTER);

        showPanel("Overview");
        setLocationRelativeTo(null);
    }

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(SIDEBAR_COLOR);
        sidebar.setPreferredSize(new Dimension(220, 0));

        JPanel brand = new JPanel();
        brand.setBackground(SIDEBAR_COLOR);
        brand.setBorder(BorderFactory.createEmptyBorder(22, 18, 24, 12));
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        JLabel name = new JLabel("+ JAM");
        name.setForeground(Color.WHITE);
        name.setFont(name.getFont().deriveFont(Font.BOLD, 21f));
        JLabel subtitle = new JLabel("HOSPITAL SYSTEM");
        subtitle.setForeground(new Color(175, 198, 215));
        subtitle.setFont(subtitle.getFont().deriveFont(Font.PLAIN, 9f));
        brand.add(name);
        brand.add(Box.createVerticalStrut(3));
        brand.add(subtitle);
        sidebar.add(brand, BorderLayout.NORTH);

        JPanel navigation = new JPanel();
        navigation.setBackground(SIDEBAR_COLOR);
        navigation.setBorder(BorderFactory.createEmptyBorder(0, 10, 12, 10));
        navigation.setLayout(new BoxLayout(navigation, BoxLayout.Y_AXIS));

        for (String panel : visiblePanels) {
            JButton button = new JButton(panel);
            button.setHorizontalAlignment(SwingConstants.LEFT);
            button.setFocusPainted(false);
            button.setForeground(new Color(213, 226, 236));
            button.setBackground(SIDEBAR_COLOR);
            button.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 8));
            button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            button.addActionListener(event -> showPanel(panel));
            navigationButtons.put(panel, button);
            navigation.add(button);
            navigation.add(Box.createVerticalStrut(4));
        }
        sidebar.add(navigation, BorderLayout.CENTER);

        JPanel account = new JPanel(new BorderLayout(8, 4));
        account.setBackground(new Color(24, 59, 84));
        account.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(8, 10, 12, 10),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        JLabel identity = new JLabel("<html><b>" + escapeHtml(user.getFullName())
                + "</b><br><span style='color:#b5c8d8'>" + escapeHtml(user.getRole())
                + "</span></html>");
        identity.setForeground(Color.WHITE);
        account.add(identity, BorderLayout.CENTER);
        JButton signOut = new JButton("Sign out");
        signOut.setFocusPainted(false);
        signOut.addActionListener(event -> {
            new LoginFrame(hospitalFacade).setVisible(true);
            dispose();
        });
        account.add(signOut, BorderLayout.SOUTH);
        sidebar.add(account, BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel createMainArea() {
        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(PAGE_BACKGROUND);
        main.add(createHeader(), BorderLayout.NORTH);

        for (String panel : visiblePanels) {
            JPanel content = panel.equals("Overview")
                    ? createOverviewPanel()
                    : panel.equals("Patients")
                            ? new PatientsPanel(hospitalFacade,
                                    user.getRole().equalsIgnoreCase("Admin")
                                            || user.getRole().equalsIgnoreCase("Receptionist"))
                    : panel.equals("Users")
                            ? new UserManagementPanel(hospitalFacade)
                    : panel.equals("Doctors & Departments")
                            ? new DoctorsDepartmentsPanel(hospitalFacade)
                            : createModulePanel(panel);
            panelCards.add(panel.equals("Patients") || panel.equals("Users")
                    || panel.equals("Doctors & Departments")
                    ? content : new JScrollPane(content), panel);
        }
        panelCards.setBackground(PAGE_BACKGROUND);
        panelCards.setBorder(BorderFactory.createEmptyBorder(18, 20, 20, 20));
        main.add(panelCards, BorderLayout.CENTER);
        return main;
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 8));
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(222, 230, 237)),
                BorderFactory.createEmptyBorder(17, 22, 15, 22)));

        JPanel titleArea = new JPanel();
        titleArea.setBackground(Color.WHITE);
        titleArea.setLayout(new BoxLayout(titleArea, BoxLayout.Y_AXIS));
        pageTitle.setFont(pageTitle.getFont().deriveFont(Font.BOLD, 21f));
        pageTitle.setForeground(TEXT_COLOR);
        pageSubtitle.setForeground(new Color(115, 134, 151));
        pageSubtitle.setFont(pageSubtitle.getFont().deriveFont(11f));
        titleArea.add(pageTitle);
        titleArea.add(Box.createVerticalStrut(3));
        titleArea.add(pageSubtitle);
        header.add(titleArea, BorderLayout.WEST);

        JLabel sessionStatus = new JLabel("  LOCAL SESSION  ");
        sessionStatus.setOpaque(true);
        sessionStatus.setBackground(new Color(231, 246, 243));
        sessionStatus.setForeground(new Color(31, 135, 105));
        sessionStatus.setBorder(BorderFactory.createEmptyBorder(7, 8, 7, 8));
        header.add(sessionStatus, BorderLayout.EAST);
        return header;
    }

    private JPanel createOverviewPanel() {
        JPanel overview = new JPanel();
        overview.setBackground(PAGE_BACKGROUND);
        overview.setLayout(new BoxLayout(overview, BoxLayout.Y_AXIS));

        JPanel welcome = new JPanel(new BorderLayout(12, 8));
        welcome.setBackground(Color.WHITE);
        welcome.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 230, 237)),
                BorderFactory.createEmptyBorder(20, 22, 20, 22)));
        JLabel welcomeText = new JLabel("<html><b>Welcome back, "
                + escapeHtml(user.getFullName()) + "</b><br><span style='color:#71869a'>"
                + "Choose a workspace below or from the sidebar to get started.</span></html>");
        welcomeText.setForeground(TEXT_COLOR);
        welcomeText.setFont(welcomeText.getFont().deriveFont(15f));
        welcome.add(welcomeText, BorderLayout.CENTER);
        overview.add(welcome);
        overview.add(Box.createVerticalStrut(16));

        JPanel summaryCards = new JPanel(new GridLayout(1, 3, 12, 0));
        summaryCards.setOpaque(false);
        summaryCards.add(createSummaryCard("YOUR ROLE", user.getRole(),
                "Access is limited to your assigned workspaces."));
        summaryCards.add(createSummaryCard("AVAILABLE PANELS",
                Integer.toString(visiblePanels.size()), "Workspaces available for this account."));
        summaryCards.add(createSummaryCard("SESSION", "Active",
                "Signed in as " + user.getUsername() + "."));
        overview.add(summaryCards);
        overview.add(Box.createVerticalStrut(20));

        JLabel sectionTitle = new JLabel("Your workspaces");
        sectionTitle.setForeground(TEXT_COLOR);
        sectionTitle.setFont(sectionTitle.getFont().deriveFont(Font.BOLD, 16f));
        sectionTitle.setAlignmentX(LEFT_ALIGNMENT);
        overview.add(sectionTitle);
        overview.add(Box.createVerticalStrut(10));

        JPanel shortcuts = new JPanel(new GridLayout(0, 2, 12, 12));
        shortcuts.setOpaque(false);
        for (String panel : visiblePanels) {
            if (!panel.equals("Overview")) {
                shortcuts.add(createShortcut(panel));
            }
        }
        overview.add(shortcuts);
        overview.add(Box.createVerticalStrut(16));
        overview.setBorder(BorderFactory.createEmptyBorder(2, 2, 12, 2));
        return overview;
    }

    private JPanel createSummaryCard(String heading, String value, String detail) {
        JPanel card = new JPanel();
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 230, 237)),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel headingLabel = new JLabel(heading);
        headingLabel.setForeground(new Color(110, 132, 150));
        headingLabel.setFont(headingLabel.getFont().deriveFont(Font.BOLD, 10f));
        JLabel valueLabel = new JLabel(value);
        valueLabel.setForeground(new Color(33, 75, 110));
        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD, 20f));
        JLabel detailLabel = new JLabel(detail);
        detailLabel.setForeground(new Color(123, 142, 158));
        detailLabel.setFont(detailLabel.getFont().deriveFont(10f));
        card.add(headingLabel);
        card.add(Box.createVerticalStrut(8));
        card.add(valueLabel);
        card.add(Box.createVerticalStrut(4));
        card.add(detailLabel);
        return card;
    }

    private JPanel createShortcut(String panel) {
        JPanel shortcut = new JPanel(new BorderLayout(8, 10));
        shortcut.setBackground(Color.WHITE);
        shortcut.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 230, 237)),
                BorderFactory.createEmptyBorder(15, 16, 15, 16)));
        JLabel title = new JLabel(panel);
        title.setForeground(TEXT_COLOR);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        JLabel description = new JLabel("<html><body style='width:220px;color:#71869a'>"
                + descriptionFor(panel) + "</body></html>");
        JButton open = new JButton("Open");
        open.addActionListener(event -> showPanel(panel));
        shortcut.add(title, BorderLayout.NORTH);
        shortcut.add(description, BorderLayout.CENTER);
        shortcut.add(open, BorderLayout.EAST);
        return shortcut;
    }

    private JPanel createModulePanel(String panel) {
        JPanel module = new JPanel(new BorderLayout(12, 12));
        module.setBackground(PAGE_BACKGROUND);

        JPanel intro = new JPanel();
        intro.setBackground(Color.WHITE);
        intro.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 230, 237)),
                BorderFactory.createEmptyBorder(20, 22, 20, 22)));
        intro.setLayout(new BoxLayout(intro, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(panel);
        title.setForeground(TEXT_COLOR);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        JLabel description = new JLabel("<html><body style='width:560px;color:#71869a'>"
                + descriptionFor(panel) + "</body></html>");
        description.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        intro.add(title);
        intro.add(description);
        module.add(intro, BorderLayout.NORTH);

        JPanel placeholder = new JPanel(new BorderLayout());
        placeholder.setBackground(Color.WHITE);
        placeholder.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 230, 237)),
                BorderFactory.createEmptyBorder(22, 22, 22, 22)));
        JLabel message = new JLabel("This workspace is ready for its next feature.",
                SwingConstants.CENTER);
        message.setForeground(new Color(115, 134, 151));
        placeholder.add(message, BorderLayout.CENTER);
        module.add(placeholder, BorderLayout.CENTER);
        return module;
    }

    private String descriptionFor(String panel) {
        switch (panel) {
            case "Patients":
                return "Register patients, update contact details and review patient records.";
            case "Appointments":
                return "Book, reschedule and review appointments and doctor availability.";
            case "Patient Queue":
                return "Check patients in, view the waiting queue and call the next patient.";
            case "Consultations":
                return "Review medical history and record consultation details and prescriptions.";
            case "Pharmacy":
                return "Review prescriptions, dispense medication and manage inventory.";
            case "Billing":
                return "Create invoices, record payments and review outstanding balances.";
            case "Reports":
                return "Review hospital activity, operational summaries and billing reports.";
            case "Users":
                return "Manage staff accounts and their hospital-system roles.";
            case "Doctors & Departments":
                return "Manage doctors, specialties, departments, fees and working schedules.";
            default:
                return "Hospital operations workspace.";
        }
    }

    private void showPanel(String panel) {
        if (!visiblePanels.contains(panel)) {
            return;
        }
        pageTitle.setText(panel.equals("Overview") ? "Dashboard" : panel);
        pageSubtitle.setText(panel.equals("Overview")
                ? "Hospital operations  |  " + user.getRole() + " workspace"
                : descriptionFor(panel));
        panelLayout.show(panelCards, panel);

        for (Map.Entry<String, JButton> entry : navigationButtons.entrySet()) {
            boolean selected = entry.getKey().equals(panel);
            entry.getValue().setBackground(selected ? SIDEBAR_ACTIVE : SIDEBAR_COLOR);
            entry.getValue().setForeground(selected ? Color.WHITE : new Color(213, 226, 236));
        }
    }

    private static List<String> panelsForRole(String role) {
        if (role == null) {
            return List.of("Overview");
        }
        switch (role.toLowerCase(Locale.ROOT)) {
            case "admin":
                return Arrays.asList("Overview", "Patients", "Appointments", "Patient Queue",
                        "Consultations", "Pharmacy", "Billing", "Reports",
                        "Doctors & Departments", "Users");
            case "receptionist":
                return Arrays.asList("Overview", "Patients", "Appointments", "Patient Queue");
            case "doctor":
                return Arrays.asList("Overview", "Patients", "Appointments",
                        "Patient Queue", "Consultations");
            case "pharmacist":
                return Arrays.asList("Overview", "Pharmacy");
            case "accountant":
                return Arrays.asList("Overview", "Billing", "Reports");
            default:
                return new ArrayList<>(Arrays.asList("Overview"));
        }
    }

    private static String escapeHtml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }
}
