/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package com.mycompany.hospitalsystem;

import java.nio.file.Path;
import javax.swing.SwingUtilities;

import com.mycompany.hospitalsystem.backend.hospitalFacade.HospitalFacade;
import com.mycompany.hospitalsystem.gui.LoginFrame;

/**
 *
 * @author LOQ
 */
public class HospitalSystem {

    public static void main(String[] args) {
        HospitalFacade hospitalFacade = HospitalBootstrap.initialize(Path.of("hospital-data"));
        SwingUtilities.invokeLater(() -> new LoginFrame(hospitalFacade).setVisible(true));
    }
}
