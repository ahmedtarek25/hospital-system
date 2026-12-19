package com.mycompany.hospitalsystem.gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

import com.mycompany.hospitalsystem.backend.Accountant.Invoice;
import com.mycompany.hospitalsystem.backend.Accountant.InvoiceItem;
import com.mycompany.hospitalsystem.backend.Accountant.Method;
import com.mycompany.hospitalsystem.backend.Accountant.Payment;
import com.mycompany.hospitalsystem.backend.consultation.Consultation;
import com.mycompany.hospitalsystem.backend.fileManagement.RepositoryException;
import com.mycompany.hospitalsystem.backend.hospitalFacade.HospitalFacade;
import com.mycompany.hospitalsystem.backend.patient.Patient;
import com.mycompany.hospitalsystem.backend.pharmacy.PharmacyService;
import com.mycompany.hospitalsystem.backend.pharmacy.Prescription;

public final class BillingPanel extends JPanel {

    private final HospitalFacade hospitalFacade;
    private final DefaultTableModel invoiceModel = createModel(
            "Invoice", "Consultation", "Patient", "Subtotal", "Discount", "Total",
            "Paid", "Balance", "Status");
    private final DefaultTableModel itemModel = createModel(
            "Description", "Quantity", "Unit price", "Amount");
    private final DefaultTableModel paymentModel = createModel(
            "Date", "Method", "Amount");
    private final JTable invoiceTable = new JTable(invoiceModel);
    private final JTable itemTable = new JTable(itemModel);
    private final JTable paymentTable = new JTable(paymentModel);
    private final JButton paymentButton = new JButton("Record payment");

    public BillingPanel(HospitalFacade hospitalFacade) {
        if (hospitalFacade == null) {
            throw new IllegalArgumentException("Hospital facade is required");
        }
        this.hospitalFacade = hospitalFacade;
        setLayout(new BorderLayout(8, 8));
        setBackground(new java.awt.Color(244, 247, 250));
        setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        buildWorkspace();
        refreshTables();
    }

    private void buildWorkspace() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setBackground(java.awt.Color.WHITE);
        JButton createInvoiceButton = new JButton("Generate invoice");
        JButton refreshButton = new JButton("Refresh");
        createInvoiceButton.addActionListener(event -> createInvoice());
        refreshButton.addActionListener(event -> refreshTables());
        paymentButton.setEnabled(false);
        paymentButton.addActionListener(event -> recordPayment());
        actions.add(createInvoiceButton);
        actions.add(paymentButton);
        actions.add(refreshButton);
        add(actions, BorderLayout.NORTH);

        configureTable(invoiceTable);
        configureTable(itemTable);
        configureTable(paymentTable);
        invoiceTable.getSelectionModel().addListSelectionListener(
                event -> showSelectedInvoice());

