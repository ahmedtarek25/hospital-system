package com.mycompany.hospitalsystem.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JTabbedPane;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

import com.mycompany.hospitalsystem.backend.Accountant.Invoice;
import com.mycompany.hospitalsystem.backend.Accountant.InvoiceStatus;
import com.mycompany.hospitalsystem.backend.Accountant.Payment;
import com.mycompany.hospitalsystem.backend.appointment.Appointment;
import com.mycompany.hospitalsystem.backend.appointment.CancelledState;
import com.mycompany.hospitalsystem.backend.consultation.Consultation;
import com.mycompany.hospitalsystem.backend.hospitalFacade.HospitalFacade;
import com.mycompany.hospitalsystem.backend.pharmacy.Medication;
import com.mycompany.hospitalsystem.backend.userManagement.User;

public final class ReportsPanel extends JPanel {

    private static final Color TEXT_COLOR = new Color(37, 59, 80);
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm");

    private final HospitalFacade hospitalFacade;
    private final boolean includeInventory;
    private final JSpinner dateSelector = new JSpinner(new SpinnerDateModel());
    private final JCheckBox paymentsForSelectedDate =
            new JCheckBox("Selected date only");

    private final JLabel appointmentCount = new JLabel("0");
    private final JLabel cancellationCount = new JLabel("0");
    private final JLabel invoiceCount = new JLabel("0");
    private final JLabel outstandingBalance = new JLabel("0.00");
    private final JLabel collectedTotal = new JLabel("0.00");
    private final JLabel paymentCount = new JLabel("0");
    private final JLabel paymentTotal = new JLabel("0.00");
    private final JLabel consultationCount = new JLabel("0");
    private final JLabel completedConsultationCount = new JLabel("0");
    private final JLabel lowStockCount = new JLabel("0");
    private final JLabel inventoryValue = new JLabel("0.00");

    private final DefaultTableModel appointmentsModel = createModel(new Class<?>[]{
            String.class, String.class, String.class, String.class},
            "Time", "Patient", "Doctor", "Status");
    private final DefaultTableModel invoicesModel = createModel(new Class<?>[]{
            String.class, String.class, BigDecimal.class, BigDecimal.class,
            BigDecimal.class, String.class},
            "Invoice", "Patient", "Total", "Paid", "Balance", "Status");
    private final DefaultTableModel paymentsModel = createModel(new Class<?>[]{
            LocalDate.class, String.class, String.class, BigDecimal.class, String.class},
            "Date", "Invoice", "Patient", "Amount", "Method");
    private final DefaultTableModel consultationsModel = createModel(new Class<?>[]{
            String.class, String.class, String.class, String.class},
            "Consultation", "Patient", "Doctor", "Status");
    private final DefaultTableModel inventoryModel = createModel(new Class<?>[]{
            String.class, Integer.class, Integer.class, BigDecimal.class, String.class},
            "Medication", "Stock", "Reorder level", "Stock value", "Status");

    private final TableRowSorter<DefaultTableModel> appointmentsSorter =
            new TableRowSorter<>(appointmentsModel);
    private final TableRowSorter<DefaultTableModel> invoicesSorter =
            new TableRowSorter<>(invoicesModel);
    private final TableRowSorter<DefaultTableModel> paymentsSorter =
            new TableRowSorter<>(paymentsModel);
    private final TableRowSorter<DefaultTableModel> consultationsSorter =
            new TableRowSorter<>(consultationsModel);
    private final TableRowSorter<DefaultTableModel> inventorySorter =
            new TableRowSorter<>(inventoryModel);

    private final JTextField appointmentSearch = new JTextField(16);
    private final JComboBox<String> appointmentStatusFilter = new JComboBox<>();
    private final JTextField invoiceSearch = new JTextField(16);
    private final JComboBox<String> invoiceStatusFilter = new JComboBox<>(
            new String[]{"All statuses", "Unpaid", "Partially paid", "Paid"});
    private final JTextField paymentSearch = new JTextField(16);
    private final JTextField consultationSearch = new JTextField(16);
    private final JComboBox<String> consultationStatusFilter = new JComboBox<>(
            new String[]{"All statuses", "In progress", "Completed"});
    private final JTextField inventorySearch = new JTextField(16);
    private final JComboBox<String> inventoryStatusFilter = new JComboBox<>(
            new String[]{"All inventory", "Low stock only"});

