package com.feeblescholar.ui;

import com.feeblescholar.accountdb.AccountDatabaseCommand;
import com.feeblescholar.accountdb.AccountRules;
import com.feeblescholar.accountdb.entities.AccountDTO;
import com.feeblescholar.accountdb.entities.Role;
import com.feeblescholar.db.DatabaseCommand;
import com.feeblescholar.db.entities.*;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumnModel;
import javax.swing.table.TableModel;
import java.awt.*;
import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class MainWindow extends JFrame {
    private static final List<String> STORE_COLUMNS = List.of("ID", "Name", "Address");
    private static final List<String> EMPLOYEE_COLUMNS = List.of("ID", "Name", "Position", "Salary", "Tax exemption",
            "Exemption name", "Date joined", "Date terminated");
    private static final List<String> PRODUCT_COLUMNS = List.of("ID", "Name", "Description", "Manufacturer", "Supplier",
            "Purchase price", "Selling price");
    private static final List<String> ACCOUNT_COLUMNS = List.of("ID", "Username", "Password", "Locked", "Role ID");
    private static final List<String> INVENTORY_COLUMNS = List.of("ID", "Store ID", "Product", "On display", "Stock",
            "Sold", "Last shipment", "Next shipment", "Shipment amount");
    private static final int PASSWORD_COLUMN = 2;
    private static final int INVENTORY_STORE_COLUMN = 1;
    private static final int INVENTORY_PRODUCT_COLUMN = 2;

    private static final Map<Role.View, String> VIEW_NAMES = Map.of(
            Role.View.STORES, "Stores",
            Role.View.EMPLOYEES, "Employees",
            Role.View.PRODUCTS, "Products",
            Role.View.ACCOUNTS, "Accounts",
            Role.View.STORE_EMPLOYEES, "Store employees",
            Role.View.STORE_INVENTORY, "Store inventory",
            Role.View.STORE_PRODUCTS, "Store products");

    private final transient Orchestrator orchestrator;
    private final transient DatabaseCommand db;
    private final transient AccountDatabaseCommand accountDb;
    private final JTable table;
    private Role.View currentView;
    private transient StoreDTO currentStore;
    private static final String STORE_MANAGER = "StoreManager"; // this makes sonar happy

    public MainWindow(Orchestrator orchestrator) {
        super(STORE_MANAGER);
        this.orchestrator = orchestrator;
        this.db = orchestrator.getDatabaseCommand();
        this.accountDb = orchestrator.getAccountDatabaseCommand();
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        // The model rejects invalid edits by throwing, which is shown here instead of being lost on the EDT
        table = new JTable() {
            @Override
            public void setValueAt(Object aValue, int row, int column) {
                try {
                    super.setValueAt(aValue, row, column);
                }
                catch (RuntimeException e) {
                    JOptionPane.showMessageDialog(MainWindow.this, e.getMessage(), "Edit", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        table.setDefaultEditor(LocalDate.class, new LocalDateCellEditor());
        add(new JScrollPane(table), BorderLayout.CENTER);

        setJMenuBar(createMenuBar());
        for (Role.View view : Role.View.values()) {
            if (orchestrator.accessTo(view) != Role.Access.NONE && !isStoreSpecific(view)) {
                showView(view);
                break;
            }
        }
        setSize(1000, 600);
    }

    private JMenuBar createMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        JMenu fileMenu = new JMenu("File");
        JMenuItem saveItem = new JMenuItem("Save");
        saveItem.addActionListener(e -> save());
        JMenuItem loadItem = new JMenuItem("Load");
        loadItem.addActionListener(e -> load());
        fileMenu.add(saveItem);
        fileMenu.add(loadItem);
        fileMenu.setEnabled(orchestrator.isManagerOrOwner());
        menuBar.add(fileMenu);

        JMenu viewMenu = new JMenu("View");
        for (Role.View view : Role.View.values()) {
            JMenuItem viewItem = new JMenuItem(VIEW_NAMES.get(view));
            viewItem.setEnabled(orchestrator.accessTo(view) != Role.Access.NONE);
            viewItem.addActionListener(e -> showView(view));
            viewMenu.add(viewItem);
        }
        menuBar.add(viewMenu);

        menuBar.add(Box.createHorizontalGlue());
        JMenuItem logoutItem = new JMenuItem("Logout");
        logoutItem.setMaximumSize(logoutItem.getPreferredSize());
        logoutItem.addActionListener(e -> logout());
        menuBar.add(logoutItem);

        return menuBar;
    }

    private static boolean isStoreSpecific(Role.View view) {
        return view == Role.View.STORE_EMPLOYEES || view == Role.View.STORE_INVENTORY || view == Role.View.STORE_PRODUCTS;
    }

    /**
     * Asks for a store from the ones the current account can access.
     * @return The chosen store, or null if there is none or the dialog was cancelled.
     */
    private StoreDTO chooseStore() {
        List<StoreDTO> stores = orchestrator.listAccessibleStores();
        if (stores.isEmpty()) {
            JOptionPane.showMessageDialog(this, "You are not assigned to any store.", "Store", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        String[] names = stores.stream().map(StoreDTO::name).toArray(String[]::new);
        Object choice = JOptionPane.showInputDialog(this, "Choose a store:", "Store", JOptionPane.QUESTION_MESSAGE,
                null, names, names[0]);
        return choice == null ? null : stores.get(List.of(names).indexOf(choice));
    }

    private void showView(Role.View view) {
        StoreDTO store = null;
        if (isStoreSpecific(view)) {
            store = chooseStore();
            if (store == null) {
                return;
            }
        }
        currentView = view;
        currentStore = store;
        refreshView();
    }

    /**
     * @return The given components if the current account can write the current view, none otherwise.
     */
    private Set<String> editable(String... components) {
        return orchestrator.accessTo(currentView) == Role.Access.WRITE ? Set.of(components) : Set.of();
    }

    /**
     * Rebuilds the table model of the current view from the databases.
     */
    private void refreshView() {
        if (currentView == null) {
            return;
        }
        String[] employeeFields = {"name", "position", "salary", "hasTaxExemption", "exemptionName", "dateJoined", "dateTerminated"};
        String[] productFields = {"name", "description", "manufacturer", "supplier", "purchasePrice", "sellingPrice"};
        TableModel model = switch (currentView) {
            case STORES -> new GenericTableModel<>(StoreDTO.class, db.listStores(), STORE_COLUMNS,
                    editable("name", "address"), db::updateStore);
            case EMPLOYEES -> new GenericTableModel<>(EmployeeDTO.class, db.listEmployees(), EMPLOYEE_COLUMNS,
                    editable(employeeFields), db::updateEmployee);
            case PRODUCTS -> new GenericTableModel<>(ProductDTO.class, db.listProducts(), PRODUCT_COLUMNS,
                    editable(productFields), db::updateProduct);
            case ACCOUNTS -> new GenericTableModel<>(AccountDTO.class, accountDb.listAccounts(), ACCOUNT_COLUMNS,
                    editable("locked", "roleID"), accountDb::updateAccount);
            case STORE_EMPLOYEES -> new GenericTableModel<>(EmployeeDTO.class, db.listStoreEmployees(currentStore),
                    EMPLOYEE_COLUMNS, editable(employeeFields), db::updateEmployee);
            case STORE_INVENTORY -> new GenericTableModel<>(InventoryRelationDTO.class, db.listStoreInventory(currentStore),
                    INVENTORY_COLUMNS, editable("itemsOnDisplay", "stock", "itemsSold", "lastShipment", "nextShipment",
                    "shipmentAmount"), db::updateInventory);
            case STORE_PRODUCTS -> new GenericTableModel<>(ProductDTO.class, db.listStoreProducts(currentStore),
                    PRODUCT_COLUMNS, editable(productFields), db::updateProduct);
        };
        table.setModel(model);
        if (currentView == Role.View.ACCOUNTS) {
            // Only hidden from the view, the model still has it, so edits keep the password
            table.removeColumn(table.getColumnModel().getColumn(PASSWORD_COLUMN));
        }
        if (currentView == Role.View.STORE_INVENTORY) {
            // The store is already chosen, and the product ID is only rendered as its name (the model keeps the ID)
            Map<String, String> productNames = db.listProducts().stream()
                    .collect(Collectors.toMap(ProductDTO::id, ProductDTO::name));
            TableColumnModel columns = table.getColumnModel();
            columns.getColumn(INVENTORY_PRODUCT_COLUMN).setCellRenderer(new DefaultTableCellRenderer() {
                @Override
                protected void setValue(Object value) {
                    super.setValue(productNames.get(value));
                }
            });
            columns.removeColumn(columns.getColumn(INVENTORY_STORE_COLUMN));
        }
        String title = "StoreManager - " + VIEW_NAMES.get(currentView);
        setTitle(currentStore == null ? title : title + " (" + currentStore.name() + ")");
    }

    private void save() {
        try {
            orchestrator.save();
            JOptionPane.showMessageDialog(this, "Saved.", "Save", JOptionPane.INFORMATION_MESSAGE);
        }
        catch (IOException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Save", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void load() {
        try {
            orchestrator.reloadDatabase();
            refreshView();
        }
        catch (IOException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Load", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void logout() {
        accountDb.logout();
        dispose();
        new LoginWindow(orchestrator).setVisible(true);
    }

    public static void main(String[] args) {
        Orchestrator orchestrator = new Orchestrator();
        SwingUtilities.invokeLater(() -> {
            if (orchestrator.requiresFirstTimeSetup()) {
                JOptionPane.showMessageDialog(null, "The account database seems to be empty. A first time setup is required", STORE_MANAGER, JOptionPane.INFORMATION_MESSAGE);
                new FirstTimeSetupWindow(orchestrator).setVisible(true);
            }
            else {
                // Both are fatal, as the data files are assumed to be only written by the application
                try {
                    orchestrator.loadAll();
                }
                catch (NoSuchFileException e) {
                    JOptionPane.showMessageDialog(null, "Cannot load the database: Missing file: " + e.getMessage(), STORE_MANAGER, JOptionPane.ERROR_MESSAGE);
                    System.exit(1);
                }
                catch (IOException | AccountRules.RuleViolationException e) {
                    JOptionPane.showMessageDialog(null, "Cannot load the database: " + e.getMessage(), STORE_MANAGER, JOptionPane.ERROR_MESSAGE);
                    System.exit(1);
                }
                new LoginWindow(orchestrator).setVisible(true);
            }
        });
    }
}