        JTabbedPane details = new JTabbedPane();
        details.addTab("Invoice items", new JScrollPane(itemTable));
        details.addTab("Payment history", new JScrollPane(paymentTable));
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(invoiceTable), details);
        splitPane.setResizeWeight(0.65);
        splitPane.setDividerLocation(360);
        add(splitPane, BorderLayout.CENTER);
    }

    private void createInvoice() {
        List<Consultation> consultations = getUnbilledCompletedConsultations();
        if (consultations.isEmpty()) {
            JOptionPane.showMessageDialog(this, "There are no unbilled completed consultations.",
                    "Billing", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JComboBox<Consultation> consultationField =
                new JComboBox<>(consultations.toArray(new Consultation[0]));
        consultationField.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Consultation) {
                    Consultation consultation = (Consultation) value;
                    setText(consultation.getPatient().getName() + " | "
                            + consultation.getConsultationId() + " | "
                            + consultation.getDiagnosis());
                }
                return this;
            }
        });
        JTextField discountField = new JTextField("0", 8);
        DefaultTableModel additionalItemsModel = createModel(
                "Service", "Quantity", "Unit price", "Amount");
        JTable additionalItemsTable = new JTable(additionalItemsModel);
        List<InvoiceItem> additionalItems = new ArrayList<>();

        JButton addServiceButton = new JButton("Add additional service");
        addServiceButton.addActionListener(event ->
                addAdditionalService(additionalItems, additionalItemsModel));
        JButton removeServiceButton = new JButton("Remove selected");
        removeServiceButton.addActionListener(event -> {
            int row = additionalItemsTable.getSelectedRow();
            if (row >= 0) {
                additionalItems.remove(row);
                additionalItemsModel.removeRow(row);
            }
        });
        JPanel serviceActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        serviceActions.add(addServiceButton);
        serviceActions.add(removeServiceButton);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 6));
        form.add(new JLabel("Completed consultation:"));
        form.add(consultationField);
        form.add(new JLabel("Discount (%):"));
        form.add(discountField);

        JPanel servicePanel = new JPanel(new BorderLayout(4, 4));
        servicePanel.add(serviceActions, BorderLayout.NORTH);
        servicePanel.add(new JScrollPane(additionalItemsTable), BorderLayout.CENTER);
        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.add(form, BorderLayout.NORTH);
        content.add(servicePanel, BorderLayout.CENTER);
        JLabel medicationNote = new JLabel(
                "Medication charges include dispensed quantities; generate after pharmacy fulfillment.");
        medicationNote.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 4));
        content.add(medicationNote, BorderLayout.SOUTH);

        if (JOptionPane.showConfirmDialog(this, content, "Generate invoice",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }

        Consultation consultation = (Consultation) consultationField.getSelectedItem();
        if (consultation == null) {
            showError("Select a consultation.");
            return;
        }
        double discountPercent;
        try {
            discountPercent = Double.parseDouble(discountField.getText().trim());
            if (!Double.isFinite(discountPercent)
                    || discountPercent < 0 || discountPercent > 100) {
                throw new IllegalArgumentException("Discount must be between 0 and 100.");
            }
        } catch (NumberFormatException e) {
            showError("Enter a valid discount percentage.");
            return;
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
            return;
        }

        List<InvoiceItem> selectedAdditionalItems = List.copyOf(additionalItems);
        runInBackground(() -> {
            Prescription prescription = consultation.getPrescription();
            if (prescription != null) {
                PharmacyService pharmacyService = hospitalFacade.getPharmacyService();
                Prescription currentPrescription =
                        pharmacyService.getPrescriptionById(prescription.getId());
                if (currentPrescription != null) {
                    prescription = currentPrescription;
                }
            }
            return hospitalFacade.createInvoice(consultation, prescription,
                    selectedAdditionalItems, discountPercent);
        }, invoice -> JOptionPane.showMessageDialog(this,
                "Invoice " + invoice.getInvoiceNo() + " generated. Total: "
                        + formatAmount(invoice.total()),
                "Billing", JOptionPane.INFORMATION_MESSAGE));
    }

    private void addAdditionalService(List<InvoiceItem> items, DefaultTableModel model) {
        JTextField descriptionField = new JTextField();
        JTextField quantityField = new JTextField("1");
        JTextField priceField = new JTextField();
        Object[] fields = {
            "Service:", descriptionField,
            "Quantity:", quantityField,
            "Unit price:", priceField
        };
        if (JOptionPane.showConfirmDialog(this, fields, "Add additional service",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            InvoiceItem item = new InvoiceItem(descriptionField.getText(),
                    Integer.parseInt(quantityField.getText().trim()),
                    Double.parseDouble(priceField.getText().trim()));
            items.add(item);
            model.addRow(new Object[]{item.getDescription(), item.getQty(),
                formatAmount(item.getUnitPrice()), formatAmount(item.amount())});
        } catch (NumberFormatException e) {
            showError("Quantity and unit price must be valid numbers.");
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    private void recordPayment() {
        Invoice invoice = getSelectedInvoice();
        if (invoice == null) {
            return;
        }
        JTextField amountField = new JTextField(
                String.format(Locale.ROOT, "%.2f", invoice.remaining()), 10);
        JComboBox<Method> methodField = new JComboBox<>(Method.values());
        Object[] fields = {"Amount:", amountField, "Payment method:", methodField};
        if (JOptionPane.showConfirmDialog(this, fields, "Record payment",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            double amount = Double.parseDouble(amountField.getText().trim());
            Method method = (Method) methodField.getSelectedItem();
            runInBackground(() -> {
                hospitalFacade.recordPayment(invoice, amount, method);
                return null;
            }, ignored -> JOptionPane.showMessageDialog(this, "Payment recorded.",
                    "Billing", JOptionPane.INFORMATION_MESSAGE));
        } catch (NumberFormatException e) {
            showError("Enter a valid payment amount.");
        } catch (IllegalArgumentException | IllegalStateException | RepositoryException e) {
            showError(e.getMessage());
        }
    }

    private List<Consultation> getUnbilledCompletedConsultations() {
        Set<String> invoicedConsultationIds = new HashSet<>();
        for (Invoice invoice : hospitalFacade.getInvoices()) {
            if (invoice.getConsultationId() != null) {
                invoicedConsultationIds.add(invoice.getConsultationId());
            }
        }

        List<Consultation> result = new ArrayList<>();
        for (Patient patient : hospitalFacade.getPatients()) {
            for (Consultation consultation
                    : hospitalFacade.getPatientConsultations(patient.getPatientId())) {
                if (consultation.isCompleted()
                        && !invoicedConsultationIds.contains(consultation.getConsultationId())) {
                    result.add(consultation);
                }
            }
        }
        result.sort(Comparator.comparing(Consultation::getConsultationId));
        return result;
    }

    void refreshTables() {
        String selectedInvoiceNumber = getSelectedInvoiceNumber();
        invoiceModel.setRowCount(0);
        List<Invoice> invoices = new ArrayList<>(hospitalFacade.getInvoices());
        invoices.sort(Comparator.comparing(Invoice::getInvoiceNo));
        for (Invoice invoice : invoices) {
            invoiceModel.addRow(new Object[]{invoice.getInvoiceNo(),
                invoice.getConsultationId() == null ? "" : invoice.getConsultationId(),
                invoice.getPatient().getName(), formatAmount(invoice.subtotal()),
                formatAmount(invoice.getDiscountPercent()), formatAmount(invoice.total()),
                formatAmount(invoice.getPaidAmount()), formatAmount(invoice.remaining()),
                invoice.getStatus()});
        }

        if (selectedInvoiceNumber != null) {
            for (int modelRow = 0; modelRow < invoiceModel.getRowCount(); modelRow++) {
                if (selectedInvoiceNumber.equals(invoiceModel.getValueAt(modelRow, 0))) {
                    int viewRow = invoiceTable.convertRowIndexToView(modelRow);
                    invoiceTable.setRowSelectionInterval(viewRow, viewRow);
                    return;
                }
            }
        }
        if (invoiceTable.getRowCount() > 0) {
            invoiceTable.setRowSelectionInterval(0, 0);
        } else {
            showSelectedInvoice();
        }
    }

    private void showSelectedInvoice() {
        itemModel.setRowCount(0);
        paymentModel.setRowCount(0);
        Invoice invoice = getSelectedInvoice();
        if (invoice == null) {
            paymentButton.setEnabled(false);
            return;
        }

        for (InvoiceItem item : invoice.getItems()) {
            itemModel.addRow(new Object[]{item.getDescription(), item.getQty(),
                formatAmount(item.getUnitPrice()), formatAmount(item.amount())});
        }
        for (Payment payment : invoice.getPayments()) {
            paymentModel.addRow(new Object[]{payment.getDate(), payment.getMethod(),
                formatAmount(payment.getAmount())});
        }
        paymentButton.setEnabled(invoice.remaining() > 0);
    }

    private Invoice getSelectedInvoice() {
        int selectedRow = invoiceTable.getSelectedRow();
        if (selectedRow < 0) {
            return null;
        }
        int modelRow = invoiceTable.convertRowIndexToModel(selectedRow);
        String invoiceNumber = invoiceModel.getValueAt(modelRow, 0).toString();
        for (Invoice invoice : hospitalFacade.getInvoices()) {
            if (invoice.getInvoiceNo().equals(invoiceNumber)) {
                return invoice;
            }
        }
        return null;
    }

    private String getSelectedInvoiceNumber() {
        int selectedRow = invoiceTable.getSelectedRow();
        if (selectedRow < 0) {
            return null;
        }
        int modelRow = invoiceTable.convertRowIndexToModel(selectedRow);
        return invoiceModel.getValueAt(modelRow, 0).toString();
    }

    private <T> void runInBackground(Callable<T> operation, Consumer<T> onSuccess) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return operation.call();
            }

            @Override
            protected void done() {
                try {
                    T result = get();
                    refreshTables();
                    onSuccess.accept(result);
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
                message == null || message.isBlank() ? "Billing operation failed." : message,
                "Billing error", JOptionPane.ERROR_MESSAGE);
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

    private static void configureTable(JTable table) {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.setFillsViewportHeight(true);
    }
}
