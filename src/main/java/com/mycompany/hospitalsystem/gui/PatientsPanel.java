package com.mycompany.hospitalsystem.gui;

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

import com.mycompany.hospitalsystem.backend.Accountant.Invoice;
import com.mycompany.hospitalsystem.backend.appointment.Appointment;
import com.mycompany.hospitalsystem.backend.consultation.Consultation;
import com.mycompany.hospitalsystem.backend.doctor.Doctor;
import com.mycompany.hospitalsystem.backend.fileManagement.RepositoryException;
import com.mycompany.hospitalsystem.backend.hospitalFacade.HospitalFacade;
import com.mycompany.hospitalsystem.backend.patient.Patient;
import com.mycompany.hospitalsystem.backend.patient.PatientSearchField;

public final class PatientsPanel extends JPanel {

    private final HospitalFacade hospitalFacade;
    private final boolean canManagePatients;
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Patient ID", "Name", "Phone", "Date of birth", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable patientsTable = new JTable(tableModel);
    private final JTextField searchQuery = new JTextField(22);
    private final JComboBox<PatientSearchField> searchField =
            new JComboBox<>(PatientSearchField.values());
    private final JButton viewButton = new JButton("View record");
    private final JButton editButton = new JButton("Edit patient");
    private final JLabel resultCount = new JLabel();

    public PatientsPanel(HospitalFacade hospitalFacade) {
        this(hospitalFacade, true);
    }

    public PatientsPanel(HospitalFacade hospitalFacade, boolean canManagePatients) {
        if (hospitalFacade == null) {
            throw new IllegalArgumentException("Hospital facade is required");
        }
        this.hospitalFacade = hospitalFacade;
        this.canManagePatients = canManagePatients;
        setLayout(new BorderLayout(12, 12));
        setBackground(new java.awt.Color(244, 247, 250));
        setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        add(createToolbar(), BorderLayout.NORTH);
        add(createPatientTable(), BorderLayout.CENTER);
        add(createActions(), BorderLayout.SOUTH);
        refreshPatients();
    }

