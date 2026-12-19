package com.mycompany.hospitalsystem.backend.pharmacy;

import javax.swing.JFrame;

import com.mycompany.hospitalsystem.gui.PharmacyPanel;

public class PharmacyFrame extends JFrame {

    public PharmacyFrame() {
        this(new PharmacyService());
    }

    public PharmacyFrame(PharmacyService service) {
        super("Hospital Pharmacy");
        if (service == null) {
            throw new IllegalArgumentException("Pharmacy service is required");
        }
        setSize(1100, 650);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setContentPane(new PharmacyPanel(service));
    }
}
