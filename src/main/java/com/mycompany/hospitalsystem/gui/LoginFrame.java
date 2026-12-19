package com.mycompany.hospitalsystem.gui;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import com.mycompany.hospitalsystem.backend.hospitalFacade.HospitalFacade;
import com.mycompany.hospitalsystem.backend.userManagement.User;

public final class LoginFrame extends JFrame {

    private final HospitalFacade hospitalFacade;
    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JLabel errorLabel = new JLabel(" ");
    private final JButton loginButton = new JButton("Sign in");

    public LoginFrame(HospitalFacade hospitalFacade) {
        if (hospitalFacade == null) {
            throw new IllegalArgumentException("Hospital facade is required");
        }

        this.hospitalFacade = hospitalFacade;
        loginButton.addActionListener(event -> signIn());
        setTitle("Hospital System - Sign In");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setContentPane(createContent());
        getRootPane().setDefaultButton(loginButton);
        pack();
        setLocationRelativeTo(null);
    }

    private JPanel createContent() {
        JPanel content = new JPanel(new BorderLayout(12, 12));
        content.setBorder(BorderFactory.createEmptyBorder(28, 32, 24, 32));

        JLabel title = new JLabel("Hospital System", SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(24f));
        content.add(title, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(8, 4, 8, 4);
        constraints.anchor = GridBagConstraints.LINE_START;

        constraints.gridx = 0;
        constraints.gridy = 0;
        form.add(new JLabel("Username"), constraints);
        constraints.gridx = 1;
        form.add(usernameField, constraints);

        constraints.gridx = 0;
        constraints.gridy = 1;
        form.add(new JLabel("Password"), constraints);
        constraints.gridx = 1;
        form.add(passwordField, constraints);

        constraints.gridx = 0;
        constraints.gridy = 2;
        constraints.gridwidth = 2;
        errorLabel.setForeground(new java.awt.Color(180, 35, 35));
        form.add(errorLabel, constraints);

        constraints.gridy = 3;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        form.add(loginButton, constraints);

        content.add(form, BorderLayout.CENTER);
        return content;
    }

    private void signIn() {
        char[] password = passwordField.getPassword();
        try {
            User user = hospitalFacade.login(usernameField.getText().trim(),
                    new String(password));
            new HomeFrame(hospitalFacade, user).setVisible(true);
            dispose();
        } catch (IllegalArgumentException e) {
            errorLabel.setText("Invalid username or password.");
            passwordField.setText("");
        } finally {
            Arrays.fill(password, '\0');
        }
    }
}