    private JPanel createToolbar() {
        JPanel toolbar = new JPanel(new BorderLayout(8, 12));
        toolbar.setBackground(java.awt.Color.WHITE);
        toolbar.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JPanel heading = new JPanel(new BorderLayout());
        heading.setBackground(java.awt.Color.WHITE);
        JLabel title = new JLabel("Patient directory");
        title.setFont(title.getFont().deriveFont(java.awt.Font.BOLD, 17f));
        heading.add(title, BorderLayout.WEST);
        if (canManagePatients) {
            JButton registerButton = new JButton("Register patient");
            registerButton.addActionListener(event -> showPatientForm(null));
            heading.add(registerButton, BorderLayout.EAST);
        }
        toolbar.add(heading, BorderLayout.NORTH);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filters.setBackground(java.awt.Color.WHITE);
        filters.add(new JLabel("Search"));
        filters.add(searchQuery);
        filters.add(searchField);
        JButton clearButton = new JButton("Clear");
        clearButton.addActionListener(event -> searchQuery.setText(""));
        filters.add(clearButton);
        filters.add(resultCount);
        toolbar.add(filters, BorderLayout.CENTER);

        searchQuery.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                refreshPatients();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                refreshPatients();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                refreshPatients();
            }
        });
        searchField.addActionListener(event -> refreshPatients());
        return toolbar;
    }

    private JScrollPane createPatientTable() {
        patientsTable.setRowHeight(30);
        patientsTable.setFillsViewportHeight(true);
        patientsTable.setAutoCreateRowSorter(true);
        patientsTable.getTableHeader().setReorderingAllowed(false);
        patientsTable.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        patientsTable.getSelectionModel().addListSelectionListener(event -> updateActionState());
        patientsTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2 && patientsTable.getSelectedRow() >= 0) {
                    showPatientDetails(getSelectedPatient());
                }
            }
        });
        JScrollPane scrollPane = new JScrollPane(patientsTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(new java.awt.Color(222, 230, 237)));
        return scrollPane;
    }

    private JPanel createActions() {
        JPanel actions = new JPanel(new BorderLayout());
        actions.setBackground(java.awt.Color.WHITE);
        actions.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JLabel hint = new JLabel(canManagePatients
                ? "Select a patient to view their record or update details."
                : "Select a patient to view their medical history.");
        hint.setForeground(new java.awt.Color(115, 134, 151));
        actions.add(hint, BorderLayout.WEST);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setBackground(java.awt.Color.WHITE);
        viewButton.setEnabled(false);
        editButton.setEnabled(false);
        viewButton.addActionListener(event -> showPatientDetails(getSelectedPatient()));
        editButton.addActionListener(event -> showPatientForm(getSelectedPatient()));
        buttons.add(viewButton);
        if (canManagePatients) {
            buttons.add(editButton);
        }
        actions.add(buttons, BorderLayout.EAST);
        return actions;
    }

    private void updateActionState() {
        boolean selected = patientsTable.getSelectedRow() >= 0;
        viewButton.setEnabled(selected);
        editButton.setEnabled(canManagePatients && selected);
    }

    private Patient getSelectedPatient() {
        int selectedRow = patientsTable.getSelectedRow();
        if (selectedRow < 0) {
            return null;
        }
        int modelRow = patientsTable.convertRowIndexToModel(selectedRow);
        String patientId = tableModel.getValueAt(modelRow, 0).toString();
        return hospitalFacade.findPatientById(patientId);
    }

    private void refreshPatients() {
        tableModel.setRowCount(0);
        String query = searchQuery.getText().trim();
        List<Patient> patients = query.isEmpty()
                ? hospitalFacade.getPatients()
                : hospitalFacade.searchPatients(query,
                        (PatientSearchField) searchField.getSelectedItem());
        for (Patient patient : patients) {
            tableModel.addRow(new Object[]{patient.getPatientId(), patient.getName(),
                    patient.getPhone(), patient.getDateOfBirth(),
                    patient.isActive() ? "Active" : "Inactive"});
        }
        resultCount.setText(patients.size() + " patient(s)");
        updateActionState();
    }

    private void showPatientForm(Patient patient) {
        Frame owner = (Frame) javax.swing.SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner,
                patient == null ? "Register patient" : "Edit patient",
                Dialog.ModalityType.APPLICATION_MODAL);
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 18, 12, 18));
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(6, 6, 6, 6);
        constraints.anchor = GridBagConstraints.LINE_START;
        constraints.fill = GridBagConstraints.HORIZONTAL;

        JTextField nameField = new JTextField(patient == null ? "" : patient.getName(), 24);
        JTextField phoneField = new JTextField(patient == null ? "" : patient.getPhone(), 24);
        JTextField addressField = new JTextField(patient == null ? "" : patient.getAddress(), 24);
        JTextField dateOfBirthField = new JTextField(
                patient == null ? "" : patient.getDateOfBirth().toString(), 24);
        JTextField emergencyContactField = new JTextField(
                patient == null ? "" : patient.getEmergencyContact(), 24);
        dateOfBirthField.setToolTipText("Use YYYY-MM-DD");

        int row = 0;
        if (patient != null) {
            addFormRow(form, constraints, row++, "Patient ID",
                    new JLabel(patient.getPatientId()));
        }
        addFormRow(form, constraints, row++, "Full name", nameField);
        addFormRow(form, constraints, row++, "Phone", phoneField);
        addFormRow(form, constraints, row++, "Address", addressField);
        addFormRow(form, constraints, row++, "Date of birth (YYYY-MM-DD)", dateOfBirthField);
        addFormRow(form, constraints, row, "Emergency contact", emergencyContactField);

        JButton cancel = new JButton("Cancel");
        cancel.addActionListener(event -> dialog.dispose());
        JButton save = new JButton(patient == null ? "Register" : "Save changes");
        save.addActionListener(event -> {
            try {
                LocalDate dateOfBirth = LocalDate.parse(dateOfBirthField.getText().trim());
                if (patient == null) {
                    Patient created = hospitalFacade.registerPatient(nameField.getText(),
                            phoneField.getText(), addressField.getText(), dateOfBirth,
                            emergencyContactField.getText());
                    searchQuery.setText(created.getPatientId());
                    searchField.setSelectedItem(PatientSearchField.PATIENT_ID);
                } else {
                    hospitalFacade.updatePatient(patient.getPatientId(), nameField.getText(),
                            phoneField.getText(), addressField.getText(), dateOfBirth,
                            emergencyContactField.getText());
                }
                refreshPatients();
                dialog.dispose();
            } catch (DateTimeParseException | IllegalArgumentException
                    | RepositoryException e) {
                JOptionPane.showMessageDialog(dialog, e.getMessage(),
                        "Could not save patient", JOptionPane.ERROR_MESSAGE);
            }
        });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancel);
        buttons.add(save);

        dialog.setLayout(new BorderLayout());
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(buttons, BorderLayout.SOUTH);
        dialog.getRootPane().setDefaultButton(save);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void showPatientDetails(Patient patient) {
        if (patient == null) {
            return;
        }
        Frame owner = (Frame) javax.swing.SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Patient record - " + patient.getName(),
                Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout(10, 10));

        JPanel summary = new JPanel(new GridBagLayout());
        summary.setBorder(BorderFactory.createEmptyBorder(12, 16, 4, 16));
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(3, 5, 3, 16);
        constraints.anchor = GridBagConstraints.LINE_START;
        addSummaryRow(summary, constraints, 0, "Patient ID", patient.getPatientId());
        addSummaryRow(summary, constraints, 1, "Name", patient.getName());
        addSummaryRow(summary, constraints, 2, "Phone", patient.getPhone());
        addSummaryRow(summary, constraints, 3, "Address", patient.getAddress());
        addSummaryRow(summary, constraints, 4, "Date of birth",
                patient.getDateOfBirth().toString());
        addSummaryRow(summary, constraints, 5, "Emergency contact",
                patient.getEmergencyContact());
        dialog.add(summary, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Medical history", createMedicalHistoryTable(patient));
        tabs.addTab("Appointments", createAppointmentsTable(patient));
        tabs.addTab("Invoices", createInvoicesTable(patient));
        dialog.add(tabs, BorderLayout.CENTER);

        JButton close = new JButton("Close");
        close.addActionListener(event -> dialog.dispose());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.add(close);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.setSize(900, 560);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private JScrollPane createMedicalHistoryTable(Patient patient) {
        List<Object[]> rows = new ArrayList<>();
        for (Consultation consultation
                : hospitalFacade.getPatientConsultations(patient.getPatientId())) {
            Doctor doctor = consultation.getDoctor();
            rows.add(new Object[]{consultation.getConsultationId(),
                    doctor == null ? "" : doctor.getFullName(), consultation.getSymptoms(),
                    consultation.getDiagnosis(),
                    consultation.isCompleted() ? "Completed" : "In progress"});
        }
        return createDataTable(new Object[]{"Consultation ID", "Doctor", "Symptoms",
            "Diagnosis", "Status"}, rows, "No consultations recorded.");
    }

    private JScrollPane createAppointmentsTable(Patient patient) {
        List<Object[]> rows = new ArrayList<>();
        for (Appointment appointment
                : hospitalFacade.getPatientAppointments(patient.getPatientId())) {
            Doctor doctor = appointment.getDoctor();
            String state = appointment.getState().getClass().getSimpleName()
                    .replace("State", "");
            rows.add(new Object[]{appointment.getSlot(),
                    doctor == null ? "" : doctor.getFullName(), state});
        }
        return createDataTable(new Object[]{"Date and time", "Doctor", "Status"}, rows,
                "No appointments found.");
    }

    private JScrollPane createInvoicesTable(Patient patient) {
        List<Object[]> rows = new ArrayList<>();
        for (Invoice invoice : hospitalFacade.getPatientInvoices(patient.getPatientId())) {
            rows.add(new Object[]{invoice.getInvoiceNo(), invoice.getStatus(),
                    formatAmount(invoice.subtotal()), formatAmount(invoice.total()),
                    formatAmount(invoice.getPaidAmount()), formatAmount(invoice.remaining())});
        }
        return createDataTable(new Object[]{"Invoice", "Status", "Subtotal", "Total",
            "Paid", "Remaining"}, rows, "No invoices found.");
    }

    private JScrollPane createDataTable(Object[] columns, List<Object[]> rows, String emptyText) {
        if (rows.isEmpty()) {
            JPanel empty = new JPanel(new BorderLayout());
            empty.add(new JLabel(emptyText, SwingConstants.CENTER), BorderLayout.CENTER);
            return new JScrollPane(empty);
        }
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (Object[] row : rows) {
            model.addRow(row);
        }
        JTable table = new JTable(model);
        table.setRowHeight(26);
        table.getTableHeader().setReorderingAllowed(false);
        return new JScrollPane(table);
    }

    private static void addFormRow(JPanel panel, GridBagConstraints constraints, int row,
            String label, java.awt.Component field) {
        constraints.gridy = row;
        constraints.gridx = 0;
        constraints.weightx = 0;
        panel.add(new JLabel(label), constraints);
        constraints.gridx = 1;
        constraints.weightx = 1;
        panel.add(field, constraints);
    }

    private static void addSummaryRow(JPanel panel, GridBagConstraints constraints, int row,
            String label, String value) {
        constraints.gridy = row;
        constraints.gridx = 0;
        JLabel name = new JLabel(label + ":");
        name.setFont(name.getFont().deriveFont(java.awt.Font.BOLD));
        panel.add(name, constraints);
        constraints.gridx = 1;
        panel.add(new JLabel(value), constraints);
    }

    private static String formatAmount(double amount) {
        return String.format(Locale.ROOT, "%.2f", amount);
    }
}
