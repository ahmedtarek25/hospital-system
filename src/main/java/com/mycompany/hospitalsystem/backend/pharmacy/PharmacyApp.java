package com.mycompany.hospitalsystem.backend.pharmacy;

import javax.swing.SwingUtilities;

public class PharmacyApp {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            PharmacyFrame frame = new PharmacyFrame();
            frame.setVisible(true);
        });
    }}