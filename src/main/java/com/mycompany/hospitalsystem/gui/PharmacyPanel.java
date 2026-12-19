package com.mycompany.hospitalsystem.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

import com.mycompany.hospitalsystem.backend.fileManagement.RepositoryException;
import com.mycompany.hospitalsystem.backend.hospitalFacade.HospitalFacade;
import com.mycompany.hospitalsystem.backend.patient.Patient;
import com.mycompany.hospitalsystem.backend.pharmacy.DispenseResult;
import com.mycompany.hospitalsystem.backend.pharmacy.Medication;
import com.mycompany.hospitalsystem.backend.pharmacy.PharmacyService;
import com.mycompany.hospitalsystem.backend.pharmacy.Prescription;
import com.mycompany.hospitalsystem.backend.pharmacy.PrescriptionItem;

public final class PharmacyPanel extends JPanel {

    private final PharmacyService service;
    private final HospitalFacade hospitalFacade;
    private final DefaultTableModel medicationModel = createModel(
            "Medication ID", "Medication", "Stock", "Reorder level", "Unit price", "Status");
    private final DefaultTableModel prescriptionModel = createModel(
            "Prescription ID", "Patient", "Doctor ID", "Medication", "Dosage", "Frequency",
            "Duration (days)", "Instructions", "Ordered", "Dispensed", "Remaining",
            "Stock", "Fillable now", "Status");
    private final JTable medicationTable = new JTable(medicationModel);
    private final JTable prescriptionTable = new JTable(prescriptionModel);
    private final JButton dispenseButton = new JButton("Dispense available stock");
    private final JButton rejectButton = new JButton("Reject prescription");

    public PharmacyPanel(HospitalFacade hospitalFacade) {
        this(getPharmacyService(hospitalFacade), hospitalFacade);
    }

    public PharmacyPanel(PharmacyService service) {
        this(service, null);
    }

    public PharmacyPanel(PharmacyService service, HospitalFacade hospitalFacade) {
        if (service == null) {
            throw new IllegalArgumentException("Pharmacy service is required");
        }
        this.service = service;
        this.hospitalFacade = hospitalFacade;

        setLayout(new BorderLayout());
        setBackground(new java.awt.Color(244, 247, 250));
        setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Medication inventory", createInventoryTab());
        tabs.addTab("Pending prescriptions", createPrescriptionTab());
        add(tabs, BorderLayout.CENTER);

        refreshTables();
    }

    private static PharmacyService getPharmacyService(HospitalFacade hospitalFacade) {
        if (hospitalFacade == null) {
            throw new IllegalArgumentException("Hospital facade is required");
        }
        return hospitalFacade.getPharmacyService();
    }