    public ReportsPanel(HospitalFacade hospitalFacade) {
        this(hospitalFacade, null);
    }

    public ReportsPanel(HospitalFacade hospitalFacade, User user) {
        if (hospitalFacade == null) {
            throw new IllegalArgumentException("Hospital facade is required");
        }
        this.hospitalFacade = hospitalFacade;
        this.includeInventory = user == null || "admin".equalsIgnoreCase(user.getRole());

        setLayout(new BorderLayout(10, 10));
        setBackground(new Color(244, 247, 250));
        add(createToolbar(), BorderLayout.NORTH);
        add(createReportTabs(), BorderLayout.CENTER);

        dateSelector.addChangeListener(event -> refreshReport());
        paymentsForSelectedDate.addActionListener(event -> refreshReport());
        appointmentStatusFilter.addActionListener(event -> applyFilters(
                appointmentsSorter, appointmentSearch, appointmentStatusFilter, 3,
                "All statuses"));
        invoiceStatusFilter.addActionListener(event -> applyFilters(
                invoicesSorter, invoiceSearch, invoiceStatusFilter, 5,
                "All statuses"));
        consultationStatusFilter.addActionListener(event -> applyFilters(
                consultationsSorter, consultationSearch, consultationStatusFilter, 3,
                "All statuses"));
        inventoryStatusFilter.addActionListener(event -> applyFilters(
                inventorySorter, inventorySearch, inventoryStatusFilter, 4,
                "All inventory"));
        listenForSearch(appointmentSearch, () -> applyFilters(
                appointmentsSorter, appointmentSearch, appointmentStatusFilter, 3,
                "All statuses"));
        listenForSearch(invoiceSearch, () -> applyFilters(
                invoicesSorter, invoiceSearch, invoiceStatusFilter, 5,
                "All statuses"));
        listenForSearch(paymentSearch, () -> applyFilters(
                paymentsSorter, paymentSearch, null, -1, null));
        listenForSearch(consultationSearch, () -> applyFilters(
                consultationsSorter, consultationSearch, consultationStatusFilter, 3,
                "All statuses"));
        listenForSearch(inventorySearch, () -> applyFilters(
                inventorySorter, inventorySearch, inventoryStatusFilter, 4,
                "All inventory"));
        refreshReport();
    }

    public void refreshReport() {
        LocalDate selectedDate = selectedDate();
        refreshAppointments(selectedDate);
        refreshInvoices();
        refreshPayments(selectedDate);
        refreshConsultations();
        if (includeInventory) {
            refreshInventory();
        }
    }

