package com.mycompany.hospitalsystem.gui;

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.time.DayOfWeek;
import java.time.LocalTime;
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
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

import com.mycompany.hospitalsystem.backend.appointment.Appointment;
import com.mycompany.hospitalsystem.backend.doctor.Department;
import com.mycompany.hospitalsystem.backend.doctor.Doctor;
import com.mycompany.hospitalsystem.backend.doctor.Schedule;
import com.mycompany.hospitalsystem.backend.fileManagement.RepositoryException;
import com.mycompany.hospitalsystem.backend.hospitalFacade.HospitalFacade;

public final class DoctorsDepartmentsPanel extends JPanel {

    private final HospitalFacade hospitalFacade;
    private final DefaultTableModel doctorsModel = createTableModel(
            "Doctor ID", "Name", "Specialty", "Department", "Fee", "Status");
    private final DefaultTableModel departmentsModel = createTableModel(
            "Department", "Doctors");
    private final JTable doctorsTable = new JTable(doctorsModel);
    private final JTable departmentsTable = new JTable(departmentsModel);
    private final JButton editDoctorButton = new JButton("Edit");
    private final JButton scheduleButton = new JButton("Working schedule");
    private final JButton appointmentsButton = new JButton("Appointments");
    private final JButton statusButton = new JButton("Deactivate");

    public DoctorsDepartmentsPanel(HospitalFacade hospitalFacade) {
        if (hospitalFacade == null) {
            throw new IllegalArgumentException("Hospital facade is required");
        }
        this.hospitalFacade = hospitalFacade;
        setLayout(new BorderLayout());
        setBackground(new java.awt.Color(244, 247, 250));

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Doctors", createDoctorsTab());
        tabs.addTab("Departments", createDepartmentsTab());
        add(tabs, BorderLayout.CENTER);

        refreshDoctors();
        refreshDepartments();
    }

