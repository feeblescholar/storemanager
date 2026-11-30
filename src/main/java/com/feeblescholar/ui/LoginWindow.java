package com.feeblescholar.ui;

import com.feeblescholar.accountdb.AccountDatabaseCommand;

import javax.swing.*;
import java.awt.*;

public class LoginWindow extends JFrame {
    public LoginWindow(Orchestrator orchestrator) {
        super("Welcome to StoreManager!");
        AccountDatabaseCommand accountDatabaseCommand = orchestrator.getAccountDatabaseCommand();

        this.setSize(600, 200);
        this.setLocationRelativeTo(null);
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

        loginButton.setName("Log in");
        loginButton.addActionListener(event -> {
            try {
                accountDatabaseCommand.login(loginField.getText(), new String(passField.getPassword()));
                if (accountDatabaseCommand.isLoggedIn()) {
                    this.dispose();
                    new MainWindow(orchestrator).setVisible(true);
                }
            }
            catch (AccountDatabaseCommand.AuthenticationException authenticationException) {
                JOptionPane.showMessageDialog(null, authenticationException.getMessage(), "Login", JOptionPane.ERROR_MESSAGE);
                passField.setText("");
            }
        });

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        this.getRootPane().setDefaultButton(loginButton);
        add(jPanel);
    }
}
