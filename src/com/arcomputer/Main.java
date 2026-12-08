package com.arcomputer;

import com.arcomputer.ar.MarkerGenerator;
import com.arcomputer.ar.OpenCVLoader;
import com.arcomputer.db.DatabaseManager;
import com.arcomputer.engine3d.HardwareObjExporter;
import com.arcomputer.ui.AppContext;
import com.arcomputer.ui.MainFrame;
import com.arcomputer.ui.Theme;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * Application entry point for AR Computer Explorer.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        Theme.applyGlobalLookAndFeel();

        try {
            DatabaseManager.initialize();
            HardwareObjExporter.ensureModelsExist();
            OpenCVLoader.ensureLoaded();
            MarkerGenerator.ensureMarkersGenerated();
        } catch (Exception ex) {
            ex.printStackTrace();
            SwingUtilities.invokeLater(() ->
                JOptionPane.showMessageDialog(null,
                    "Initialization warning: " + ex.getMessage(),
                    "AR Computer Explorer", JOptionPane.WARNING_MESSAGE));
        }

        SwingUtilities.invokeLater(() -> {
            AppContext ctx = new AppContext();
            MainFrame frame = new MainFrame(ctx);
            frame.setVisible(true);
        });
    }
}
