package com.feeblescholar.storemanager.ui;

import com.feeblescholar.storemanager.accountdb.AccountDatabaseCommand;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.GridLayout;
import java.io.IOException;

public class FirstTimeSetupWindow extends JFrame {
    public FirstTimeSetupWindow(Orchestrator orchestrator) {
        super("First time setup: Create new account");
        AccountDatabaseCommand accountDatabaseCommand = orchestrator.getAccountDatabaseCommand();

        this.setSize(600, 200);
        this.setLocationRelativeTo(null);
        this.setResizable(false);
        JPanel jPanel = new JPanel(new GridLayout(3, 2, 10, 10));
        JLabel loginLabel = new JLabel("Username");
        JLabel passLabel = new JLabel("Password");
        JTextField loginField = new JTextField();
        JPasswordField passField = new JPasswordField();
        JButton loginButton = new JButton("Log in");

        jPanel.add(loginLabel);
        jPanel.add(loginField);
        jPanel.add(passLabel);
        jPanel.add(passField);
        jPanel.add(loginButton);
        jPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        loginButton.setName("Create new account");
        loginButton.addActionListener(event -> {
            String str = new String(passField.getPassword());
            String dialogueTitle = "Credentials manager";
            if (Orchestrator.containsReservedCharacters(str)) {
                JOptionPane.showMessageDialog(null, "The password cannot contain the following: # | :", dialogueTitle,
                        JOptionPane.ERROR_MESSAGE);
            }
            else {
                accountDatabaseCommand.createFirstOwner(loginField.getText(), str);
                try {
                    orchestrator.save();
                }
                catch (IOException e) {
                    JOptionPane.showMessageDialog(null, "[FATAL] " + e.getMessage(), dialogueTitle,
                            JOptionPane.ERROR_MESSAGE);
                    System.exit(1);
                }
                JOptionPane.showMessageDialog(null, "Account creation is successful", dialogueTitle,
                        JOptionPane.INFORMATION_MESSAGE);
                this.dispose();
                new LoginWindow(orchestrator).setVisible(true);
            }
        });

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        this.getRootPane().setDefaultButton(loginButton);
        add(jPanel);
    }
}
