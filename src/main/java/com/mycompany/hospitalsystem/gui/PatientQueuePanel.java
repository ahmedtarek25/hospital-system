package com.mycompany.hospitalsystem.gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import com.mycompany.hospitalsystem.backend.appointment.Appointment;
import com.mycompany.hospitalsystem.backend.doctor.Doctor;
import com.mycompany.hospitalsystem.backend.fileManagement.RepositoryException;
import com.mycompany.hospitalsystem.backend.hospitalFacade.HospitalFacade;
import com.mycompany.hospitalsystem.backend.queue.FifoPolicy;
import com.mycompany.hospitalsystem.backend.queue.PriorityPolicy;
import com.mycompany.hospitalsystem.backend.queue.QueueEntry;
import com.mycompany.hospitalsystem.backend.queue.QueueStatus;
import com.mycompany.hospitalsystem.backend.userManagement.User;

public final class PatientQueuePanel extends JPanel {

    private static final DateTimeFormatter SLOT_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final HospitalFacade hospitalFacade;
    private final User user;
    private final Doctor signedInDoctor;
    private final JComboBox<Doctor> doctorField = new JComboBox<>();
    private final JComboBox<String> statusField = new JComboBox<>(
            new String[]{"All", "WAITING", "CALLED", "SERVED", "NO_RESPONSE"});
    private final JComboBox<String> queuePolicyField =
            new JComboBox<>(new String[]{"FIFO", "Priority"});
    private final JLabel policyDescription = new JLabel();
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Token", "Patient", "Patient ID", "Doctor", "Department",
                "Priority", "Queue status", "Appointment status", "Appointment time"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable queueTable = new JTable(tableModel);
    private final JButton callNextButton = new JButton("Call next patient");
    private final JButton noResponseButton = new JButton("Mark no response");

    public PatientQueuePanel(HospitalFacade hospitalFacade, User user) {
        if (hospitalFacade == null || user == null) {
            throw new IllegalArgumentException("Hospital facade and user are required");
        }
        this.hospitalFacade = hospitalFacade;
        this.user = user;
        signedInDoctor = user instanceof Doctor ? (Doctor) user : null;

        setLayout(new BorderLayout(10, 10));
        setBackground(new java.awt.Color(244, 247, 250));
        setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        buildDoctorFilter();
        if (user.getRole().equalsIgnoreCase("Admin")) {
            queuePolicyField.setSelectedItem(currentPolicyName());
            queuePolicyField.addActionListener(event -> changeQueuePolicy());
        }

        JPanel header = new JPanel(new BorderLayout(8, 8));
        header.setBackground(java.awt.Color.WHITE);
        header.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JLabel title = new JLabel("Patient queue");
        title.setFont(title.getFont().deriveFont(java.awt.Font.BOLD, 17f));
        header.add(title, BorderLayout.WEST);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filters.setBackground(java.awt.Color.WHITE);
        if (signedInDoctor == null) {
            filters.add(new JLabel("Doctor"));
            filters.add(doctorField);
        }
        filters.add(new JLabel("Status"));
        filters.add(statusField);
        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(event -> refreshQueue());
        filters.add(refreshButton);
        header.add(filters, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        queueTable.setRowHeight(29);
        queueTable.setFillsViewportHeight(true);
        queueTable.getTableHeader().setReorderingAllowed(false);
        queueTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        queueTable.getSelectionModel().addListSelectionListener(
                event -> updateActions());
        add(new JScrollPane(queueTable), BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(8, 8));
        footer.setBackground(java.awt.Color.WHITE);
        footer.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        updatePolicyDescription();
        policyDescription.setForeground(new java.awt.Color(105, 124, 142));
        footer.add(policyDescription, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setBackground(java.awt.Color.WHITE);
        boolean canCallNext = signedInDoctor != null
                || user.getRole().equalsIgnoreCase("Admin");
        callNextButton.setVisible(canCallNext);
        callNextButton.setEnabled(false);
        noResponseButton.setEnabled(false);
        callNextButton.addActionListener(event -> callNextPatient());
        noResponseButton.addActionListener(event -> markNoResponse());
        if (user.getRole().equalsIgnoreCase("Admin")) {
            actions.add(new JLabel("Queue order"));
            actions.add(queuePolicyField);
        }
        actions.add(callNextButton);
        actions.add(noResponseButton);
        footer.add(actions, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);

        doctorField.addActionListener(event -> refreshQueue());
        statusField.addActionListener(event -> refreshQueue());
        hospitalFacade.addQueueObserver(this::refreshQueue);
        refreshQueue();
    }

    private void buildDoctorFilter() {
        doctorField.addItem(null);
        for (Doctor doctor : hospitalFacade.getDoctors()) {
            doctorField.addItem(doctor);
        }
        doctorField.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(javax.swing.JList<?> list,
                    Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setText(value == null ? "All doctors" : ((Doctor) value).getFullName());
                return this;
            }
        });
        if (signedInDoctor != null) {
            doctorField.setSelectedItem(signedInDoctor);
            doctorField.setEnabled(false);
        }
    }

