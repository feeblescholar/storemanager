package com.feeblescholar.ui;

import com.feeblescholar.accountdb.AccountDatabaseCommand;

import javax.swing.*;
import java.awt.*;

public class FirstTimeSetupWindow extends JFrame {
    public FirstTimeSetupWindow(Orchestrator orchestrator) {
        super("First time setup: Create new account");
        AccountDatabaseCommand accountDatabaseCommand = orchestrator.getAccountDatabaseCommand();

        this.setSize(600, 200);
        this.setResizable(false);
        JPanel jPanel = new JPanel(new GridLayout(3, 2, 10, 10));
        JLabel loginLabel = new JLabel("Username");
        JLabel passLabel = new JLabel("Password");
        JTextField loginField = new JTextField();
        JPasswordField passField = new JPasswordField();
        passField.setEchoChar('*');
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
            if (str.contains("#") || str.contains("|") || str.contains(":")) {
                JOptionPane.showMessageDialog(null, "The password cannot contain the following: # | :", "Credentials manager", JOptionPane.ERROR_MESSAGE);
            }
            else {
                accountDatabaseCommand.createFirstOwner(loginField.getText(), str);
                JOptionPane.showMessageDialog(null, "Account creation is successful", "Credentials manager", JOptionPane.INFORMATION_MESSAGE);
                this.dispose();
                new LoginWindow(orchestrator).setVisible(true);
            }
        });

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        this.getRootPane().setDefaultButton(loginButton);
        add(jPanel);
    }
}
