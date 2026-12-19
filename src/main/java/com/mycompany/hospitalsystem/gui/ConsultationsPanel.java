package com.mycompany.hospitalsystem.gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

import com.mycompany.hospitalsystem.backend.appointment.Appointment;
import com.mycompany.hospitalsystem.backend.appointment.InProgressState;
import com.mycompany.hospitalsystem.backend.consultation.Consultation;
import com.mycompany.hospitalsystem.backend.consultation.VitalSigns;
import com.mycompany.hospitalsystem.backend.doctor.Doctor;
import com.mycompany.hospitalsystem.backend.fileManagement.RepositoryException;
import com.mycompany.hospitalsystem.backend.hospitalFacade.HospitalFacade;
import com.mycompany.hospitalsystem.backend.patient.Patient;
import com.mycompany.hospitalsystem.backend.pharmacy.Medication;
import com.mycompany.hospitalsystem.backend.pharmacy.PharmacyService;
import com.mycompany.hospitalsystem.backend.pharmacy.Prescription;
import com.mycompany.hospitalsystem.backend.pharmacy.PrescriptionItem;
import com.mycompany.hospitalsystem.backend.userManagement.User;

public final class ConsultationsPanel extends JPanel {

    private static final DateTimeFormatter APPOINTMENT_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final HospitalFacade hospitalFacade;
    private final Doctor scopedDoctor;
    private final JComboBox<Doctor> doctorField = new JComboBox<>();
    private final JComboBox<Appointment> appointmentField = new JComboBox<>();
    private final JLabel patientLabel = new JLabel("Select an in-progress appointment.");
    private final DefaultTableModel historyModel = new DefaultTableModel(
            new Object[]{"Consultation", "Doctor", "Diagnosis", "Status", "Prescription"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable historyTable = new JTable(historyModel);
    private final JTextArea historyDetails = new JTextArea();

    private final JTextArea symptomsField = new JTextArea(3, 24);
    private final JTextField temperatureField = new JTextField(8);
    private final JTextField heartRateField = new JTextField(8);
    private final JTextField bloodPressureField = new JTextField(8);
    private final JTextField oxygenLevelField = new JTextField(8);
    private final JTextField weightField = new JTextField(8);
    private final JTextArea diagnosisField = new JTextArea(3, 24);
    private final JTextArea notesField = new JTextArea(4, 24);
    private final JLabel testSupportNotice = new JLabel(
            "Medical test requests are not supported by the current system.");
    private final JButton startButton = new JButton("Start consultation");
    private final JButton saveButton = new JButton("Save progress");
    private final JButton prescriptionButton = new JButton("Create prescription");
    private final JButton completeButton = new JButton("Complete consultation");

    private final List<Consultation> history = new ArrayList<>();
    private Appointment currentAppointment;
    private Patient currentPatient;
    private Consultation currentConsultation;

    public ConsultationsPanel(HospitalFacade hospitalFacade, User user) {
        if (hospitalFacade == null || user == null) {
            throw new IllegalArgumentException("Hospital facade and user are required");
        }
        this.hospitalFacade = hospitalFacade;
        scopedDoctor = user instanceof Doctor ? (Doctor) user : null;

        setLayout(new BorderLayout(10, 10));
        setBackground(new java.awt.Color(244, 247, 250));
        setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        configureSelectors();
        buildDoctorChoices();
        add(createAppointmentToolbar(), BorderLayout.NORTH);
        add(createWorkspace(), BorderLayout.CENTER);
        add(createActions(), BorderLayout.SOUTH);

        doctorField.addActionListener(event -> refreshAppointments());
        appointmentField.addActionListener(event -> loadSelectedAppointment());
        historyTable.getSelectionModel().addListSelectionListener(event -> showSelectedHistory());
        startButton.addActionListener(event -> startConsultation());
        saveButton.addActionListener(event -> saveConsultation());
        prescriptionButton.addActionListener(event -> showPrescriptionDialog());
        completeButton.addActionListener(event -> completeConsultation());

        refreshAppointments();
    }

    private JPanel createAppointmentToolbar() {
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 8));
        toolbar.setBackground(java.awt.Color.WHITE);
        toolbar.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
        if (scopedDoctor == null) {
            toolbar.add(new JLabel("Doctor"));
            toolbar.add(doctorField);
        } else {
            toolbar.add(new JLabel("Doctor: " + scopedDoctor.getFullName()));
        }
        toolbar.add(new JLabel("In-progress appointment"));
        toolbar.add(appointmentField);
        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(event -> refreshAppointments());
        toolbar.add(refreshButton);
        return toolbar;
    }

