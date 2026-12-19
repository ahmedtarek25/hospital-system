package com.mycompany.hospitalsystem.gui;

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

import com.mycompany.hospitalsystem.backend.fileManagement.RepositoryException;
import com.mycompany.hospitalsystem.backend.hospitalFacade.HospitalFacade;
import com.mycompany.hospitalsystem.backend.userManagement.User;
import com.mycompany.hospitalsystem.backend.userManagement.UserFactory;

public final class UserManagementPanel extends JPanel {

    private final HospitalFacade hospitalFacade;
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Full name", "Username", "Role"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public UserManagementPanel(HospitalFacade hospitalFacade) {
        if (hospitalFacade == null) {
            throw new IllegalArgumentException("Hospital facade is required");
        }
        this.hospitalFacade = hospitalFacade;
        setLayout(new BorderLayout(12, 12));
        setBackground(new java.awt.Color(244, 247, 250));
        setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));

        JPanel heading = new JPanel(new BorderLayout(8, 8));
        heading.setBackground(java.awt.Color.WHITE);
        heading.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        JLabel title = new JLabel("System users");
        title.setFont(title.getFont().deriveFont(java.awt.Font.BOLD, 17f));
        heading.add(title, BorderLayout.WEST);
        JButton addUser = new JButton("Add user");
        addUser.addActionListener(event -> showAddUserDialog());
        heading.add(addUser, BorderLayout.EAST);
        add(heading, BorderLayout.NORTH);

        JTable usersTable = new JTable(tableModel);
        usersTable.setRowHeight(30);
        usersTable.setFillsViewportHeight(true);
        usersTable.getTableHeader().setReorderingAllowed(false);
        JScrollPane tableScroll = new JScrollPane(usersTable);
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        add(tableScroll, BorderLayout.CENTER);
        refreshUsers();
    }

    private void refreshUsers() {
        tableModel.setRowCount(0);
        List<User> users = hospitalFacade.getUsers();
        for (User user : users) {
            tableModel.addRow(new Object[]{user.getFullName(), user.getUsername(), user.getRole()});
        }
    }

    private void showAddUserDialog() {
        Frame owner = (Frame) javax.swing.SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Add hospital user", Dialog.ModalityType.APPLICATION_MODAL);
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 18, 12, 18));
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(5, 5, 5, 5);
        constraints.anchor = GridBagConstraints.LINE_START;
        constraints.fill = GridBagConstraints.HORIZONTAL;

        JComboBox<String> roleField = new JComboBox<>(
                new String[]{"Admin", "Receptionist", "Pharmacist", "Accountant"});
        JTextField fullNameField = new JTextField(22);
        JTextField usernameField = new JTextField(22);
        JPasswordField passwordField = new JPasswordField(22);

        int row = 0;
        addFormRow(form, constraints, row++, "Role", roleField);
        addFormRow(form, constraints, row++, "Full name", fullNameField);
        addFormRow(form, constraints, row++, "Username", usernameField);
        addFormRow(form, constraints, row++, "Password", passwordField);

        JButton cancel = new JButton("Cancel");
        cancel.addActionListener(event -> dialog.dispose());
        JButton save = new JButton("Create user");
        save.addActionListener(event -> {
            char[] password = passwordField.getPassword();
            try {
                User user = createUser(roleField.getSelectedItem().toString(),
                        fullNameField.getText().trim(), usernameField.getText().trim(),
                        new String(password));
                hospitalFacade.registerUser(user);
                refreshUsers();
                dialog.dispose();
                JOptionPane.showMessageDialog(this, "User account created.",
                        "User management", JOptionPane.INFORMATION_MESSAGE);
            } catch (IllegalArgumentException | IllegalStateException | RepositoryException e) {
                JOptionPane.showMessageDialog(dialog, e.getMessage(),
                        "Could not create user", JOptionPane.ERROR_MESSAGE);
            } finally {
                java.util.Arrays.fill(password, '\0');
                passwordField.setText("");
            }
        });
        JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT));
        actions.add(cancel);
        actions.add(save);

        dialog.setLayout(new BorderLayout());
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(actions, BorderLayout.SOUTH);
        dialog.getRootPane().setDefaultButton(save);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private User createUser(String role, String fullName, String username, String password) {
        if (fullName.isBlank() || username.isBlank() || password.isBlank()) {
            throw new IllegalArgumentException(
                    "Full name, username and password are required");
        }
        for (User existing : hospitalFacade.getUsers()) {
            if (existing.getUsername().equalsIgnoreCase(username)) {
                throw new IllegalArgumentException("Username already exists");
            }
        }

        return UserFactory.createUser(role, username, password, fullName);
    }

    private static void addFormRow(JPanel panel, GridBagConstraints constraints, int row,
            String label, java.awt.Component field) {
        constraints.gridy = row;
        constraints.gridx = 0;
        constraints.gridwidth = 1;
        constraints.weightx = 0;
        panel.add(new JLabel(label, SwingConstants.LEADING), constraints);
        constraints.gridx = 1;
        constraints.weightx = 1;
        panel.add(field, constraints);
    }
}
