package com.mycompany.hospitalsystem.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

import com.mycompany.hospitalsystem.backend.Accountant.Invoice;
import com.mycompany.hospitalsystem.backend.Accountant.Payment;
import com.mycompany.hospitalsystem.backend.appointment.Appointment;
import com.mycompany.hospitalsystem.backend.appointment.CancelledState;
import com.mycompany.hospitalsystem.backend.consultation.Consultation;
import com.mycompany.hospitalsystem.backend.doctor.Doctor;
import com.mycompany.hospitalsystem.backend.doctor.Schedule;
import com.mycompany.hospitalsystem.backend.hospitalFacade.HospitalFacade;
import com.mycompany.hospitalsystem.backend.pharmacy.Medication;
import com.mycompany.hospitalsystem.backend.pharmacy.Prescription;
import com.mycompany.hospitalsystem.backend.queue.QueueEntry;
import com.mycompany.hospitalsystem.backend.queue.QueueStatus;
import com.mycompany.hospitalsystem.backend.userManagement.User;

public final class DashboardPanel extends JPanel {

    private static final Color PAGE_BACKGROUND = new Color(244, 247, 250);
    private static final Color TEXT_COLOR = new Color(37, 59, 80);
    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm");

    private final HospitalFacade hospitalFacade;
    private final String role;
    private final JSpinner dateSelector = new JSpinner(new SpinnerDateModel());
    private final JTextField appointmentSearch = new JTextField(16);
    private final JComboBox<String> doctorFilter = new JComboBox<>();
    private final JPanel metricCards = new JPanel(new GridLayout(0, 4, 10, 10));
    private final Map<String, JLabel> metricValues = new LinkedHashMap<>();
    private final DefaultTableModel appointmentsModel = createModel(
            "Time", "Patient", "Doctor", "Status");
    private final DefaultTableModel waitingModel = createModel(
            "Token", "Patient", "Doctor", "Status");
    private final DefaultTableModel schedulesModel = createModel(
            "Doctor", "Department", "Hours", "Slot (min)", "Appointments");
    private final DefaultTableModel lowStockModel = createModel(
            "Medication", "Stock", "Reorder level");
    private final DefaultTableModel activityModel = createModel(
            "Date", "Activity");
    private final TableRowSorter<DefaultTableModel> appointmentSorter =
            new TableRowSorter<>(appointmentsModel);