    private JSplitPane createWorkspace() {
        JPanel historyPanel = new JPanel(new BorderLayout(6, 6));
        historyPanel.setBackground(java.awt.Color.WHITE);
        historyPanel.setBorder(BorderFactory.createTitledBorder("Patient medical file"));
        historyTable.setRowHeight(26);
        historyTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        historyTable.getTableHeader().setReorderingAllowed(false);
        historyPanel.add(new JScrollPane(historyTable), BorderLayout.CENTER);
        historyDetails.setEditable(false);
        historyDetails.setLineWrap(true);
        historyDetails.setWrapStyleWord(true);
        historyDetails.setBorder(BorderFactory.createTitledBorder("Visit details"));
        historyPanel.add(new JScrollPane(historyDetails), BorderLayout.SOUTH);

        JPanel editor = new JPanel(new BorderLayout(6, 6));
        editor.setBackground(java.awt.Color.WHITE);
        editor.setBorder(BorderFactory.createTitledBorder("Current consultation"));
        patientLabel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        editor.add(patientLabel, BorderLayout.NORTH);
        editor.add(new JScrollPane(createConsultationForm()), BorderLayout.CENTER);
        testSupportNotice.setForeground(new java.awt.Color(105, 124, 142));
        testSupportNotice.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        editor.add(testSupportNotice, BorderLayout.SOUTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                historyPanel, editor);
        splitPane.setResizeWeight(0.48);
        splitPane.setBorder(BorderFactory.createEmptyBorder());
        return splitPane;
    }

    private JPanel createConsultationForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(java.awt.Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(4, 4, 4, 4);
        constraints.anchor = GridBagConstraints.FIRST_LINE_START;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weightx = 1;

        int row = 0;
        addFormRow(form, constraints, row++, "Symptoms", new JScrollPane(symptomsField));

        JPanel vitals = new JPanel(new GridBagLayout());
        vitals.setBackground(java.awt.Color.WHITE);
        GridBagConstraints vitalConstraints = new GridBagConstraints();
        vitalConstraints.insets = new Insets(2, 3, 2, 3);
        vitalConstraints.anchor = GridBagConstraints.LINE_START;
        vitalConstraints.fill = GridBagConstraints.HORIZONTAL;
        addVitalField(vitals, vitalConstraints, 0, 0, "Temperature (C)", temperatureField);
        addVitalField(vitals, vitalConstraints, 0, 2, "Heart rate", heartRateField);
        addVitalField(vitals, vitalConstraints, 1, 0, "Blood pressure", bloodPressureField);
        addVitalField(vitals, vitalConstraints, 1, 2, "Oxygen (%)", oxygenLevelField);
        addVitalField(vitals, vitalConstraints, 2, 0, "Weight (kg)", weightField);
        addFormRow(form, constraints, row++, "Vital signs", vitals);
        addFormRow(form, constraints, row++, "Diagnosis", new JScrollPane(diagnosisField));
        addFormRow(form, constraints, row, "Notes", new JScrollPane(notesField));
        return form;
    }