    private JPanel createInventoryTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBackground(java.awt.Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        configureTable(medicationTable);
        panel.add(new JScrollPane(medicationTable), BorderLayout.CENTER);

        JButton addMedicationButton = new JButton("Add medication");
        JButton addStockButton = new JButton("Add stock");
        JButton refreshButton = new JButton("Refresh");
        addMedicationButton.addActionListener(event -> addMedication());
        addStockButton.addActionListener(event -> addStock());
        refreshButton.addActionListener(event -> refreshTables());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setBackground(java.awt.Color.WHITE);
        actions.add(addMedicationButton);
        actions.add(addStockButton);
        actions.add(refreshButton);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createPrescriptionTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBackground(java.awt.Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        configureTable(prescriptionTable);
        prescriptionTable.getSelectionModel().addListSelectionListener(
                event -> updatePrescriptionActions());
        panel.add(new JScrollPane(prescriptionTable), BorderLayout.CENTER);

        dispenseButton.setEnabled(false);
        rejectButton.setEnabled(false);
        dispenseButton.addActionListener(event -> dispensePrescription());
        rejectButton.addActionListener(event -> rejectPrescription());
        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(event -> refreshTables());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setBackground(java.awt.Color.WHITE);
        actions.add(dispenseButton);
        actions.add(rejectButton);
        actions.add(refreshButton);
        panel.add(actions, BorderLayout.SOUTH);

        JLabel availabilityNote = new JLabel(
                "Fillable now is limited to the remaining prescription quantity and current stock.");
        availabilityNote.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        panel.add(availabilityNote, BorderLayout.NORTH);
        return panel;
    }

    private void addMedication() {
        JTextField idField = new JTextField();
        JTextField nameField = new JTextField();
        JTextField stockField = new JTextField("0");
        JTextField reorderField = new JTextField("0");
        JTextField priceField = new JTextField("0.00");
        Object[] fields = {
            "Medication ID:", idField,
            "Name:", nameField,
            "Starting stock:", stockField,
            "Reorder level:", reorderField,
            "Unit price:", priceField
        };
        if (JOptionPane.showConfirmDialog(this, fields, "Add medication",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            Medication medication = new Medication(idField.getText(), nameField.getText(),
                    Integer.parseInt(stockField.getText().trim()),
                    Integer.parseInt(reorderField.getText().trim()),
                    Double.parseDouble(priceField.getText().trim()));
            runInBackground(() -> service.addMedication(medication), "Medication added.");
        } catch (NumberFormatException e) {
            showError("Stock, reorder level, and price must be valid numbers.");
        } catch (IllegalArgumentException | IllegalStateException | RepositoryException e) {
            showError(e.getMessage());
        }
    }

    private void addStock() {
        List<Medication> medications = service.getMedications();
        if (medications.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Add a medication to inventory first.",
                    "Pharmacy", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JComboBox<Medication> medicationField =
                new JComboBox<>(medications.toArray(new Medication[0]));
        JTextField quantityField = new JTextField();
        Object[] fields = {"Medication:", medicationField, "Quantity to add:", quantityField};
        if (JOptionPane.showConfirmDialog(this, fields, "Add stock",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }

        Medication medication = (Medication) medicationField.getSelectedItem();
        try {
            int quantity = Integer.parseInt(quantityField.getText().trim());
            runInBackground(() -> service.addStock(medication.getId(), quantity),
                    "Inventory stock updated.");
        } catch (NumberFormatException e) {
            showError("Quantity must be a whole number.");
        } catch (IllegalArgumentException | IllegalStateException | RepositoryException e) {
            showError(e.getMessage());
        }
    }

    private void dispensePrescription() {
        String prescriptionId = getSelectedPrescriptionId();
        if (prescriptionId == null) {
            return;
        }

        new SwingWorker<DispenseResult, Void>() {
            @Override
            protected DispenseResult doInBackground() {
                return service.dispense(prescriptionId);
            }

            @Override
            protected void done() {
                try {
                    DispenseResult result = get();
                    refreshTables();
                    JOptionPane.showMessageDialog(PharmacyPanel.this,
                            String.join("\n", result.getDetails())
                                    + "\n\nFinal status: " + result.getStatus(),
                            "Dispensing result", JOptionPane.INFORMATION_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError(e.getMessage());
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    showError(cause.getMessage());
                }
            }
        }.execute();
    }

    private void rejectPrescription() {
        String prescriptionId = getSelectedPrescriptionId();
        if (prescriptionId == null) {
            return;
        }
        if (JOptionPane.showConfirmDialog(this,
                "Reject prescription " + prescriptionId + "?",
                "Confirm rejection", JOptionPane.YES_NO_OPTION)
                != JOptionPane.YES_OPTION) {
            return;
        }
        runInBackground(() -> service.rejectPrescription(prescriptionId),
                "Prescription rejected.");
    }

    private String getSelectedPrescriptionId() {
        int selectedRow = prescriptionTable.getSelectedRow();
        if (selectedRow < 0) {
            return null;
        }
        int modelRow = prescriptionTable.convertRowIndexToModel(selectedRow);
        return prescriptionModel.getValueAt(modelRow, 0).toString();
    }

    private void updatePrescriptionActions() {
        boolean selected = prescriptionTable.getSelectedRow() >= 0;
        dispenseButton.setEnabled(selected);
        rejectButton.setEnabled(selected);
    }

    void refreshTables() {
        medicationModel.setRowCount(0);
        for (Medication medication : service.getMedications()) {
            medicationModel.addRow(new Object[]{medication.getId(), medication.getName(),
                medication.getStock(), medication.getReorderLevel(), medication.getUnitPrice(),
                medication.isLowStock() ? "LOW STOCK" : "In stock"});
        }

        prescriptionModel.setRowCount(0);
        for (Prescription prescription : service.getPendingPrescriptions()) {
            String patient = getPatientLabel(prescription.getPatientId());
            for (PrescriptionItem item : prescription.getItems()) {
                int remaining = item.getRemainingQuantity();
                int stock = item.getMedication().getStock();
                prescriptionModel.addRow(new Object[]{prescription.getId(), patient,
                    prescription.getDoctorId(), item.getMedication().getName(), item.getDosage(),
                    item.getFrequency(), item.getDurationDays(), item.getInstructions(),
                    item.getQuantity(), item.getDispensedQuantity(), remaining, stock,
                    Math.min(remaining, stock), prescription.getStatus()});
            }
        }
        updatePrescriptionActions();
    }

    private String getPatientLabel(String patientId) {
        if (hospitalFacade == null) {
            return patientId;
        }
        Patient patient = hospitalFacade.findPatientById(patientId);
        return patient == null ? patientId : patient.getName() + " (" + patientId + ")";
    }

    private void runInBackground(Runnable operation, String successMessage) {
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                operation.run();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    refreshTables();
                    JOptionPane.showMessageDialog(PharmacyPanel.this, successMessage,
                            "Pharmacy", JOptionPane.INFORMATION_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError(e.getMessage());
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    showError(cause.getMessage());
                }
            }
        }.execute();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this,
                message == null || message.isBlank() ? "Pharmacy operation failed." : message,
                "Pharmacy error", JOptionPane.ERROR_MESSAGE);
    }

    private static DefaultTableModel createModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private static void configureTable(JTable table) {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.setFillsViewportHeight(true);
    }
}
