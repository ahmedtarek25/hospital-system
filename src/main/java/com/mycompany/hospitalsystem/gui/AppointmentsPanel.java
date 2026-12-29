package com.mycompany.hospitalsystem.gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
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
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

import com.mycompany.hospitalsystem.backend.appointment.Appointment;
import com.mycompany.hospitalsystem.backend.appointment.BookedState;
import com.mycompany.hospitalsystem.backend.appointment.CancelledState;
import com.mycompany.hospitalsystem.backend.appointment.CheckedInState;
import com.mycompany.hospitalsystem.backend.appointment.CompletedState;
import com.mycompany.hospitalsystem.backend.appointment.InProgressState;
import com.mycompany.hospitalsystem.backend.appointment.NoShowState;
import com.mycompany.hospitalsystem.backend.doctor.Department;
import com.mycompany.hospitalsystem.backend.doctor.Doctor;
import com.mycompany.hospitalsystem.backend.fileManagement.RepositoryException;
import com.mycompany.hospitalsystem.backend.hospitalFacade.HospitalFacade;
import com.mycompany.hospitalsystem.backend.patient.Patient;
import com.mycompany.hospitalsystem.backend.queue.Priority;
import com.mycompany.hospitalsystem.backend.queue.QueueEntry;
import com.mycompany.hospitalsystem.backend.queue.QueueStatus;
import com.mycompany.hospitalsystem.backend.userManagement.User;

public final class AppointmentsPanel extends JPanel {

    private static final DateTimeFormatter SLOT_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final HospitalFacade hospitalFacade;
    private final Doctor scopedDoctor;
    private final DefaultTableModel appointmentsModel = createTableModel(
            "Appointment ID", "Date and time", "Patient", "Doctor", "Department", "Status");
    private final JTable appointmentsTable = new JTable(appointmentsModel);

    private final JComboBox<String> rangeField = new JComboBox<>(
            new String[]{"Day", "Week", "All"});
    private final JTextField scheduleDateField =
            new JTextField(LocalDate.now().toString(), 10);
    private final JComboBox<Doctor> scheduleDoctorField = new JComboBox<>();

    private final JComboBox<Department> departmentField = new JComboBox<>();
    private final JComboBox<Doctor> doctorField = new JComboBox<>();
    private final JComboBox<Patient> patientField = new JComboBox<>();
    private final JTextField bookingDateField =
            new JTextField(LocalDate.now().plusDays(1).toString(), 10);
    private final JComboBox<LocalDateTime> slotField = new JComboBox<>();
    private final JLabel availableSlotsLabel = new JLabel("Find available times for the selected doctor.");

    private final JButton rescheduleButton = new JButton("Reschedule");
    private final JButton cancelButton = new JButton("Cancel appointment");
    private final JButton checkInButton = new JButton("Check in");
    private final JButton startButton = new JButton("Start consultation");
    private final JButton callNextButton = new JButton("Call next patient");
    private final JButton completeButton = new JButton("Complete");
    private final JButton noShowButton = new JButton("Mark no-show");
    private final JComboBox<Priority> checkInPriorityField =
            new JComboBox<>(Priority.values());

    public AppointmentsPanel(HospitalFacade hospitalFacade) {
        this(hospitalFacade, null);
    }

    public AppointmentsPanel(HospitalFacade hospitalFacade, User user) {
        if (hospitalFacade == null) {
            throw new IllegalArgumentException("Hospital facade is required");
        }
        this.hospitalFacade = hospitalFacade;
        scopedDoctor = user instanceof Doctor ? (Doctor) user : null;
        setLayout(new BorderLayout());
        setBackground(new java.awt.Color(244, 247, 250));

        configureRenderers();
        populateDepartments();
        populatePatients();
        populateScheduleDoctors();
        if (scopedDoctor != null) {
            scheduleDoctorField.setSelectedItem(scopedDoctor);
            scheduleDoctorField.setEnabled(false);
        }

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Daily / weekly schedule", createScheduleTab());
        if (scopedDoctor == null) {
            tabs.addTab("Book appointment", createBookingTab());
        }
        add(tabs, BorderLayout.CENTER);

        hospitalFacade.addQueueObserver(this::refreshAppointments);
        refreshAppointments();
    }