    private void refreshQueue() {
        updatePolicyDescription();
        Doctor selectedDoctor = signedInDoctor != null
                ? signedInDoctor : (Doctor) doctorField.getSelectedItem();
        String selectedStatus = (String) statusField.getSelectedItem();
        tableModel.setRowCount(0);
        for (QueueEntry entry : hospitalFacade.getQueueEntries()) {
            Appointment appointment = hospitalFacade.getAppointmentById(
                    entry.getAppointment().getAppointmentId());
            if (appointment == null) {
                appointment = entry.getAppointment();
            }
            if (selectedDoctor != null
                    && !appointment.getDoctor().getId().equals(selectedDoctor.getId())) {
                continue;
            }
            if (!"All".equals(selectedStatus)
                    && !entry.getStatus().name().equals(selectedStatus)) {
                continue;
            }
            tableModel.addRow(new Object[]{entry.getToken(), appointment.getPatient().getName(),
                    appointment.getPatient().getPatientId(), appointment.getDoctor().getFullName(),
                    appointment.getDoctor().getDepartment().getName(), entry.getPriority().name(),
                    entry.getStatus().name(), appointmentStatus(appointment),
                    SLOT_FORMAT.format(appointment.getSlot())});
        }
        updateActions();
    }

    private QueueEntry getSelectedEntry() {
        int selectedRow = queueTable.getSelectedRow();
        if (selectedRow < 0) {
            return null;
        }
        String token = tableModel.getValueAt(selectedRow, 0).toString();
        for (QueueEntry entry : hospitalFacade.getQueueEntries()) {
            if (entry.getToken().equals(token)) {
                return entry;
            }
        }
        return null;
    }

    private void updateActions() {
        QueueEntry selected = getSelectedEntry();
        noResponseButton.setEnabled(selected != null
                && selected.getStatus() == QueueStatus.CALLED);
        if (signedInDoctor != null) {
            callNextButton.setEnabled(signedInDoctor.isActive());
        } else {
            callNextButton.setEnabled(user.getRole().equalsIgnoreCase("Admin")
                    && doctorField.getSelectedItem() != null
                    && ((Doctor) doctorField.getSelectedItem()).isActive());
        }
    }

    private void callNextPatient() {
        Doctor doctor = signedInDoctor != null
                ? signedInDoctor : (Doctor) doctorField.getSelectedItem();
        if (doctor == null) {
            showError(this, "Select a doctor before calling the next patient.");
            return;
        }
        try {
            QueueEntry called = hospitalFacade.callNextPatient(doctor);
            if (called == null) {
                JOptionPane.showMessageDialog(this, "There are no waiting patients for this doctor.",
                        "Patient queue", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            JOptionPane.showMessageDialog(this, "Please call token " + called.getToken() + ".",
                    "Patient queue", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException | IllegalStateException | RepositoryException e) {
            showError(this, e.getMessage());
        }
    }

    private void changeQueuePolicy() {
        String selection = (String) queuePolicyField.getSelectedItem();
        try {
            if ("FIFO".equals(selection)) {
                hospitalFacade.changeQueuePolicy(new FifoPolicy());
            } else {
                hospitalFacade.changeQueuePolicy(new PriorityPolicy());
            }
            updatePolicyDescription();
        } catch (IllegalArgumentException | IllegalStateException e) {
            showError(this, e.getMessage());
            queuePolicyField.setSelectedItem(currentPolicyName());
        }
    }

    private String currentPolicyName() {
        return hospitalFacade.getQueuePolicy() instanceof PriorityPolicy
                ? "Priority" : "FIFO";
    }

    private void updatePolicyDescription() {
        if (hospitalFacade.getQueuePolicy() instanceof PriorityPolicy) {
            policyDescription.setText(
                    "Priority mode: priority patients are called before normal patients.");
        } else {
            policyDescription.setText("FIFO mode: patients are called in check-in order.");
        }
    }

    private void markNoResponse() {
        QueueEntry entry = getSelectedEntry();
        if (entry == null || entry.getStatus() != QueueStatus.CALLED) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Mark " + entry.getToken() + " as no response? The appointment will be marked NO_SHOW.",
                "Confirm no response", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            hospitalFacade.markQueueNoResponse(entry.getAppointment());
        } catch (IllegalArgumentException | IllegalStateException | RepositoryException e) {
            showError(this, e.getMessage());
        }
    }

    private static String appointmentStatus(Appointment appointment) {
        String className = appointment.getState().getClass().getSimpleName();
        return className.endsWith("State")
                ? className.substring(0, className.length() - "State".length())
                        .replaceAll("([a-z])([A-Z])", "$1_$2").toUpperCase()
                : className.toUpperCase();
    }

    private static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Patient queue",
                JOptionPane.ERROR_MESSAGE);
    }
}
