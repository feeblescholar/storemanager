package com.feeblescholar.ui;

import com.feeblescholar.db.entities.StoreDTO;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public class MainWindow extends JFrame {
    public MainWindow(Orchestrator orchestrator) {
        super("StoreManager");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        JScrollPane jScrollPane = new JScrollPane(new JTable(new GenericTableModel<>(StoreDTO.class, orchestrator.getDatabaseCommand().listStores(), List.of("ID", "Name", "Address"))));
        add(jScrollPane, BorderLayout.CENTER);
        setSize(600, 200);
    }

    public static void main(String[] args) {
        Orchestrator orchestrator = new Orchestrator();
        Path currentPath = Path.of("").resolve("data");
        SwingUtilities.invokeLater(() -> {
            if (orchestrator.requiresFirstTimeSetup()) {
                JOptionPane.showMessageDialog(null, "The account database seems to be empty. A first time setup is required", "StoreManager", JOptionPane.INFORMATION_MESSAGE);
                new FirstTimeSetupWindow(orchestrator).setVisible(true);
            }
            else {
                try {
                    orchestrator.getAccountDatabaseCommand().load(currentPath.toFile());
                    orchestrator.getDatabaseCommand().load(currentPath.toFile()); /* we temporarily load here */
                }
                catch (IOException ioException) {
                    System.exit(1);
                }
                new LoginWindow(orchestrator).setVisible(true);
            }
        });
    }
}