    public DashboardPanel(HospitalFacade hospitalFacade, User user) {
        if (hospitalFacade == null || user == null) {
            throw new IllegalArgumentException("Hospital facade and user are required");
        }
        this.hospitalFacade = hospitalFacade;
        this.role = user.getRole() == null ? "" : user.getRole().toLowerCase(Locale.ROOT);

        setLayout(new BorderLayout(0, 12));
        setBackground(PAGE_BACKGROUND);
        add(createToolbar(user), BorderLayout.NORTH);
        add(createDashboardContent(), BorderLayout.CENTER);

        dateSelector.addChangeListener(event -> refreshDashboard());
        doctorFilter.addActionListener(event -> applyAppointmentFilters());
        appointmentSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                applyAppointmentFilters();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                applyAppointmentFilters();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                applyAppointmentFilters();
            }
        });
        refreshDashboard();
    }

    public void refreshDashboard() {
        LocalDate selectedDate = getSelectedDate();
        boolean admin = role.equals("admin");
        boolean receptionist = role.equals("receptionist");
        boolean accountant = role.equals("accountant");
        boolean pharmacist = role.equals("pharmacist");
        boolean operational = admin || receptionist || accountant;
        boolean financial = admin || accountant;

        List<Appointment> appointments = operational
                ? hospitalFacade.getAppointments() : List.of();
        List<Doctor> doctors = admin || receptionist
                ? hospitalFacade.getDoctors() : List.of();
        List<QueueEntry> queueEntries = admin || receptionist
                ? hospitalFacade.getQueueEntries() : List.of();
        List<Consultation> consultations = financial
                ? hospitalFacade.getConsultations() : List.of();
        List<Invoice> invoices = financial ? hospitalFacade.getInvoices() : List.of();
        List<Medication> medications = admin || pharmacist
                ? hospitalFacade.getPharmacyService().getMedications() : List.of();
        List<Prescription> pendingPrescriptions = pharmacist
                ? hospitalFacade.getPharmacyService().getPendingPrescriptions() : List.of();
        int patientCount = operational ? hospitalFacade.getPatients().size() : 0;

        long dateAppointments = appointments.stream()
                .filter(appointment -> appointment.getSlot().toLocalDate().equals(selectedDate))
                .count();
        long cancellations = appointments.stream()
                .filter(appointment -> appointment.getSlot().toLocalDate().equals(selectedDate))
                .filter(appointment -> appointment.getState() instanceof CancelledState)
                .count();
        long waitingCount = queueEntries.stream()
                .filter(entry -> entry.getStatus() == QueueStatus.WAITING)
                .count();
        long completedConsultations = consultations.stream()
                .filter(Consultation::isCompleted)
                .count();
        long scheduledDoctorCount = doctors.stream()
                .filter(Doctor::isActive)
                .filter(doctor -> doctor.getSchedules().stream()
                        .anyMatch(schedule -> schedule.getDay() == selectedDate.getDayOfWeek()))
                .count();
        long lowStockCount = medications.stream().filter(Medication::isLowStock).count();
        double paymentsForDate = invoices.stream()
                .flatMap(invoice -> invoice.getPayments().stream())
                .filter(payment -> payment.getDate().equals(selectedDate))
                .mapToDouble(Payment::getAmount)
                .sum();

        updateMetric("Registered patients", Integer.toString(patientCount));
        updateMetric("Appointments on date", Long.toString(dateAppointments));
        updateMetric("Waiting now", Long.toString(waitingCount));
        updateMetric("Completed consultations", Long.toString(completedConsultations));
        updateMetric("Cancelled appointments", Long.toString(cancellations));
        updateMetric("Payments received", formatAmount(paymentsForDate));
        updateMetric("Doctors scheduled", Long.toString(scheduledDoctorCount));
        updateMetric("Low-stock medication", Long.toString(lowStockCount));
        updateMetric("Pending prescriptions", Integer.toString(pendingPrescriptions.size()));

        populateAppointments(appointments, selectedDate);
        populateWaiting(queueEntries);
        populateSchedules(doctors, appointments, selectedDate);
        populateLowStock(medications);
        populateRecentActivity(appointments, invoices);
        applyAppointmentFilters();
    }

    private JPanel createToolbar(User user) {
        JPanel toolbar = new JPanel(new BorderLayout(12, 8));
        toolbar.setBackground(Color.WHITE);
        toolbar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 230, 237)),
                BorderFactory.createEmptyBorder(15, 18, 15, 18)));

        JPanel heading = new JPanel();
        heading.setBackground(Color.WHITE);
        heading.setLayout(new javax.swing.BoxLayout(heading, javax.swing.BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Hospital dashboard");
        title.setForeground(TEXT_COLOR);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        JLabel subtitle = new JLabel("Live operational data for " + user.getFullName());
        subtitle.setForeground(new Color(115, 134, 151));
        heading.add(title);
        heading.add(javax.swing.Box.createVerticalStrut(3));
        heading.add(subtitle);
        toolbar.add(heading, BorderLayout.WEST);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controls.setBackground(Color.WHITE);
        controls.add(new JLabel("Date"));
        dateSelector.setEditor(new JSpinner.DateEditor(dateSelector, "yyyy-MM-dd"));
        controls.add(dateSelector);
        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(event -> refreshDashboard());
        controls.add(refreshButton);
        toolbar.add(controls, BorderLayout.EAST);
        return toolbar;
    }

    private JScrollPane createDashboardContent() {
        JPanel content = new JPanel();
        content.setBackground(PAGE_BACKGROUND);
        content.setLayout(new javax.swing.BoxLayout(content, javax.swing.BoxLayout.Y_AXIS));

        metricCards.setOpaque(false);
        addMetric("Registered patients", "All registered patient records");
        addMetric("Appointments on date", "Appointments scheduled for selected date");
        addMetric("Waiting now", "Patients currently waiting in queue");
        addMetric("Completed consultations", "All-time completed consultations");
        addMetric("Cancelled appointments", "Cancellations scheduled for selected date");
        addMetric("Payments received", "Payments recorded on selected date");
        addMetric("Doctors scheduled", "Active doctors scheduled for selected date");
        addMetric("Low-stock medication", "Items at or below reorder level");
        addMetric("Pending prescriptions", "Prescriptions awaiting pharmacy action");
        metricCards.setLayout(new GridLayout(0, Math.max(1, Math.min(4, metricValues.size())),
                10, 10));
        content.add(metricCards);
        content.add(javax.swing.Box.createVerticalStrut(14));

        if (role.equals("admin") || role.equals("receptionist") || role.equals("accountant")) {
            JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
            filters.setBackground(Color.WHITE);
            filters.setBorder(BorderFactory.createLineBorder(new Color(222, 230, 237)));
            filters.add(new JLabel("Search appointments"));
            filters.add(appointmentSearch);
            filters.add(new JLabel("Doctor"));
            filters.add(doctorFilter);
            content.add(filters);
            content.add(javax.swing.Box.createVerticalStrut(12));
        }

        JPanel tables = new JPanel(new GridLayout(0, 2, 12, 12));
        tables.setOpaque(false);
        if (role.equals("admin") || role.equals("receptionist") || role.equals("accountant")) {
            tables.add(createSection("Appointments for selected date",
                    createTable(appointmentsModel, appointmentSorter)));
        }
        if (role.equals("admin") || role.equals("receptionist")) {
            tables.add(createSection("Waiting patients", createTable(waitingModel, null)));
            tables.add(createSection("Doctor schedules", createTable(schedulesModel, null)));
        }
        if (role.equals("admin") || role.equals("pharmacist")) {
            tables.add(createSection("Low-stock medication", createTable(lowStockModel, null)));
        }
        if (role.equals("admin") || role.equals("receptionist") || role.equals("accountant")) {
            JLabel activityNote = new JLabel("Appointment entries use their scheduled time; payments use recorded dates.");
            activityNote.setForeground(new Color(115, 134, 151));
            tables.add(createSection("Recent activity", createTable(activityModel, null), activityNote));
        }
        content.add(tables);
        content.setBorder(BorderFactory.createEmptyBorder(2, 2, 12, 2));

        JScrollPane scrollPane = new JScrollPane(content);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        return scrollPane;
    }

    private void addMetric(String title, String detail) {
        boolean visible = role.equals("admin")
                || (role.equals("receptionist") && !title.equals("Payments received")
                        && !title.equals("Low-stock medication")
                        && !title.equals("Pending prescriptions")
                        && !title.equals("Completed consultations"))
                || (role.equals("accountant") && !title.equals("Waiting now")
                        && !title.equals("Doctors scheduled")
                        && !title.equals("Low-stock medication")
                        && !title.equals("Pending prescriptions"))
                || (role.equals("pharmacist") && (title.equals("Low-stock medication")
                        || title.equals("Pending prescriptions")));
        if (!visible) {
            return;
        }

        JPanel card = new JPanel();
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 230, 237)),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        card.setLayout(new javax.swing.BoxLayout(card, javax.swing.BoxLayout.Y_AXIS));
        JLabel heading = new JLabel(title.toUpperCase(Locale.ROOT));
        heading.setForeground(new Color(110, 132, 150));
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 10f));
        JLabel value = new JLabel("-");
        value.setForeground(new Color(33, 75, 110));
        value.setFont(value.getFont().deriveFont(Font.BOLD, 20f));
        JLabel description = new JLabel(detail);
        description.setForeground(new Color(123, 142, 158));
        description.setFont(description.getFont().deriveFont(10f));
        card.add(heading);
        card.add(javax.swing.Box.createVerticalStrut(7));
        card.add(value);
        card.add(javax.swing.Box.createVerticalStrut(3));
        card.add(description);
        metricValues.put(title, value);
        metricCards.add(card);
    }

    private void updateMetric(String title, String value) {
        JLabel label = metricValues.get(title);
        if (label != null) {
            label.setText(value);
        }
    }

    private JPanel createSection(String title, JTable table) {
        return createSection(title, table, null);
    }

    private JPanel createSection(String title, JTable table, JLabel footer) {
        JPanel section = new JPanel(new BorderLayout(0, 6));
        section.setBackground(Color.WHITE);
        section.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 230, 237)),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        JLabel heading = new JLabel(title);
        heading.setForeground(TEXT_COLOR);
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 13f));
        section.add(heading, BorderLayout.NORTH);
        section.add(new JScrollPane(table), BorderLayout.CENTER);
        if (footer != null) {
            section.add(footer, BorderLayout.SOUTH);
        }
        section.setPreferredSize(new Dimension(420, 220));
        return section;
    }

    private JTable createTable(DefaultTableModel model, TableRowSorter<DefaultTableModel> sorter) {
        JTable table = new JTable(model);
        table.setFillsViewportHeight(true);
        table.setRowHeight(25);
        table.getTableHeader().setReorderingAllowed(false);
        if (sorter == null) {
            table.setAutoCreateRowSorter(true);
        } else {
            table.setRowSorter(sorter);
        }
        return table;
    }

    private void populateAppointments(List<Appointment> appointments, LocalDate selectedDate) {
        appointmentsModel.setRowCount(0);
        List<Appointment> selectedAppointments = new ArrayList<>();
        for (Appointment appointment : appointments) {
            if (appointment.getSlot().toLocalDate().equals(selectedDate)) {
                selectedAppointments.add(appointment);
            }
        }
        selectedAppointments.sort(Comparator.comparing(Appointment::getSlot));
        for (Appointment appointment : selectedAppointments) {
            appointmentsModel.addRow(new Object[]{
                appointment.getSlot().format(TIME_FORMAT),
                appointment.getPatient().getName(),
                appointment.getDoctor().getFullName(),
                appointmentStatus(appointment)
            });
        }
        updateDoctorFilter(selectedAppointments);
    }

    private void populateWaiting(List<QueueEntry> entries) {
        waitingModel.setRowCount(0);
        for (QueueEntry entry : entries) {
            if (entry.getStatus() == QueueStatus.WAITING) {
                waitingModel.addRow(new Object[]{
                    entry.getToken(),
                    entry.getAppointment().getPatient().getName(),
                    entry.getAppointment().getDoctor().getFullName(),
                    "Waiting"
                });
            }
        }
    }

    private void populateSchedules(List<Doctor> doctors, List<Appointment> appointments,
            LocalDate selectedDate) {
        schedulesModel.setRowCount(0);
        for (Doctor doctor : doctors) {
            if (!doctor.isActive()) {
                continue;
            }
            for (Schedule schedule : doctor.getSchedules()) {
                if (schedule.getDay() == selectedDate.getDayOfWeek()) {
                    long appointmentCount = appointments.stream()
                            .filter(appointment -> appointment.getDoctor().getId()
                                    .equals(doctor.getId()))
                            .filter(appointment -> appointment.getSlot().toLocalDate()
                                    .equals(selectedDate))
                            .count();
                    String department = doctor.getDepartment() == null
                            ? "" : doctor.getDepartment().getName();
                    schedulesModel.addRow(new Object[]{
                        doctor.getFullName(), department,
                        schedule.getStart().format(TIME_FORMAT) + " - "
                                + schedule.getEnd().format(TIME_FORMAT),
                        schedule.getSlotMinutes(), appointmentCount
                    });
                }
            }
        }
    }

    private void populateLowStock(List<Medication> medications) {
        lowStockModel.setRowCount(0);
        for (Medication medication : medications) {
            if (medication.isLowStock()) {
                lowStockModel.addRow(new Object[]{
                    medication.getName(), medication.getStock(), medication.getReorderLevel()
                });
            }
        }
    }

    private void populateRecentActivity(List<Appointment> appointments, List<Invoice> invoices) {
        activityModel.setRowCount(0);
        List<ActivityRecord> records = new ArrayList<>();
        for (Appointment appointment : appointments) {
            records.add(new ActivityRecord(appointment.getSlot(),
                    "Appointment status: " + appointmentStatus(appointment) + " - "
                            + appointment.getPatient().getName() + " with "
                            + appointment.getDoctor().getFullName()));
        }
        for (Invoice invoice : invoices) {
            for (Payment payment : invoice.getPayments()) {
                LocalDateTime timestamp = payment.getDate().atStartOfDay();
                records.add(new ActivityRecord(timestamp,
                        "Payment received: " + formatAmount(payment.getAmount())
                                + " for invoice " + invoice.getInvoiceNo()));
            }
        }
        records.sort(Comparator.comparing(ActivityRecord::timestamp).reversed());
        for (ActivityRecord record : records.stream().limit(10).toList()) {
            activityModel.addRow(new Object[]{
                record.timestamp().format(DATE_TIME_FORMAT), record.description()
            });
        }
    }

    private void updateDoctorFilter(List<Appointment> appointments) {
        String selectedDoctor = (String) doctorFilter.getSelectedItem();
        doctorFilter.removeAllItems();
        doctorFilter.addItem("All doctors");
        appointments.stream()
                .map(appointment -> appointment.getDoctor().getFullName())
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .forEach(doctorFilter::addItem);
        if (selectedDoctor != null) {
            boolean doctorStillAvailable = false;
            for (int index = 0; index < doctorFilter.getItemCount(); index++) {
                if (doctorFilter.getItemAt(index).equals(selectedDoctor)) {
                    doctorStillAvailable = true;
                    break;
                }
            }
            doctorFilter.setSelectedItem(doctorStillAvailable ? selectedDoctor : "All doctors");
        }
    }

    private void applyAppointmentFilters() {
        List<javax.swing.RowFilter<Object, Object>> filters = new ArrayList<>();
        String query = appointmentSearch.getText().trim();
        if (!query.isEmpty()) {
            filters.add(javax.swing.RowFilter.regexFilter(
                    "(?i)" + Pattern.quote(query)));
        }
        String selectedDoctor = (String) doctorFilter.getSelectedItem();
        if (selectedDoctor != null && !selectedDoctor.equals("All doctors")) {
            filters.add(javax.swing.RowFilter.regexFilter(
                    "(?i)^" + Pattern.quote(selectedDoctor) + "$", 2));
        }
        appointmentSorter.setRowFilter(filters.isEmpty()
                ? null : javax.swing.RowFilter.andFilter(filters));
    }

    private LocalDate getSelectedDate() {
        Date value = (Date) dateSelector.getValue();
        return value.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private static String appointmentStatus(Appointment appointment) {
        String state = appointment.getState().getClass().getSimpleName();
        if (state.endsWith("State")) {
            state = state.substring(0, state.length() - "State".length());
        }
        return state.replaceAll("([a-z])([A-Z])", "$1 $2");
    }

    private static String formatAmount(double amount) {
        return String.format(Locale.ROOT, "%.2f", amount);
    }

    private static DefaultTableModel createModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private static final class ActivityRecord {
        private final LocalDateTime timestamp;
        private final String description;

        private ActivityRecord(LocalDateTime timestamp, String description) {
            this.timestamp = timestamp;
            this.description = description;
        }

        private LocalDateTime timestamp() {
            return timestamp;
        }

        private String description() {
            return description;
        }
    }
}
