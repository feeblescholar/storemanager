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
            catch (AccountDatabaseCommand.AuthenticationException e) {
                JOptionPane.showMessageDialog(null, e.getMessage(), "Login", JOptionPane.ERROR_MESSAGE);
                passField.setText("");
            }
        });

        orchestrator.exitOnCloseWithSave(this);
        this.getRootPane().setDefaultButton(loginButton);
        add(jPanel);
    }
}