    private JPanel createScheduleTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(java.awt.Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filters.setBackground(java.awt.Color.WHITE);
        filters.add(new JLabel("View"));
        filters.add(rangeField);
        filters.add(new JLabel("Date (yyyy-MM-dd)"));
        filters.add(scheduleDateField);
        if (scopedDoctor == null) {
            filters.add(new JLabel("Doctor"));
            filters.add(scheduleDoctorField);
        }
        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(event -> refreshAppointments());
        filters.add(refreshButton);
        rangeField.addActionListener(event -> refreshAppointments());
        scheduleDateField.addActionListener(event -> refreshAppointments());
        scheduleDoctorField.addActionListener(event -> refreshAppointments());
        panel.add(filters, BorderLayout.NORTH);

        configureTable(appointmentsTable);
        appointmentsTable.getSelectionModel().addListSelectionListener(
                event -> updateAppointmentActions());
        panel.add(new JScrollPane(appointmentsTable), BorderLayout.CENTER);

        JPanel actions = new JPanel(new java.awt.GridLayout(scopedDoctor == null ? 2 : 1,
                1, 0, 4));
        actions.setBackground(java.awt.Color.WHITE);
        JPanel appointmentActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        appointmentActions.setBackground(java.awt.Color.WHITE);
        JPanel statusActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        statusActions.setBackground(java.awt.Color.WHITE);
        rescheduleButton.addActionListener(event -> {
            Appointment appointment = getSelectedAppointment();
            if (appointment != null) {
                showRescheduleDialog(appointment);
            }
        });
        callNextButton.addActionListener(event -> callNextPatient());
        cancelButton.addActionListener(event -> changeAppointmentState("cancel"));
        checkInButton.addActionListener(event -> changeAppointmentState("check-in"));
        startButton.addActionListener(event -> changeAppointmentState("start"));
        completeButton.addActionListener(event -> changeAppointmentState("complete"));
        noShowButton.addActionListener(event -> changeAppointmentState("no-show"));
        if (scopedDoctor == null) {
            appointmentActions.add(rescheduleButton);
            appointmentActions.add(cancelButton);
            appointmentActions.add(checkInButton);
            actions.add(appointmentActions);
        }
        statusActions.add(startButton);
        if (scopedDoctor == null) {
            statusActions.add(completeButton);
            statusActions.add(noShowButton);
            statusActions.add(new JLabel("Check-in priority"));
            statusActions.add(checkInPriorityField);
        } else {
            statusActions.add(callNextButton);
        }
        actions.add(statusActions);
        panel.add(actions, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createBookingTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(java.awt.Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(java.awt.Color.WHITE);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(6, 6, 6, 6);
        constraints.anchor = GridBagConstraints.LINE_START;
        constraints.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;
        addFormRow(form, constraints, row++, "Department (optional)", departmentField);
        addFormRow(form, constraints, row++, "Doctor", doctorField);
        addFormRow(form, constraints, row++, "Patient", patientField);
        addFormRow(form, constraints, row++, "Date (yyyy-MM-dd)", bookingDateField);
        addFormRow(form, constraints, row, "Available time", slotField);

        JLabel note = new JLabel(
                "<html>Selecting a department filters the doctor list. "
                + "Every appointment is assigned to a specific doctor.</html>");
        note.setForeground(new java.awt.Color(105, 124, 142));
        note.setBorder(BorderFactory.createEmptyBorder(0, 6, 8, 6));

        JButton findSlotsButton = new JButton("Find available times");
        findSlotsButton.addActionListener(event -> findAvailableSlots());
        JButton bookButton = new JButton("Book appointment");
        bookButton.addActionListener(event -> bookAppointment());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        actions.setBackground(java.awt.Color.WHITE);
        actions.add(findSlotsButton);
        actions.add(bookButton);

        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.setBackground(java.awt.Color.WHITE);
        content.add(form, BorderLayout.NORTH);
        JPanel footer = new JPanel(new BorderLayout(6, 6));
        footer.setBackground(java.awt.Color.WHITE);
        footer.add(note, BorderLayout.NORTH);
        footer.add(availableSlotsLabel, BorderLayout.CENTER);
        footer.add(actions, BorderLayout.SOUTH);
        content.add(footer, BorderLayout.CENTER);
        panel.add(content, BorderLayout.CENTER);

        departmentField.addActionListener(event -> populateBookingDoctors());
        doctorField.addActionListener(event -> clearAvailableSlots());
        return panel;
    }

    private void configureRenderers() {
        departmentField.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(javax.swing.JList<?> list,
                    Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setText(value == null ? "Any department" : ((Department) value).getName());
                return this;
            }
        });
        doctorField.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(javax.swing.JList<?> list,
                    Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Doctor) {
                    Doctor doctor = (Doctor) value;
                    setText(doctor.getFullName() + " - " + doctor.getSpecialty());
                } else {
                    setText(departmentField.getSelectedItem() == null
                            ? "Select a doctor" : "Any available doctor in department");
                }
                return this;
            }
        });
        patientField.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(javax.swing.JList<?> list,
                    Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Patient) {
                    Patient patient = (Patient) value;
                    setText(patient.getName() + " (" + patient.getPatientId() + ")");
                } else {
                    setText("Select a patient");
                }
                return this;
            }
        });
        scheduleDoctorField.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(javax.swing.JList<?> list,
                    Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setText(value == null ? "All doctors" : ((Doctor) value).getFullName());
                return this;
            }
        });
        slotField.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(javax.swing.JList<?> list,
                    Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setText(value == null ? "Find times first"
                        : SLOT_FORMAT.format((LocalDateTime) value));
                return this;
            }
        });
    }

    private void populateDepartments() {
        departmentField.removeAllItems();
        departmentField.addItem(null);
        for (Department department : hospitalFacade.getDepartments()) {
            departmentField.addItem(department);
        }
        populateBookingDoctors();
    }

    private void populateBookingDoctors() {
        Doctor selected = (Doctor) doctorField.getSelectedItem();
        Department selectedDepartment = (Department) departmentField.getSelectedItem();
        doctorField.removeAllItems();
        doctorField.addItem(null);
        for (Doctor doctor : hospitalFacade.getDoctors()) {
            if (doctor.isActive() && (selectedDepartment == null
                    || doctor.getDepartment().getName().equalsIgnoreCase(
                            selectedDepartment.getName()))) {
                doctorField.addItem(doctor);
            }
        }
        if (selected != null) {
            for (int i = 1; i < doctorField.getItemCount(); i++) {
                if (doctorField.getItemAt(i).getId().equals(selected.getId())) {
                    doctorField.setSelectedIndex(i);
                    break;
                }
            }
        }
        clearAvailableSlots();
    }

    private void populatePatients() {
        patientField.removeAllItems();
        patientField.addItem(null);
        for (Patient patient : hospitalFacade.getPatients()) {
            if (patient.isActive()) {
                patientField.addItem(patient);
            }
        }
    }

    private void populateScheduleDoctors() {
        scheduleDoctorField.removeAllItems();
        scheduleDoctorField.addItem(null);
        for (Doctor doctor : hospitalFacade.getDoctors()) {
            scheduleDoctorField.addItem(doctor);
        }
    }

    private void findAvailableSlots() {
        List<Doctor> doctors = getBookableDoctors();
        if (doctors.isEmpty()) {
            showError(this, "Select a doctor or a department with active doctors.");
            return;
        }
        try {
            LocalDate date = parseDate(bookingDateField);
            slotField.removeAllItems();
            TreeSet<LocalDateTime> availableSlots = new TreeSet<>();
            for (Doctor doctor : doctors) {
                availableSlots.addAll(hospitalFacade.availableSlots(doctor, date));
            }
            for (LocalDateTime slot : availableSlots) {
                slotField.addItem(slot);
            }
            availableSlotsLabel.setText(slotField.getItemCount()
                    + " available time(s) on " + date + ".");
        } catch (DateTimeParseException e) {
            showError(this, "Enter the date in yyyy-MM-dd format.");
        } catch (IllegalArgumentException | IllegalStateException | RepositoryException e) {
            showError(this, e.getMessage());
        }
    }

    private void bookAppointment() {
        Patient patient = (Patient) patientField.getSelectedItem();
        LocalDateTime slot = (LocalDateTime) slotField.getSelectedItem();
        if (patient == null || slot == null) {
            showError(this, "Select a patient and available time.");
            return;
        }
        try {
            Doctor doctor = null;
            for (Doctor candidate : getBookableDoctors()) {
                if (hospitalFacade.availableSlots(candidate, slot.toLocalDate()).contains(slot)) {
                    doctor = candidate;
                    break;
                }
            }
            if (doctor == null) {
                showError(this, "That time is no longer available for the selected doctor or department.");
                return;
            }
            Appointment appointment = hospitalFacade.bookAppointment(patient, doctor, slot);
            rangeField.setSelectedItem("Day");
            scheduleDateField.setText(appointment.getSlot().toLocalDate().toString());
            scheduleDoctorField.setSelectedItem(null);
            refreshAppointments();
            findAvailableSlots();
            JOptionPane.showMessageDialog(this, "Appointment booked.",
                    "Appointments", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException | IllegalStateException | RepositoryException e) {
            showError(this, e.getMessage());
        }
    }

    private List<Doctor> getBookableDoctors() {
        Doctor selectedDoctor = (Doctor) doctorField.getSelectedItem();
        Department selectedDepartment = (Department) departmentField.getSelectedItem();
        if (selectedDoctor != null) {
            if (selectedDoctor.isActive() && (selectedDepartment == null
                    || selectedDoctor.getDepartment().getName().equalsIgnoreCase(
                            selectedDepartment.getName()))) {
                return List.of(selectedDoctor);
            }
            return List.of();
        }
        if (selectedDepartment == null) {
            return List.of();
        }
        List<Doctor> doctors = new ArrayList<>();
        for (Doctor doctor : hospitalFacade.getDoctors()) {
            if (doctor.isActive() && doctor.getDepartment().getName().equalsIgnoreCase(
                    selectedDepartment.getName())) {
                doctors.add(doctor);
            }
        }
        return doctors;
    }

    private void refreshAppointments() {
        LocalDate selectedDate;
        try {
            selectedDate = parseDate(scheduleDateField);
        } catch (DateTimeParseException e) {
            if (!"All".equals(rangeField.getSelectedItem())) {
                showError(this, "Enter the schedule date in yyyy-MM-dd format.");
                return;
            }
            selectedDate = null;
        }

        LocalDate weekStart = selectedDate == null ? null
                : selectedDate.minusDays(selectedDate.getDayOfWeek().getValue() - 1);
        LocalDate weekEnd = weekStart == null ? null : weekStart.plusDays(7);
        String range = (String) rangeField.getSelectedItem();
        Doctor filterDoctor = scopedDoctor == null
                ? (Doctor) scheduleDoctorField.getSelectedItem() : scopedDoctor;

        List<Appointment> appointments = new ArrayList<>(hospitalFacade.getAppointments());
        appointments.sort(Comparator.comparing(Appointment::getSlot));
        appointmentsModel.setRowCount(0);
        for (Appointment appointment : appointments) {
            LocalDate appointmentDate = appointment.getSlot().toLocalDate();
            if ("Day".equals(range) && !appointmentDate.equals(selectedDate)) {
                continue;
            }
            if ("Week".equals(range)
                    && (appointmentDate.isBefore(weekStart) || !appointmentDate.isBefore(weekEnd))) {
                continue;
            }
            if (filterDoctor != null
                    && !appointment.getDoctor().getId().equals(filterDoctor.getId())) {
                continue;
            }
            appointmentsModel.addRow(new Object[]{appointment.getAppointmentId(),
                    SLOT_FORMAT.format(appointment.getSlot()), appointment.getPatient().getName(),
                    appointment.getDoctor().getFullName(),
                    appointment.getDoctor().getDepartment().getName(),
                    getStatus(appointment)});
        }
        updateAppointmentActions();
    }

    private Appointment getSelectedAppointment() {
        int row = appointmentsTable.getSelectedRow();
        if (row < 0) {
            return null;
        }
        String appointmentId = appointmentsModel.getValueAt(row, 0).toString();
        for (Appointment appointment : hospitalFacade.getAppointments()) {
            if (appointment.getAppointmentId().equals(appointmentId)) {
                return appointment;
            }
        }
        return null;
    }

    private void updateAppointmentActions() {
        Appointment appointment = getSelectedAppointment();
        boolean booked = appointment != null && appointment.getState() instanceof BookedState;
        boolean checkedIn = appointment != null
                && appointment.getState() instanceof CheckedInState;
        QueueEntry queueEntry = appointment == null ? null
                : hospitalFacade.getQueueEntryForAppointment(appointment.getAppointmentId());
        boolean called = queueEntry != null && queueEntry.getStatus() == QueueStatus.CALLED;
        boolean inProgress = appointment != null
                && appointment.getState() instanceof InProgressState;
        rescheduleButton.setEnabled(booked);
        cancelButton.setEnabled(booked);
        checkInButton.setEnabled(booked);
        noShowButton.setEnabled(booked);
        startButton.setEnabled(checkedIn && called);
        callNextButton.setEnabled(scopedDoctor != null && scopedDoctor.isActive());
        completeButton.setEnabled(inProgress);
        checkInPriorityField.setEnabled(booked);
    }

    private void callNextPatient() {
        if (scopedDoctor == null) {
            return;
        }
        try {
            QueueEntry entry = hospitalFacade.callNextPatient(scopedDoctor);
            if (entry == null) {
                JOptionPane.showMessageDialog(this,
                        "There are no waiting patients for your appointments.",
                        "Appointments", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            scheduleDateField.setText(entry.getAppointment().getSlot().toLocalDate().toString());
            rangeField.setSelectedItem("Day");
            refreshAppointments();
            for (int row = 0; row < appointmentsModel.getRowCount(); row++) {
                if (appointmentsModel.getValueAt(row, 0).equals(
                        entry.getAppointment().getAppointmentId())) {
                    appointmentsTable.setRowSelectionInterval(row, row);
                    break;
                }
            }
            JOptionPane.showMessageDialog(this, "Please call token " + entry.getToken()
                    + " for " + entry.getAppointment().getPatient().getName() + ".",
                    "Appointments", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException | IllegalStateException | RepositoryException e) {
            showError(this, e.getMessage());
        }
    }

    private void changeAppointmentState(String operation) {
        Appointment appointment = getSelectedAppointment();
        if (appointment == null) {
            return;
        }
        if ("cancel".equals(operation)
                && JOptionPane.showConfirmDialog(this, "Cancel this appointment?",
                        "Confirm cancellation", JOptionPane.YES_NO_OPTION)
                        != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            switch (operation) {
                case "cancel":
                    hospitalFacade.cancelAppointment(appointment);
                    break;
                case "check-in":
                    hospitalFacade.checkInAppointment(appointment,
                            (Priority) checkInPriorityField.getSelectedItem());
                    break;
                case "start":
                    hospitalFacade.startAppointment(appointment);
                    break;
                case "complete":
                    hospitalFacade.completeAppointment(appointment);
                    break;
                case "no-show":
                    hospitalFacade.markAppointmentNoShow(appointment);
                    break;
                default:
                    throw new IllegalArgumentException("Unsupported appointment action");
            }
            refreshAppointments();
        } catch (IllegalArgumentException | IllegalStateException | RepositoryException e) {
            showError(this, e.getMessage());
        }
    }

    private void showRescheduleDialog(Appointment appointment) {
        Window owner = javax.swing.SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Reschedule appointment",
                Dialog.ModalityType.APPLICATION_MODAL);
        JTextField dateField = new JTextField(appointment.getSlot().toLocalDate().toString(), 10);
        JComboBox<LocalDateTime> slots = new JComboBox<>();
        slots.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(javax.swing.JList<?> list,
                    Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setText(value == null ? "Find times first"
                        : SLOT_FORMAT.format((LocalDateTime) value));
                return this;
            }
        });

        JButton findButton = new JButton("Find available times");
        findButton.addActionListener(event -> {
            try {
                slots.removeAllItems();
                for (LocalDateTime slot : hospitalFacade.availableSlots(
                        appointment.getDoctor(), parseDate(dateField))) {
                    slots.addItem(slot);
                }
            } catch (DateTimeParseException e) {
                showError(dialog, "Enter the date in yyyy-MM-dd format.");
            } catch (IllegalArgumentException | IllegalStateException | RepositoryException e) {
                showError(dialog, e.getMessage());
            }
        });

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        form.add(new JLabel("New date (yyyy-MM-dd)"));
        form.add(dateField);
        form.add(findButton);
        form.add(slots);

        JButton close = new JButton("Close");
        close.addActionListener(event -> dialog.dispose());
        JButton save = new JButton("Save new time");
        save.addActionListener(event -> {
            LocalDateTime newSlot = (LocalDateTime) slots.getSelectedItem();
            if (newSlot == null) {
                showError(dialog, "Find and select an available time.");
                return;
            }
            try {
                hospitalFacade.rescheduleAppointment(appointment, newSlot);
                dialog.dispose();
                refreshAppointments();
            } catch (IllegalArgumentException | IllegalStateException | RepositoryException e) {
                showError(dialog, e.getMessage());
            }
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(close);
        actions.add(save);

        dialog.setLayout(new BorderLayout());
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(actions, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void clearAvailableSlots() {
        slotField.removeAllItems();
        availableSlotsLabel.setText("Find available times for the selected doctor.");
    }

    private static LocalDate parseDate(JTextField field) {
        return parseDate(field.getText());
    }

    private static LocalDate parseDate(String value) {
        return LocalDate.parse(value.trim());
    }

    private static String getStatus(Appointment appointment) {
        if (appointment.getState() instanceof BookedState) {
            return "BOOKED";
        }
        if (appointment.getState() instanceof CheckedInState) {
            return "CHECKED_IN";
        }
        if (appointment.getState() instanceof InProgressState) {
            return "IN_PROGRESS";
        }
        if (appointment.getState() instanceof CompletedState) {
            return "COMPLETED";
        }
        if (appointment.getState() instanceof CancelledState) {
            return "CANCELLED";
        }
        if (appointment.getState() instanceof NoShowState) {
            return "NO_SHOW";
        }
        return appointment.getState().getClass().getSimpleName().toUpperCase(Locale.ROOT);
    }

    private static DefaultTableModel createTableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private static void configureTable(JTable table) {
        table.setRowHeight(29);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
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

    private static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Appointments",
                JOptionPane.ERROR_MESSAGE);
    }
}
