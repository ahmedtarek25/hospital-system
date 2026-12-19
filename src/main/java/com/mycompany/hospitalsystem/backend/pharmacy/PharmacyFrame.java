package com.mycompany.hospitalsystem.backend.pharmacy;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

public class PharmacyFrame extends JFrame {
    private PharmacyService service;
    private DefaultTableModel medicationModel;
    private DefaultTableModel prescriptionModel;
    private JTable medicationTable;
    private JTable prescriptionTable;

    public PharmacyFrame() {
        service = new PharmacyService();

        setTitle("Hospital Pharmacy");
        setSize(950, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Medication Inventory", createMedicationPanel());
        tabs.addTab("Prescriptions", createPrescriptionPanel());
        add(tabs);

        refreshTables();
    }

    private JPanel createMedicationPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));

        medicationModel = new DefaultTableModel(
                new String[]{"ID", "Name", "Stock", "Reorder Level", "Price", "Status"}, 0) {
            public boolean isCellEditable(int row, int column) { return false; }
        };
        medicationTable = new JTable(medicationModel);
        panel.add(new JScrollPane(medicationTable), BorderLayout.CENTER);

        JPanel buttons = new JPanel();
        JButton add = new JButton("Add Medication");
        JButton stock = new JButton("Add Stock");
        JButton refresh = new JButton("Refresh");

        add.addActionListener(e -> addMedication());
        stock.addActionListener(e -> addStock());
        refresh.addActionListener(e -> refreshTables());

        buttons.add(add);
        buttons.add(stock);
        buttons.add(refresh);
        panel.add(buttons, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createPrescriptionPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));

        prescriptionModel = new DefaultTableModel(
                new String[]{"Prescription ID", "Patient ID", "Doctor ID", "Medication Items", "Status"}, 0) {
            public boolean isCellEditable(int row, int column) { return false; }
        };
        prescriptionTable = new JTable(prescriptionModel);
        panel.add(new JScrollPane(prescriptionTable), BorderLayout.CENTER);

        JPanel buttons = new JPanel();
        JButton create = new JButton("Create Prescription");
        JButton dispense = new JButton("Dispense Selected");
        JButton reject = new JButton("Reject Selected");
        JButton refresh = new JButton("Refresh");

        create.addActionListener(e -> createPrescription());
        dispense.addActionListener(e -> dispensePrescription());
        reject.addActionListener(e -> rejectPrescription());
        refresh.addActionListener(e -> refreshTables());

        buttons.add(create);
        buttons.add(dispense);
        buttons.add(reject);
        buttons.add(refresh);
        panel.add(buttons, BorderLayout.SOUTH);

        return panel;
    }

    private void addMedication() {
        JTextField id = new JTextField();
        JTextField name = new JTextField();
        JTextField stock = new JTextField();
        JTextField reorder = new JTextField();
        JTextField price = new JTextField();

        Object[] fields = {"Medication ID:", id, "Name:", name, "Starting stock:", stock,
                "Reorder level:", reorder, "Unit price:", price};

        int answer = JOptionPane.showConfirmDialog(this, fields, "Add Medication",
                JOptionPane.OK_CANCEL_OPTION);

        if (answer == JOptionPane.OK_OPTION) {
            try {
                Medication medication = new Medication(id.getText(), name.getText(),
                        Integer.parseInt(stock.getText()), Integer.parseInt(reorder.getText()),
                        Double.parseDouble(price.getText()));
                runInBackground(() -> service.addMedication(medication), "Medication added");
            } catch (Exception ex) {
                showError(ex);
            }
        }
    }

    private void addStock() {
        List<Medication> meds = service.getMedications();
        if (meds.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Add a medication first.");
            return;
        }

        JComboBox<Medication> choice = new JComboBox<>(meds.toArray(new Medication[0]));
        JTextField quantity = new JTextField();

        Object[] fields = {"Medication:", choice, "Quantity to add:", quantity};
        int answer = JOptionPane.showConfirmDialog(this, fields, "Add Stock",
                JOptionPane.OK_CANCEL_OPTION);

        if (answer == JOptionPane.OK_OPTION) {
            try {
                Medication selected = (Medication) choice.getSelectedItem();
                int amount = Integer.parseInt(quantity.getText());
                runInBackground(() -> service.addStock(selected.getId(), amount), "Stock updated");
            } catch (Exception ex) {
                showError(ex);
            }
        }
    }

    private void createPrescription() {
        List<Medication> meds = service.getMedications();
        if (meds.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Add medications to inventory first.");
            return;
        }

        JTextField prescriptionId = new JTextField();
        JTextField patientId = new JTextField();
        JTextField doctorId = new JTextField();

        DefaultTableModel itemModel = new DefaultTableModel(
                new String[]{"Medication", "Dosage", "Frequency", "Days", "Quantity", "Instructions"}, 0) {
            public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable itemTable = new JTable(itemModel);
        ArrayList<PrescriptionItem> items = new ArrayList<>();

        JComboBox<Medication> medicationChoice = new JComboBox<>(meds.toArray(new Medication[0]));
        JTextField dosage = new JTextField("1 tablet");
        JTextField frequency = new JTextField("Twice daily");
        JTextField days = new JTextField("5");
        JTextField quantity = new JTextField("10");
        JTextField instructions = new JTextField();

        JPanel details = new JPanel(new GridLayout(0, 2, 5, 5));
        details.add(new JLabel("Medication:"));
        details.add(medicationChoice);
        details.add(new JLabel("Dosage:"));
        details.add(dosage);
        details.add(new JLabel("Frequency:"));
        details.add(frequency);
        details.add(new JLabel("Duration (days):"));
        details.add(days);
        details.add(new JLabel("Quantity:"));
        details.add(quantity);
        details.add(new JLabel("Instructions:"));
        details.add(instructions);

        JButton addItem = new JButton("Add Medication Item");
        JButton removeItem = new JButton("Remove Selected Item");

        JPanel itemButtons = new JPanel();
        itemButtons.add(addItem);
        itemButtons.add(removeItem);

        addItem.addActionListener(e -> {
            try {
                Medication selected = (Medication) medicationChoice.getSelectedItem();
                PrescriptionItem item = new PrescriptionItem(selected, dosage.getText(),
                        frequency.getText(), Integer.parseInt(days.getText()),
                        instructions.getText(), Integer.parseInt(quantity.getText()));

                items.add(item);
                itemModel.addRow(new Object[]{selected.getName(), dosage.getText(),
                        frequency.getText(), days.getText(), quantity.getText(), instructions.getText()});
            } catch (Exception ex) {
                showError(ex);
            }
        });

        removeItem.addActionListener(e -> {
            int row = itemTable.getSelectedRow();
            if (row >= 0) {
                items.remove(row);
                itemModel.removeRow(row);
            }
        });

        JPanel top = new JPanel(new GridLayout(0, 2, 5, 5));
        top.add(new JLabel("Prescription ID:"));
        top.add(prescriptionId);
        top.add(new JLabel("Patient ID:"));
        top.add(patientId);
        top.add(new JLabel("Doctor ID:"));
        top.add(doctorId);

        JPanel center = new JPanel(new BorderLayout(5, 5));
        center.add(details, BorderLayout.NORTH);
        center.add(new JScrollPane(itemTable), BorderLayout.CENTER);
        center.add(itemButtons, BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.add(top, BorderLayout.NORTH);
        content.add(center, BorderLayout.CENTER);

        int answer = JOptionPane.showConfirmDialog(this, content, "Create Prescription",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (answer == JOptionPane.OK_OPTION) {
            try {
                if (items.isEmpty()) {
                    throw new IllegalArgumentException("Add at least one medication item.");
                }

                Prescription prescription = new Prescription(prescriptionId.getText(),
                        patientId.getText(), doctorId.getText());

                for (PrescriptionItem item : items) {
                    prescription.addItem(item);
                }

                runInBackground(() -> service.addPrescription(prescription),
                        "Prescription created with " + items.size() + " medication item(s)");
            } catch (Exception ex) {
                showError(ex);
            }
        }
    }

    private void dispensePrescription() {
        int row = prescriptionTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a prescription first.");
            return;
        }

        String id = prescriptionModel.getValueAt(row, 0).toString();

        runInBackground(() -> {
            DispenseResult result = service.dispense(id);
            String message = String.join("\n", result.getDetails());
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this,
                    message + "\n\nFinal status: " + result.getStatus()));
        }, "Dispensing completed");
    }

    private void rejectPrescription() {
        int row = prescriptionTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a prescription first.");
            return;
        }

        String id = prescriptionModel.getValueAt(row, 0).toString();
        runInBackground(() -> service.rejectPrescription(id), "Prescription rejected");
    }

    private void refreshTables() {
        if (medicationModel == null || prescriptionModel == null) {
            return;
        }

        medicationModel.setRowCount(0);
        for (Medication medication : service.getMedications()) {
            medicationModel.addRow(new Object[]{medication.getId(), medication.getName(),
                    medication.getStock(), medication.getReorderLevel(), medication.getUnitPrice(),
                    medication.isLowStock() ? "LOW STOCK" : "OK"});
        }

        prescriptionModel.setRowCount(0);
        for (Prescription prescription : service.getPrescriptions()) {
            prescriptionModel.addRow(new Object[]{prescription.getId(), prescription.getPatientId(),
                    prescription.getDoctorId(), prescription.getItems().size(),
                    prescription.getStatus()});
        }
    }

    private void runInBackground(Runnable task, String successMessage) {
        new SwingWorker<Void, Void>() {
            protected Void doInBackground() {
                task.run();
                return null;
            }

            protected void done() {
                try {
                    get();
                    refreshTables();
                    JOptionPane.showMessageDialog(PharmacyFrame.this, successMessage);
                } catch (Exception ex) {
                    showError(ex.getCause() == null ? ex : ex.getCause());
                }
            }
        }.execute();
    }

    private void showError(Throwable ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error",
                JOptionPane.ERROR_MESSAGE);
    }
}