    private JPanel createActions() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 7));
        actions.setBackground(java.awt.Color.WHITE);
        actions.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
        actions.add(startButton);
        actions.add(saveButton);
        actions.add(prescriptionButton);
        actions.add(completeButton);
        return actions;
    }

    private void configureSelectors() {
        doctorField.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(javax.swing.JList<?> list,
                    Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setText(value instanceof Doctor ? ((Doctor) value).getFullName()
                        : "Select a doctor");
                return this;
            }
        });
        appointmentField.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(javax.swing.JList<?> list,
                    Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Appointment) {
                    Appointment appointment = (Appointment) value;
                    setText(APPOINTMENT_FORMAT.format(appointment.getSlot()) + " - "
                            + appointment.getPatient().getName() + " ("
                            + appointment.getPatient().getPatientId() + ")");
                } else {
                    setText("Select an appointment");
                }
                return this;
            }
        });
    }

    private void buildDoctorChoices() {
        if (scopedDoctor != null) {
            doctorField.addItem(scopedDoctor);
            doctorField.setSelectedItem(scopedDoctor);
            doctorField.setEnabled(false);
            return;
        }
        for (Doctor doctor : hospitalFacade.getDoctors()) {
            doctorField.addItem(doctor);
        }
        if (doctorField.getItemCount() > 0) {
            doctorField.setSelectedIndex(0);
        }
    }

    private void refreshAppointments() {
        Doctor doctor = getSelectedDoctor();
        Appointment previousSelection = (Appointment) appointmentField.getSelectedItem();
        appointmentField.removeAllItems();
        appointmentField.addItem(null);
        if (doctor != null) {
            for (Appointment appointment : hospitalFacade.getDoctorAppointments(doctor.getId())) {
                if (appointment.getState() instanceof InProgressState) {
                    appointmentField.addItem(appointment);
                }
            }
        }

        if (previousSelection != null) {
            for (int i = 1; i < appointmentField.getItemCount(); i++) {
                if (appointmentField.getItemAt(i).getAppointmentId()
                        .equals(previousSelection.getAppointmentId())) {
                    appointmentField.setSelectedIndex(i);
                    break;
                }
            }
        }
        if (appointmentField.getSelectedItem() == null && appointmentField.getItemCount() > 1) {
            appointmentField.setSelectedIndex(1);
        }
        if (appointmentField.getSelectedItem() == null) {
            loadSelectedAppointment();
        }
    }

    private void loadSelectedAppointment() {
        currentAppointment = (Appointment) appointmentField.getSelectedItem();
        currentPatient = currentAppointment == null ? null : currentAppointment.getPatient();
        currentConsultation = null;
        if (currentPatient == null) {
            patientLabel.setText("Select an in-progress appointment.");
            history.clear();
            historyModel.setRowCount(0);
            historyDetails.setText("");
            clearConsultationForm();
            updateControls();
            return;
        }

        patientLabel.setText("Patient: " + currentPatient.getName() + " ("
                + currentPatient.getPatientId() + ")");
        loadPatientHistory();
        currentConsultation = findOpenConsultation(getSelectedDoctor().getId());
        if (currentConsultation == null) {
            clearConsultationForm();
        } else {
            loadConsultationForm(currentConsultation);
        }
        updateControls();
    }

    private void loadPatientHistory() {
        history.clear();
        history.addAll(hospitalFacade.getPatientConsultations(currentPatient.getPatientId()));
        historyModel.setRowCount(0);
        for (Consultation consultation : history) {
            Prescription prescription = consultation.getPrescription();
            historyModel.addRow(new Object[]{consultation.getConsultationId(),
                    consultation.getDoctor().getFullName(), consultation.getDiagnosis(),
                    consultation.isCompleted() ? "COMPLETED" : "IN_PROGRESS",
                    prescriptionSummary(prescription)});
        }
        if (history.isEmpty()) {
            historyDetails.setText("No previous consultations recorded.");
        } else {
            historyTable.setRowSelectionInterval(history.size() - 1, history.size() - 1);
        }
    }

    private Consultation findOpenConsultation(String doctorId) {
        for (int i = history.size() - 1; i >= 0; i--) {
            Consultation consultation = history.get(i);
            if (!consultation.isCompleted()
                    && consultation.getDoctor().getId().equals(doctorId)) {
                return consultation;
            }
        }
        return null;
    }

    private void showSelectedHistory() {
        int row = historyTable.getSelectedRow();
        if (row < 0 || row >= history.size()) {
            return;
        }
        Consultation consultation = history.get(row);
        StringBuilder details = new StringBuilder();
        details.append("Symptoms: ").append(consultation.getSymptoms()).append('\n');
        details.append("Vital signs: ").append(formatVitals(consultation.getVitalSigns()))
                .append('\n');
        details.append("Diagnosis: ").append(consultation.getDiagnosis()).append('\n');
        details.append("Notes: ").append(consultation.getNotes()).append('\n');
        details.append("Doctor: ").append(consultation.getDoctor().getFullName()).append('\n');
        appendPrescriptionDetails(details, consultation.getPrescription());
        historyDetails.setText(details.toString());
        historyDetails.setCaretPosition(0);
    }

    private void startConsultation() {
        if (currentAppointment == null || currentPatient == null) {
            showError(this, "Select an in-progress appointment first.");
            return;
        }
        if (currentConsultation != null && !currentConsultation.isCompleted()) {
            showError(this, "This appointment already has an open consultation.");
            return;
        }
        try {
            VitalSigns vitalSigns = new VitalSigns(
                    Double.parseDouble(temperatureField.getText().trim()),
                    Integer.parseInt(heartRateField.getText().trim()),
                    bloodPressureField.getText().trim(),
                    Double.parseDouble(oxygenLevelField.getText().trim()),
                    Double.parseDouble(weightField.getText().trim()));
            currentConsultation = hospitalFacade.startConsultationForAppointment(
                    currentAppointment.getAppointmentId(), symptomsField.getText(), vitalSigns);
            loadConsultationForm(currentConsultation);
            loadPatientHistory();
            updateControls();
        } catch (NumberFormatException e) {
            showError(this, "Enter valid numeric values for temperature, heart rate, oxygen and weight.");
        } catch (IllegalArgumentException | IllegalStateException | RepositoryException e) {
            showError(this, e.getMessage());
        }
    }

    private void saveConsultation() {
        if (!hasOpenConsultation()) {
            return;
        }
        try {
            updateConsultationFromForm();
            hospitalFacade.saveConsultation(currentConsultation);
            loadPatientHistory();
            showMessage("Consultation progress saved.");
        } catch (IllegalArgumentException | IllegalStateException | RepositoryException e) {
            showError(this, e.getMessage());
        }
    }

    private void completeConsultation() {
        if (!hasOpenConsultation()) {
            return;
        }
        try {
            updateConsultationFromForm();
            if (diagnosisField.getText().isBlank()) {
                showError(this, "Enter a diagnosis before completing the consultation.");
                return;
            }
            hospitalFacade.completeConsultation(currentConsultation);
            hospitalFacade.completeAppointment(currentAppointment);
            showMessage("Consultation completed.");
            refreshAppointments();
        } catch (IllegalArgumentException | IllegalStateException | RepositoryException e) {
            showError(this, e.getMessage());
            updateControls();
        }
    }

    private void updateConsultationFromForm() {
        String diagnosis = diagnosisField.getText().trim();
        if (!diagnosis.isEmpty()) {
            currentConsultation.setDiagnosis(diagnosis);
        }
        currentConsultation.setNotes(notesField.getText());
    }

    private void showPrescriptionDialog() {
        if (!hasOpenConsultation()) {
            return;
        }
        if (currentConsultation.getPrescription() != null) {
            showError(this, "A prescription is already attached to this consultation.");
            return;
        }

        PharmacyService service;
        List<Medication> medications;
        try {
            service = getPharmacyService();
            medications = service.getMedications();
        } catch (IllegalArgumentException | IllegalStateException | RepositoryException e) {
            showError(this, e.getMessage());
            return;
        }
        if (medications.isEmpty()) {
            showError(this, "No medications are available in pharmacy inventory.");
            return;
        }

        Window owner = javax.swing.SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Create prescription",
                Dialog.ModalityType.APPLICATION_MODAL);
        JComboBox<Medication> medicationField = new JComboBox<>();
        for (Medication medication : medications) {
            medicationField.addItem(medication);
        }
        JTextField dosageField = new JTextField(12);
        JTextField frequencyField = new JTextField(12);
        JTextField durationField = new JTextField(6);
        JTextField quantityField = new JTextField(6);
        JTextField instructionsField = new JTextField(20);
        DefaultTableModel itemsModel = new DefaultTableModel(
                new Object[]{"Medication", "Dosage", "Frequency", "Days", "Quantity",
                    "Instructions"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable itemsTable = new JTable(itemsModel);
        List<PrescriptionItem> items = new ArrayList<>();

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(4, 4, 4, 4);
        constraints.anchor = GridBagConstraints.LINE_START;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        int row = 0;
        addFormRow(form, constraints, row++, "Medication", medicationField);
        addFormRow(form, constraints, row++, "Dosage", dosageField);
        addFormRow(form, constraints, row++, "Frequency", frequencyField);
        addFormRow(form, constraints, row++, "Duration (days)", durationField);
        addFormRow(form, constraints, row++, "Quantity", quantityField);
        addFormRow(form, constraints, row, "Instructions", instructionsField);

        JButton addItemButton = new JButton("Add medication");
        addItemButton.addActionListener(event -> {
            try {
                Medication medication = (Medication) medicationField.getSelectedItem();
                int days = Integer.parseInt(durationField.getText().trim());
                int quantity = Integer.parseInt(quantityField.getText().trim());
                PrescriptionItem item = new PrescriptionItem(medication,
                        dosageField.getText(), frequencyField.getText(), days,
                        instructionsField.getText(), quantity);
                items.add(item);
                itemsModel.addRow(new Object[]{medication.getName(), item.getDosage(),
                        item.getFrequency(), item.getDurationDays(), item.getQuantity(),
                        item.getInstructions()});
            } catch (NumberFormatException e) {
                showError(dialog, "Duration and quantity must be whole numbers.");
            } catch (IllegalArgumentException e) {
                showError(dialog, e.getMessage());
            }
        });
        JButton removeItemButton = new JButton("Remove selected");
        removeItemButton.addActionListener(event -> {
            int selected = itemsTable.getSelectedRow();
            if (selected >= 0 && selected < items.size()) {
                items.remove(selected);
                itemsModel.removeRow(selected);
            }
        });
        JPanel itemActions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        itemActions.add(addItemButton);
        itemActions.add(removeItemButton);

        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.add(form, BorderLayout.NORTH);
        JPanel itemList = new JPanel(new BorderLayout(4, 4));
        itemList.add(itemActions, BorderLayout.NORTH);
        itemList.add(new JScrollPane(itemsTable), BorderLayout.CENTER);
        content.add(itemList, BorderLayout.CENTER);

        JButton close = new JButton("Cancel");
        close.addActionListener(event -> dialog.dispose());
        JButton save = new JButton("Save prescription");
        save.addActionListener(event -> savePrescription(dialog, service, items));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(close);
        actions.add(save);
        dialog.setLayout(new BorderLayout());
        dialog.add(content, BorderLayout.CENTER);
        dialog.add(actions, BorderLayout.SOUTH);
        dialog.setSize(760, 560);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void savePrescription(JDialog dialog, PharmacyService service,
            List<PrescriptionItem> items) {
        if (items.isEmpty()) {
            showError(dialog, "Add at least one medication.");
            return;
        }
        Prescription prescription = new Prescription("RX-" + UUID.randomUUID(),
                currentPatient.getPatientId(), currentConsultation.getDoctor().getId());
        for (PrescriptionItem item : items) {
            prescription.addItem(item);
        }

        Prescription previous = currentConsultation.getPrescription();
        try {
            service.addPrescription(prescription);
            currentConsultation.setPrescription(prescription);
            try {
                hospitalFacade.saveConsultation(currentConsultation);
            } catch (RuntimeException e) {
                currentConsultation.setPrescription(previous);
                try {
                    service.removePrescription(prescription.getId());
                } catch (RuntimeException rollbackException) {
                    e.addSuppressed(rollbackException);
                }
                throw e;
            }
            dialog.dispose();
            loadPatientHistory();
            showMessage("Prescription saved to the patient's consultation and pharmacy.");
        } catch (IllegalArgumentException | IllegalStateException | RepositoryException e) {
            showError(dialog, e.getMessage());
        }
    }

    private PharmacyService getPharmacyService() {
        return hospitalFacade.getPharmacyService();
    }

    private boolean hasOpenConsultation() {
        if (currentConsultation == null || currentConsultation.isCompleted()) {
            showError(this, "Start or resume an open consultation first.");
            return false;
        }
        return true;
    }

    private void loadConsultationForm(Consultation consultation) {
        symptomsField.setText(consultation.getSymptoms());
        VitalSigns vitals = consultation.getVitalSigns();
        temperatureField.setText(String.format(Locale.ROOT, "%.1f", vitals.getTemperature()));
        heartRateField.setText(Integer.toString(vitals.getHeartRate()));
        bloodPressureField.setText(vitals.getBloodPressure());
        oxygenLevelField.setText(String.format(Locale.ROOT, "%.1f", vitals.getOxygenLevel()));
        weightField.setText(String.format(Locale.ROOT, "%.1f", vitals.getWeight()));
        diagnosisField.setText(consultation.getDiagnosis());
        notesField.setText(consultation.getNotes());
    }

    private void clearConsultationForm() {
        symptomsField.setText("");
        temperatureField.setText("");
        heartRateField.setText("");
        bloodPressureField.setText("");
        oxygenLevelField.setText("");
        weightField.setText("");
        diagnosisField.setText("");
        notesField.setText("");
    }

    private void updateControls() {
        boolean appointmentActive = currentAppointment != null
                && currentAppointment.getState() instanceof InProgressState;
        boolean consultationOpen = currentConsultation != null
                && !currentConsultation.isCompleted();
        boolean canStart = appointmentActive && !consultationOpen;
        startButton.setEnabled(canStart);
        symptomsField.setEditable(canStart);
        temperatureField.setEditable(canStart);
        heartRateField.setEditable(canStart);
        bloodPressureField.setEditable(canStart);
        oxygenLevelField.setEditable(canStart);
        weightField.setEditable(canStart);
        diagnosisField.setEditable(consultationOpen);
        notesField.setEditable(consultationOpen);
        saveButton.setEnabled(consultationOpen);
        prescriptionButton.setEnabled(consultationOpen
                && currentConsultation.getPrescription() == null);
        completeButton.setEnabled(consultationOpen);
    }

    private Doctor getSelectedDoctor() {
        return scopedDoctor == null ? (Doctor) doctorField.getSelectedItem() : scopedDoctor;
    }

    private static String formatVitals(VitalSigns vitals) {
        return String.format(Locale.ROOT,
                "%.1f C, HR %d bpm, BP %s, SpO2 %.1f%%, %.1f kg",
                vitals.getTemperature(), vitals.getHeartRate(), vitals.getBloodPressure(),
                vitals.getOxygenLevel(), vitals.getWeight());
    }

    private static void appendPrescriptionDetails(StringBuilder details,
            Prescription prescription) {
        details.append("Prescription: ");
        if (prescription == null) {
            details.append("None\n");
            return;
        }
        details.append(prescription.getId()).append(" (")
                .append(prescription.getStatus()).append(")\n");
        for (PrescriptionItem item : prescription.getItems()) {
            details.append("  ").append(item.getMedication().getName()).append(" - ")
                    .append(item.getDosage()).append(", ").append(item.getFrequency())
                    .append(", ").append(item.getDurationDays()).append(" day(s), quantity ")
                    .append(item.getQuantity());
            if (!item.getInstructions().isBlank()) {
                details.append(" (").append(item.getInstructions()).append(")");
            }
            details.append('\n');
        }
    }

    private static String prescriptionSummary(Prescription prescription) {
        if (prescription == null) {
            return "None";
        }
        StringBuilder summary = new StringBuilder();
        for (PrescriptionItem item : prescription.getItems()) {
            if (summary.length() > 0) {
                summary.append(", ");
            }
            summary.append(item.getMedication().getName());
        }
        return summary.length() == 0 ? "No items" : summary.toString();
    }

    private static DefaultTableModel createTableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private static void addFormRow(JPanel panel, GridBagConstraints constraints, int row,
            String label, Component field) {
        constraints.gridy = row;
        constraints.gridx = 0;
        constraints.weightx = 0;
        panel.add(new JLabel(label, SwingConstants.LEADING), constraints);
        constraints.gridx = 1;
        constraints.weightx = 1;
        panel.add(field, constraints);
    }

    private static void addVitalField(JPanel panel, GridBagConstraints constraints,
            int row, int column, String label, Component field) {
        constraints.gridy = row;
        constraints.gridx = column;
        constraints.weightx = 0;
        panel.add(new JLabel(label), constraints);
        constraints.gridx = column + 1;
        constraints.weightx = 1;
        panel.add(field, constraints);
    }

    private void showMessage(String message) {
        JOptionPane.showMessageDialog(this, message, "Consultations",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Consultations",
                JOptionPane.ERROR_MESSAGE);
    }
}