    private JPanel createDoctorsTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(java.awt.Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel toolbar = new JPanel(new BorderLayout(8, 8));
        toolbar.setBackground(java.awt.Color.WHITE);
        JLabel title = new JLabel("Doctor directory");
        title.setFont(title.getFont().deriveFont(java.awt.Font.BOLD, 16f));
        toolbar.add(title, BorderLayout.WEST);
        JButton addDoctorButton = new JButton("Add doctor");
        addDoctorButton.addActionListener(event -> showDoctorForm(null));
        toolbar.add(addDoctorButton, BorderLayout.EAST);
        panel.add(toolbar, BorderLayout.NORTH);

        configureTable(doctorsTable);
        panel.add(new JScrollPane(doctorsTable), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setBackground(java.awt.Color.WHITE);
        editDoctorButton.setEnabled(false);
        scheduleButton.setEnabled(false);
        appointmentsButton.setEnabled(false);
        statusButton.setEnabled(false);
        editDoctorButton.addActionListener(event -> showDoctorForm(getSelectedDoctor()));
        scheduleButton.addActionListener(event -> showScheduleDialog(getSelectedDoctor()));
        appointmentsButton.addActionListener(event -> showAppointments(getSelectedDoctor()));
        statusButton.addActionListener(event -> changeDoctorStatus(getSelectedDoctor()));
        actions.add(editDoctorButton);
        actions.add(scheduleButton);
        actions.add(appointmentsButton);
        actions.add(statusButton);
        panel.add(actions, BorderLayout.SOUTH);

        doctorsTable.getSelectionModel().addListSelectionListener(event -> updateDoctorActions());
        return panel;
    }

    private JPanel createDepartmentsTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(java.awt.Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel toolbar = new JPanel(new BorderLayout(8, 8));
        toolbar.setBackground(java.awt.Color.WHITE);
        JLabel title = new JLabel("Departments");
        title.setFont(title.getFont().deriveFont(java.awt.Font.BOLD, 16f));
        toolbar.add(title, BorderLayout.WEST);
        JButton addDepartmentButton = new JButton("Add department");
        addDepartmentButton.addActionListener(event -> promptAddDepartment(this));
        toolbar.add(addDepartmentButton, BorderLayout.EAST);
        panel.add(toolbar, BorderLayout.NORTH);

        configureTable(departmentsTable);
        panel.add(new JScrollPane(departmentsTable), BorderLayout.CENTER);
        return panel;
    }

    private void updateDoctorActions() {
        Doctor doctor = getSelectedDoctor();
        boolean selected = doctor != null;
        editDoctorButton.setEnabled(selected);
        scheduleButton.setEnabled(selected);
        appointmentsButton.setEnabled(selected);
        statusButton.setEnabled(selected);
        if (selected) {
            statusButton.setText(doctor.isActive() ? "Deactivate" : "Activate");
        }
    }

    private Doctor getSelectedDoctor() {
        int selectedRow = doctorsTable.getSelectedRow();
        if (selectedRow < 0) {
            return null;
        }
        String doctorId = doctorsModel.getValueAt(selectedRow, 0).toString();
        return hospitalFacade.getDoctorById(doctorId);
    }

    private void refreshDoctors() {
        doctorsModel.setRowCount(0);
        for (Doctor doctor : hospitalFacade.getDoctors()) {
            doctorsModel.addRow(new Object[]{doctor.getId(), doctor.getFullName(),
                    doctor.getSpecialty(), doctor.getDepartment().getName(),
                    formatAmount(doctor.getConsultationFee()),
                    doctor.isActive() ? "Active" : "Inactive"});
        }
        updateDoctorActions();
    }

    private void refreshDepartments() {
        departmentsModel.setRowCount(0);
        List<Doctor> doctors = hospitalFacade.getDoctors();
        for (Department department : hospitalFacade.getDepartments()) {
            int doctorCount = 0;
            for (Doctor doctor : doctors) {
                if (doctor.getDepartment().getName().equalsIgnoreCase(department.getName())) {
                    doctorCount++;
                }
            }
            departmentsModel.addRow(new Object[]{department.getName(), doctorCount});
        }
    }

    private void showDoctorForm(Doctor doctor) {
        Window owner = javax.swing.SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, doctor == null ? "Add doctor" : "Edit doctor",
                Dialog.ModalityType.APPLICATION_MODAL);
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 18, 12, 18));
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(5, 5, 5, 5);
        constraints.anchor = GridBagConstraints.LINE_START;
        constraints.fill = GridBagConstraints.HORIZONTAL;

        JTextField fullNameField = new JTextField(
                doctor == null ? "" : doctor.getFullName(), 22);
        JTextField usernameField = new JTextField(
                doctor == null ? "" : doctor.getUsername(), 22);
        usernameField.setEditable(doctor == null);
        JPasswordField passwordField = new JPasswordField(22);
        JComboBox<String> departmentField = new JComboBox<>();
        departmentField.setEditable(false);
        populateDepartments(departmentField);
        if (doctor != null) {
            departmentField.setSelectedItem(doctor.getDepartment().getName());
        }
        JTextField specialtyField = new JTextField(
                doctor == null ? "" : doctor.getSpecialty(), 22);
        JTextField feeField = new JTextField(doctor == null ? "" :
                formatAmount(doctor.getConsultationFee()), 22);

        int row = 0;
        addFormRow(form, constraints, row++, "Full name", fullNameField);
        addFormRow(form, constraints, row++, "Username", usernameField);
        if (doctor == null) {
            addFormRow(form, constraints, row++, "Password", passwordField);
        }
        addFormRow(form, constraints, row++, "Department", departmentField);
        addFormRow(form, constraints, row++, "Specialty", specialtyField);
        addFormRow(form, constraints, row, "Consultation fee", feeField);

        JButton addDepartment = new JButton("Add department");
        addDepartment.addActionListener(event -> {
            Department created = promptAddDepartment(dialog);
            if (created != null) {
                populateDepartments(departmentField);
                departmentField.setSelectedItem(created.getName());
            }
        });
        JPanel departmentRow = new JPanel(new BorderLayout(8, 0));
        departmentRow.add(departmentField, BorderLayout.CENTER);
        departmentRow.add(addDepartment, BorderLayout.EAST);
        form.remove(departmentField);
        addFormRow(form, constraints, row - 2, "Department", departmentRow);

        JButton cancel = new JButton("Cancel");
        cancel.addActionListener(event -> dialog.dispose());
        JButton save = new JButton(doctor == null ? "Create doctor" : "Save changes");
        save.addActionListener(event -> {
            char[] password = passwordField.getPassword();
            try {
                String departmentName = (String) departmentField.getSelectedItem();
                double fee = Double.parseDouble(feeField.getText().trim());
                if (doctor == null) {
                    hospitalFacade.registerDoctor(usernameField.getText().trim(),
                            new String(password), fullNameField.getText().trim(),
                            specialtyField.getText().trim(), fee, departmentName);
                } else {
                    hospitalFacade.updateDoctor(doctor.getId(), fullNameField.getText().trim(),
                            specialtyField.getText().trim(), fee, departmentName);
                }
                refreshDoctors();
                refreshDepartments();
                dialog.dispose();
            } catch (NumberFormatException e) {
                showError(dialog, "Enter a valid consultation fee");
            } catch (IllegalArgumentException | IllegalStateException | RepositoryException e) {
                showError(dialog, e.getMessage());
            } finally {
                java.util.Arrays.fill(password, '\0');
                passwordField.setText("");
            }
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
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

    private void populateDepartments(JComboBox<String> departmentField) {
        String selected = (String) departmentField.getSelectedItem();
        departmentField.removeAllItems();
        for (Department department : hospitalFacade.getDepartments()) {
            departmentField.addItem(department.getName());
        }
        if (selected != null) {
            departmentField.setSelectedItem(selected);
        }
    }

    private Department promptAddDepartment(java.awt.Component parent) {
        String name = JOptionPane.showInputDialog(parent, "Department name:",
                "Add department", JOptionPane.PLAIN_MESSAGE);
        if (name == null) {
            return null;
        }
        try {
            Department department = hospitalFacade.registerDepartment(name);
            refreshDepartments();
            return department;
        } catch (IllegalArgumentException | RepositoryException e) {
            showError(parent, e.getMessage());
            return null;
        }
    }

    private void changeDoctorStatus(Doctor doctor) {
        if (doctor == null) {
            return;
        }
        try {
            hospitalFacade.setDoctorActive(doctor.getId(), !doctor.isActive());
            refreshDoctors();
        } catch (IllegalArgumentException | RepositoryException e) {
            showError(this, e.getMessage());
        }
    }

    private void showScheduleDialog(Doctor doctor) {
        if (doctor == null) {
            return;
        }
        Window owner = javax.swing.SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Working schedule - " + doctor.getFullName(),
                Dialog.ModalityType.APPLICATION_MODAL);
        DefaultTableModel model = createTableModel("Day", "Start", "End", "Slot (minutes)");
        JTable table = new JTable(model);
        configureTable(table);

        JComboBox<DayOfWeek> dayField = new JComboBox<>(DayOfWeek.values());
        JTextField startField = new JTextField("09:00", 6);
        JTextField endField = new JTextField("17:00", 6);
        JTextField durationField = new JTextField("30", 5);
        JPanel addForm = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        addForm.add(new JLabel("Day"));
        addForm.add(dayField);
        addForm.add(new JLabel("Start"));
        addForm.add(startField);
        addForm.add(new JLabel("End"));
        addForm.add(endField);
        addForm.add(new JLabel("Minutes"));
        addForm.add(durationField);

        JButton addSchedule = new JButton("Add schedule");
        addSchedule.addActionListener(event -> {
            Schedule schedule;
            try {
                schedule = new Schedule((DayOfWeek) dayField.getSelectedItem(),
                        LocalTime.parse(startField.getText().trim()),
                        LocalTime.parse(endField.getText().trim()),
                        Integer.parseInt(durationField.getText().trim()));
            } catch (DateTimeParseException | NumberFormatException e) {
                showError(dialog, "Use valid times (HH:mm) and a positive duration.");
                return;
            } catch (IllegalArgumentException e) {
                showError(dialog, e.getMessage());
                return;
            }

            try {
                hospitalFacade.addDoctorSchedule(doctor.getId(), schedule);
                refreshScheduleTable(model, doctor.getId());
                refreshDoctors();
            } catch (IllegalArgumentException | IllegalStateException | RepositoryException e) {
                showError(dialog, e.getMessage());
            }
        });

        JButton removeSchedule = new JButton("Remove selected");
        removeSchedule.addActionListener(event -> {
            int selectedRow = table.getSelectedRow();
            List<Schedule> schedules = hospitalFacade.getDoctorById(doctor.getId()).getSchedules();
            if (selectedRow < 0 || selectedRow >= schedules.size()) {
                showError(dialog, "Select a schedule to remove.");
                return;
            }
            try {
                hospitalFacade.removeDoctorSchedule(doctor.getId(), schedules.get(selectedRow));
                refreshScheduleTable(model, doctor.getId());
                refreshDoctors();
            } catch (IllegalArgumentException | IllegalStateException | RepositoryException e) {
                showError(dialog, e.getMessage());
            }
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton close = new JButton("Close");
        close.addActionListener(event -> dialog.dispose());
        actions.add(removeSchedule);
        actions.add(close);

        JPanel content = new JPanel(new BorderLayout(6, 6));
        content.add(addForm, BorderLayout.NORTH);
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        content.add(addSchedule, BorderLayout.WEST);
        content.add(actions, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        refreshScheduleTable(model, doctor.getId());
        dialog.setSize(760, 420);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void refreshScheduleTable(DefaultTableModel model, String doctorId) {
        model.setRowCount(0);
        Doctor doctor = hospitalFacade.getDoctorById(doctorId);
        if (doctor == null) {
            return;
        }
        for (Schedule schedule : doctor.getSchedules()) {
            model.addRow(new Object[]{schedule.getDay(), schedule.getStart(),
                    schedule.getEnd(), schedule.getSlotMinutes()});
        }
    }

    private void showAppointments(Doctor doctor) {
        if (doctor == null) {
            return;
        }
        List<Object[]> rows = new ArrayList<>();
        for (Appointment appointment : hospitalFacade.getDoctorAppointments(doctor.getId())) {
            rows.add(new Object[]{appointment.getSlot(), appointment.getPatient().getName(),
                    appointment.getPatient().getPatientId(),
                    appointment.getState().getClass().getSimpleName().replace("State", "")});
        }
        DefaultTableModel model = createTableModel("Date and time", "Patient", "Patient ID",
                "Status");
        for (Object[] row : rows) {
            model.addRow(row);
        }

        JDialog dialog = new JDialog(
                javax.swing.SwingUtilities.getWindowAncestor(this),
                "Appointments - " + doctor.getFullName(), Dialog.ModalityType.APPLICATION_MODAL);
        JTable table = new JTable(model);
        configureTable(table);
        dialog.add(new JScrollPane(table), BorderLayout.CENTER);
        JButton close = new JButton("Close");
        close.addActionListener(event -> dialog.dispose());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.add(close);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.setSize(720, 400);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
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
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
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

    private static String formatAmount(double amount) {
        return String.format(Locale.ROOT, "%.2f", amount);
    }

    private static void showError(java.awt.Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Doctor management",
                JOptionPane.ERROR_MESSAGE);
    }
}