    private JPanel createToolbar() {
        JPanel toolbar = new JPanel(new BorderLayout(8, 8));
        toolbar.setBackground(Color.WHITE);
        toolbar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 230, 237)),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        JLabel title = new JLabel("Hospital reports");
        title.setForeground(TEXT_COLOR);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 17f));
        toolbar.add(title, BorderLayout.NORTH);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        controls.setBackground(Color.WHITE);
        controls.add(new JLabel("Selected date"));
        dateSelector.setEditor(new JSpinner.DateEditor(dateSelector, "yyyy-MM-dd"));
        controls.add(dateSelector);
        controls.add(new JLabel("The date filters appointments and, optionally, payments."));
        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(event -> refreshReport());
        controls.add(refreshButton);
        toolbar.add(controls, BorderLayout.CENTER);
        return toolbar;
    }

    private JTabbedPane createReportTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Appointments", createDataTab(
                createMetrics(
                        new String[]{"Appointments", "Cancellations"},
                        new JLabel[]{appointmentCount, cancellationCount}),
                createAppointmentFilters(), createTable(appointmentsModel, appointmentsSorter),
                "Counts are for appointments scheduled on the selected date."));
        tabs.addTab("Invoices", createDataTab(
                createMetrics(
                        new String[]{"Invoices", "Outstanding balance", "Collected total"},
                        new JLabel[]{invoiceCount, outstandingBalance, collectedTotal}),
                createInvoiceFilters(), createTable(invoicesModel, invoicesSorter),
                "Invoices have no stored issue date, so this report shows all invoices."));
        tabs.addTab("Payments", createDataTab(
                createMetrics(
                        new String[]{"Payments", "Amount received"},
                        new JLabel[]{paymentCount, paymentTotal}),
                createPaymentFilters(), createTable(paymentsModel, paymentsSorter),
                "Payment dates are recorded by the billing system."));
        tabs.addTab("Consultations", createDataTab(
                createMetrics(
                        new String[]{"Consultations", "Completed"},
                        new JLabel[]{consultationCount, completedConsultationCount}),
                createConsultationFilters(), createTable(consultationsModel, consultationsSorter),
                "Consultation records do not currently store visit dates; all records are shown."));
        if (includeInventory) {
            tabs.addTab("Inventory", createDataTab(
                    createMetrics(
                            new String[]{"Low-stock items", "Current stock value"},
                            new JLabel[]{lowStockCount, inventoryValue}),
                    createInventoryFilters(), createTable(inventoryModel, inventorySorter),
                    "Stock value uses current quantity multiplied by medication unit price."));
        }
        return tabs;
    }

    private JPanel createAppointmentFilters() {
        JPanel filters = createFilterBar();
        filters.add(new JLabel("Search"));
        filters.add(appointmentSearch);
        filters.add(new JLabel("Status"));
        filters.add(appointmentStatusFilter);
        return filters;
    }

    private JPanel createInvoiceFilters() {
        JPanel filters = createFilterBar();
        filters.add(new JLabel("Search"));
        filters.add(invoiceSearch);
        filters.add(new JLabel("Status"));
        filters.add(invoiceStatusFilter);
        return filters;
    }

    private JPanel createPaymentFilters() {
        JPanel filters = createFilterBar();
        filters.add(new JLabel("Search"));
        filters.add(paymentSearch);
        filters.add(paymentsForSelectedDate);
        return filters;
    }

    private JPanel createConsultationFilters() {
        JPanel filters = createFilterBar();
        filters.add(new JLabel("Search"));
        filters.add(consultationSearch);
        filters.add(new JLabel("Status"));
        filters.add(consultationStatusFilter);
        return filters;
    }

    private JPanel createInventoryFilters() {
        JPanel filters = createFilterBar();
        filters.add(new JLabel("Search"));
        filters.add(inventorySearch);
        filters.add(inventoryStatusFilter);
        return filters;
    }

    private JPanel createDataTab(JPanel metrics, JPanel filters, JTable table, String note) {
        JPanel tab = new JPanel(new BorderLayout(8, 8));
        tab.setBackground(new Color(244, 247, 250));
        tab.setBorder(BorderFactory.createEmptyBorder(10, 2, 2, 2));
        tab.add(metrics, BorderLayout.NORTH);

        JPanel tableArea = new JPanel(new BorderLayout(0, 8));
        tableArea.setBackground(Color.WHITE);
        tableArea.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 230, 237)),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        tableArea.add(filters, BorderLayout.NORTH);
        tableArea.add(new JScrollPane(table), BorderLayout.CENTER);
        JLabel noteLabel = new JLabel(note);
        noteLabel.setForeground(new Color(115, 134, 151));
        tableArea.add(noteLabel, BorderLayout.SOUTH);
        tab.add(tableArea, BorderLayout.CENTER);
        return tab;
    }

    private JPanel createMetrics(String[] titles, JLabel[] values) {
        JPanel metrics = new JPanel(new GridLayout(1, titles.length, 10, 0));
        metrics.setOpaque(false);
        for (int index = 0; index < titles.length; index++) {
            metrics.add(createMetric(titles[index], values[index]));
        }
        return metrics;
    }

    private JPanel createMetric(String title, JLabel value) {
        JPanel card = new JPanel(new BorderLayout(4, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 230, 237)),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        JLabel heading = new JLabel(title.toUpperCase(Locale.ROOT));
        heading.setForeground(new Color(110, 132, 150));
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 10f));
        value.setForeground(new Color(33, 75, 110));
        value.setFont(value.getFont().deriveFont(Font.BOLD, 20f));
        card.add(heading, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private JPanel createFilterBar() {
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        filters.setBackground(Color.WHITE);
        return filters;
    }

    private JTable createTable(DefaultTableModel model,
            TableRowSorter<DefaultTableModel> sorter) {
        JTable table = new JTable(model);
        table.setRowSorter(sorter);
        table.setRowHeight(27);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.setDefaultRenderer(BigDecimal.class, new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object value) {
                setHorizontalAlignment(SwingConstants.RIGHT);
                setText(value == null ? "" : ((BigDecimal) value)
                        .setScale(2, RoundingMode.HALF_UP).toPlainString());
            }
        });
        return table;
    }

    private void refreshAppointments(LocalDate selectedDate) {
        List<Appointment> matches = hospitalFacade.getAppointments().stream()
                .filter(appointment -> appointment.getSlot().toLocalDate().equals(selectedDate))
                .sorted(java.util.Comparator.comparing(Appointment::getSlot))
                .toList();
        appointmentsModel.setRowCount(0);
        for (Appointment appointment : matches) {
            appointmentsModel.addRow(new Object[]{
                appointment.getSlot().format(TIME_FORMAT),
                appointment.getPatient().getName(),
                appointment.getDoctor().getFullName(),
                appointmentStatus(appointment)
            });
        }
        appointmentCount.setText(Integer.toString(matches.size()));
        cancellationCount.setText(Long.toString(matches.stream()
                .filter(appointment -> appointment.getState() instanceof CancelledState)
                .count()));

        String selectedStatus = (String) appointmentStatusFilter.getSelectedItem();
        appointmentStatusFilter.removeAllItems();
        appointmentStatusFilter.addItem("All statuses");
        matches.stream()
                .map(ReportsPanel::appointmentStatus)
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .forEach(appointmentStatusFilter::addItem);
        restoreSelection(appointmentStatusFilter, selectedStatus, "All statuses");
        applyFilters(appointmentsSorter, appointmentSearch, appointmentStatusFilter, 3,
                "All statuses");
    }

    private void refreshInvoices() {
        List<Invoice> invoices = hospitalFacade.getInvoices();
        invoicesModel.setRowCount(0);
        BigDecimal outstanding = BigDecimal.ZERO;
        BigDecimal collected = BigDecimal.ZERO;
        for (Invoice invoice : invoices) {
            outstanding = outstanding.add(BigDecimal.valueOf(invoice.remaining()));
            collected = collected.add(BigDecimal.valueOf(invoice.getPaidAmount()));
            invoicesModel.addRow(new Object[]{
                invoice.getInvoiceNo(),
                invoice.getPatient().getName(),
                moneyValue(invoice.total()),
                moneyValue(invoice.getPaidAmount()),
                moneyValue(invoice.remaining()),
                invoiceStatus(invoice.getStatus())
            });
        }
        invoiceCount.setText(Integer.toString(invoices.size()));
        outstandingBalance.setText(formatAmount(outstanding));
        collectedTotal.setText(formatAmount(collected));
        applyFilters(invoicesSorter, invoiceSearch, invoiceStatusFilter, 5, "All statuses");
    }

    private void refreshPayments(LocalDate selectedDate) {
        paymentsModel.setRowCount(0);
        List<PaymentRecord> records = new ArrayList<>();
        for (Invoice invoice : hospitalFacade.getInvoices()) {
            for (Payment payment : invoice.getPayments()) {
                if (!paymentsForSelectedDate.isSelected()
                        || payment.getDate().equals(selectedDate)) {
                    records.add(new PaymentRecord(payment, invoice));
                }
            }
        }
        records.sort(java.util.Comparator.comparing(
                (PaymentRecord record) -> record.payment().getDate()).reversed());
        BigDecimal total = BigDecimal.ZERO;
        for (PaymentRecord record : records) {
            Payment payment = record.payment();
            Invoice invoice = record.invoice();
            total = total.add(BigDecimal.valueOf(payment.getAmount()));
            paymentsModel.addRow(new Object[]{
                payment.getDate(),
                invoice.getInvoiceNo(),
                invoice.getPatient().getName(),
                moneyValue(payment.getAmount()),
                payment.getMethod().toString()
            });
        }
        paymentCount.setText(Integer.toString(records.size()));
        paymentTotal.setText(formatAmount(total));
        applyFilters(paymentsSorter, paymentSearch, null, -1, null);
    }

    private void refreshConsultations() {
        List<Consultation> consultations = hospitalFacade.getConsultations();
        consultationsModel.setRowCount(0);
        long completed = 0;
        for (Consultation consultation : consultations) {
            String status = consultation.isCompleted() ? "Completed" : "In progress";
            if (consultation.isCompleted()) {
                completed++;
            }
            consultationsModel.addRow(new Object[]{
                consultation.getConsultationId(),
                consultation.getPatient().getName(),
                consultation.getDoctor().getFullName(),
                status
            });
        }
        consultationCount.setText(Integer.toString(consultations.size()));
        completedConsultationCount.setText(Long.toString(completed));
        applyFilters(consultationsSorter, consultationSearch,
                consultationStatusFilter, 3, "All statuses");
    }

    private void refreshInventory() {
        List<Medication> medications = hospitalFacade.getPharmacyService().getMedications();
        inventoryModel.setRowCount(0);
        long lowStock = 0;
        BigDecimal value = BigDecimal.ZERO;
        for (Medication medication : medications) {
            boolean isLowStock = medication.isLowStock();
            if (isLowStock) {
                lowStock++;
            }
            BigDecimal medicationValue = BigDecimal.valueOf(medication.getUnitPrice())
                    .multiply(BigDecimal.valueOf(medication.getStock()));
            value = value.add(medicationValue);
            inventoryModel.addRow(new Object[]{
                medication.getName(),
                medication.getStock(),
                medication.getReorderLevel(),
                medicationValue,
                isLowStock ? "Low stock" : "In stock"
            });
        }
        lowStockCount.setText(Long.toString(lowStock));
        inventoryValue.setText(formatAmount(value));
        applyFilters(inventorySorter, inventorySearch,
                inventoryStatusFilter, 4, "All inventory");
    }

    private void applyFilters(TableRowSorter<DefaultTableModel> sorter,
            JTextField search, JComboBox<String> statusFilter, int statusColumn,
            String allStatusesLabel) {
        List<javax.swing.RowFilter<Object, Object>> filters = new ArrayList<>();
        String query = search.getText().trim();
        if (!query.isEmpty()) {
            filters.add(javax.swing.RowFilter.regexFilter(
                    "(?i)" + Pattern.quote(query)));
        }
        if (statusFilter != null) {
            String selectedStatus = (String) statusFilter.getSelectedItem();
            if (selectedStatus != null && !selectedStatus.equals(allStatusesLabel)) {
                filters.add(javax.swing.RowFilter.regexFilter(
                        "(?i)^" + Pattern.quote(selectedStatus) + "$", statusColumn));
            }
        }
        sorter.setRowFilter(filters.isEmpty()
                ? null : javax.swing.RowFilter.andFilter(filters));
    }

    private LocalDate selectedDate() {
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

    private static String invoiceStatus(InvoiceStatus status) {
        switch (status) {
            case PARTIALLY_PAID:
                return "Partially paid";
            case PAID:
                return "Paid";
            case UNPAID:
            default:
                return "Unpaid";
        }
    }

    private static String formatAmount(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static BigDecimal moneyValue(double amount) {
        return BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP);
    }

    private static void restoreSelection(JComboBox<String> comboBox, String selection,
            String defaultSelection) {
        if (selection != null) {
            for (int index = 0; index < comboBox.getItemCount(); index++) {
                if (comboBox.getItemAt(index).equals(selection)) {
                    comboBox.setSelectedItem(selection);
                    return;
                }
            }
        }
        comboBox.setSelectedItem(defaultSelection);
    }

    private static void listenForSearch(JTextField field, Runnable onChange) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                onChange.run();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                onChange.run();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                onChange.run();
            }
        });
    }

    private static DefaultTableModel createModel(Class<?>[] columnTypes, String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return columnTypes[columnIndex];
            }
        };
    }

    private record PaymentRecord(Payment payment, Invoice invoice) {
    }
}
