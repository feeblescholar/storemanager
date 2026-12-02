package com.feeblescholar.storemanager.ui;

import com.feeblescholar.storemanager.accountdb.AccountDatabaseCommand;
import com.feeblescholar.storemanager.accountdb.AccountRules;
import com.feeblescholar.storemanager.accountdb.entities.AccountDTO;
import com.feeblescholar.storemanager.accountdb.entities.Role;
import com.feeblescholar.storemanager.accountdb.entities.RoleDTO;
import com.feeblescholar.storemanager.db.DatabaseCommand;
import com.feeblescholar.storemanager.db.entities.EmployeeDTO;
import com.feeblescholar.storemanager.db.entities.InventoryRelationDTO;
import com.feeblescholar.storemanager.db.entities.ProductDTO;
import com.feeblescholar.storemanager.db.entities.StoreDTO;
import com.feeblescholar.storemanager.db.entities.StoreGrossProfitDTO;

import javax.swing.Box;
import javax.swing.DefaultCellEditor;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumnModel;
import javax.swing.table.TableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.Desktop;
import java.awt.GridLayout;
import java.awt.desktop.QuitStrategy;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public class MainWindow extends JFrame {
    private static final List<String> STORE_COLUMNS = List.of("ID", "Name", "Address");
    private static final List<String> EMPLOYEE_COLUMNS = List.of("ID", "Name", "Position", "Salary", "Tax exemption",
            "Exemption name", "Date joined", "Date terminated");
    private static final List<String> PRODUCT_COLUMNS = List.of("ID", "Name", "Description", "Manufacturer", "Supplier",
            "Purchase price", "Selling price");
    private static final List<String> ACCOUNT_COLUMNS = List.of("ID", "Username", "Password", "Locked", "Role");
    private static final List<String> INVENTORY_COLUMNS = List.of("ID", "Store ID", "Product", "On display", "Stock",
            "Sold", "Last shipment", "Next shipment", "Shipment amount");
    private static final int PASSWORD_COLUMN = 2;
    private static final int SALARY_COLUMN = 3;
    private static final int ACCOUNT_ROLE_COLUMN = 4;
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

    private static final String STORE = "store";
    private static final String STORE_MANAGER = "StoreManager";
    private static final String CHANGE_PASSWORD = "Change password";

    public MainWindow(Orchestrator orchestrator) {
        super(STORE_MANAGER);
        this.orchestrator = orchestrator;
        this.db = orchestrator.getDatabaseCommand();
        this.accountDb = orchestrator.getAccountDatabaseCommand();
        orchestrator.exitOnCloseWithSave(this);

        // The model rejects invalid edits by throwing, which is shown here instead of being lost on the EDT
        table = new JTable() {
            @Override
            public void setValueAt(Object aValue, int row, int column) {
                // Empty strings would be read back as null, and the reserved characters would break the DSL
                if (aValue instanceof String text
                        && (text.isBlank() || Orchestrator.containsReservedCharacters(text))) {
                    JOptionPane.showMessageDialog(MainWindow.this,
                            "Fields cannot be empty or contain the following: # | :", "Edit",
                            JOptionPane.ERROR_MESSAGE);
                    return;
                }
                try {
                    super.setValueAt(aValue, row, column);
                }
                catch (RuntimeException e) {
                    JOptionPane.showMessageDialog(MainWindow.this, e.getMessage(), "Edit", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        table.setDefaultEditor(LocalDate.class, new LocalDateCellEditor());
        table.setFillsViewportHeight(true); // so an empty table can be right-clicked too
        table.addMouseListener(createPopupListener());
        add(new JScrollPane(table), BorderLayout.CENTER);

        setJMenuBar(createMenuBar());
        for (Role.View view : Role.View.values()) {
            if (orchestrator.accessTo(view) != Role.Access.NONE && !isStoreSpecific(view)) {
                showView(view);
                break;
            }
        }
        setSize(1000, 600);
        setLocationRelativeTo(null);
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
        JMenu accountMenu = new JMenu(accountDb.getCurrentAccount().username());
        JMenuItem changePasswordItem = new JMenuItem(CHANGE_PASSWORD);
        changePasswordItem.addActionListener(e -> changePassword());
        JMenuItem logoutItem = new JMenuItem("Logout");
        logoutItem.addActionListener(e -> logout());
        accountMenu.add(changePasswordItem);
        accountMenu.add(logoutItem);
        // Opens towards the left, as it is on the right edge and would stick out of the window otherwise
        accountMenu.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        menuBar.add(accountMenu);

        return menuBar;
    }

    /**
     * Shows the add/remove menu on right click. The row under the cursor is selected first, as Swing only selects
     * on left click. The popup trigger is checked on both press and release, as it differs between platforms.
     */
    private MouseAdapter createPopupListener() {
        JPopupMenu popup = new JPopupMenu();
        JMenuItem addItem = new JMenuItem();
        JMenuItem removeItem = new JMenuItem();
        addItem.addActionListener(e -> runAction(this::addRow));
        removeItem.addActionListener(e -> runAction(this::removeSelectedRows));
        popup.add(addItem);
        popup.add(removeItem);
        // Roles have no view of their own, they are managed from the accounts view
        JSeparator roleSeparator = new JSeparator();
        JMenuItem addRoleItem = new JMenuItem("Add role");
        JMenuItem removeRoleItem = new JMenuItem("Remove role");
        addRoleItem.addActionListener(e -> runAction(this::addRole));
        removeRoleItem.addActionListener(e -> runAction(this::removeRole));
        popup.add(roleSeparator);
        popup.add(addRoleItem);
        popup.add(removeRoleItem);
        JSeparator storeSeparator = new JSeparator();
        JMenuItem assignItem = new JMenuItem("Assign to store");
        JMenuItem unassignItem = new JMenuItem("Unassign from store");
        assignItem.addActionListener(e -> runAction(this::assignToStore));
        unassignItem.addActionListener(e -> runAction(this::unassignFromStore));
        popup.add(storeSeparator);
        popup.add(assignItem);
        popup.add(unassignItem);

        return new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                showPopup(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                showPopup(e);
            }

            private void showPopup(MouseEvent e) {
                if (!e.isPopupTrigger() || currentView == null) {
                    return;
                }
                int row = table.rowAtPoint(e.getPoint());
                if (row != -1 && !table.isRowSelected(row)) {
                    table.setRowSelectionInterval(row, row);
                }
                boolean writable = orchestrator.accessTo(currentView) == Role.Access.WRITE;
                boolean linkView = isStoreSpecific(currentView);
                boolean accountsView = currentView == Role.View.ACCOUNTS;
                String addText = "Add";
                String removeText = "Remove";
                if (linkView) {
                    addText = "Add to store";
                    removeText = "Remove from store";
                }
                else if (accountsView) {
                    addText = "Add account";
                    removeText = "Remove account";
                }
                addItem.setText(addText);
                removeItem.setText(removeText);
                addItem.setEnabled(writable);
                removeItem.setEnabled(writable && table.getSelectedRowCount() > 0);
                roleSeparator.setVisible(accountsView);
                addRoleItem.setVisible(accountsView);
                removeRoleItem.setVisible(accountsView);
                addRoleItem.setEnabled(writable);
                removeRoleItem.setEnabled(writable);
                storeSeparator.setVisible(accountsView);
                assignItem.setVisible(accountsView);
                unassignItem.setVisible(accountsView);
                assignItem.setEnabled(writable && table.getSelectedRowCount() == 1);
                unassignItem.setEnabled(writable && table.getSelectedRowCount() == 1);
                popup.show(table, e.getX(), e.getY());
            }
        };
    }

    /**
     * Runs a database operation, showing its error instead of losing it on the EDT, then refreshes the view.
     */
    private void runAction(Runnable action) {
        try {
            action.run();
        }
        catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
        refreshView();
    }

    /**
     * New stores, employees and products are added with placeholder values, which can be edited in the table.
     */
    private void addRow() {
        switch (currentView) {
            case STORES -> db.addStore(new StoreDTO(null, "New store", "-"));
            case EMPLOYEES -> db.addEmployee(new EmployeeDTO(null, "New employee", "-", 0, false, null,
                    LocalDate.now(ZoneId.of("Europe/Budapest")), null));
            case PRODUCTS -> db.addProduct(new ProductDTO(null, "New product", "-", "-", "-", 0, 0));
            case ACCOUNTS -> addAccount();
            case STORE_EMPLOYEES -> {
                List<String> assigned = db.listStoreEmployees(currentStore).stream().map(EmployeeDTO::id).toList();
                List<EmployeeDTO> candidates = db.listEmployees().stream()
                        .filter(e -> !assigned.contains(e.id())).toList();
                EmployeeDTO employee = choose(candidates, EmployeeDTO::name, "employee");
                if (employee != null) {
                    db.linkEmployeeToStore(currentStore, employee);
                }
            }
            case STORE_INVENTORY, STORE_PRODUCTS -> {
                List<String> inStore = db.listStoreProducts(currentStore).stream().map(ProductDTO::id).toList();
                List<ProductDTO> candidates = db.listProducts().stream()
                        .filter(p -> !inStore.contains(p.id())).toList();
                ProductDTO product = choose(candidates, ProductDTO::name, "product");
                if (product != null) {
                    db.addProductToStore(currentStore, product);
                }
            }
        }
    }

    private void addAccount() {
        List<RoleDTO> roles = accountDb.listRoles();
        JTextField usernameField = new JTextField();
        JPasswordField passwordField = new JPasswordField();
        JComboBox<String> roleBox = new JComboBox<>(roles.stream().map(RoleDTO::name).toArray(String[]::new));
        JPanel panel = new JPanel(new GridLayout(3, 2, 10, 10));
        panel.add(new JLabel("Username"));
        panel.add(usernameField);
        panel.add(new JLabel("Password"));
        panel.add(passwordField);
        panel.add(new JLabel("Role"));
        panel.add(roleBox);
        if (JOptionPane.showConfirmDialog(this, panel, "Add account", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }

        String username = usernameField.getText().strip();
        String password = new String(passwordField.getPassword());
        if (username.isEmpty() || password.isEmpty()) {
            throw new IllegalArgumentException("The username and the password cannot be empty.");
        }
        if (Orchestrator.containsReservedCharacters(username) || Orchestrator.containsReservedCharacters(password)) {
            throw new IllegalArgumentException("The username and the password cannot contain the following: # | :");
        }
        accountDb.addAccount(new AccountDTO(null, username, password, false,
                roles.get(roleBox.getSelectedIndex()).id()));
    }

    /**
     * Only employee roles can be added, and they cannot access the accounts view, so that permission is fixed.
     */
    private void addRole() {
        JTextField nameField = new JTextField();
        Map<Role.View, JComboBox<Role.Access>> permissionBoxes = new EnumMap<>(Role.View.class);
        JPanel panel = new JPanel(new GridLayout(Role.View.values().length + 1, 2, 10, 10));
        panel.add(new JLabel("Name"));
        panel.add(nameField);
        for (Role.View view : Role.View.values()) {
            JComboBox<Role.Access> box = new JComboBox<>(Role.Access.values());
            box.setEnabled(view != Role.View.ACCOUNTS);
            permissionBoxes.put(view, box);
            panel.add(new JLabel(VIEW_NAMES.get(view)));
            panel.add(box);
        }
        if (JOptionPane.showConfirmDialog(this, panel, "Add role", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }

        String name = nameField.getText().strip();
        if (name.isEmpty() || Orchestrator.containsReservedCharacters(name)) {
            throw new IllegalArgumentException("The role name cannot be empty or contain the following: # | :");
        }
        Map<Role.View, Role.Access> permissions = new EnumMap<>(Role.View.class);
        permissionBoxes.forEach((view, box) -> permissions.put(view, (Role.Access) box.getSelectedItem()));
        accountDb.addRole(new RoleDTO(null, name, Role.Level.EMPLOYEE, permissions));
    }

    /**
     * Only the custom (employee) roles are offered, as the built-in ones cannot be removed.
     */
    private void removeRole() {
        List<RoleDTO> customRoles = accountDb.listRoles().stream().filter(role -> role.level() == Role.Level.EMPLOYEE)
                .toList();
        RoleDTO role = choose(customRoles, RoleDTO::name, "role");
        if (role != null && JOptionPane.showConfirmDialog(this, "Remove the role " + role.name() + "?", "Remove role",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            accountDb.removeRole(role);
        }
    }

    private AccountDTO selectedAccount() {
        GenericTableModel<?> model = (GenericTableModel<?>) table.getModel();
        return (AccountDTO) model.getRow(table.convertRowIndexToModel(table.getSelectedRow()));
    }



    /**
     * Only the accessible stores are offered, as managers can only assign to their own stores.
     */
    private void assignToStore() {
        AccountDTO account = selectedAccount();
        List<String> assigned = accountDb.listAccountStores(account);
        List<StoreDTO> candidates = orchestrator.listAccessibleStores().stream()
                .filter(s -> !assigned.contains(s.id())).toList();
        StoreDTO store = choose(candidates, StoreDTO::name, STORE);
        if (store != null) {
            accountDb.assignAccountToStore(store, account);
        }
    }

    private void unassignFromStore() {
        AccountDTO account = selectedAccount();
        List<String> assigned = accountDb.listAccountStores(account);
        List<StoreDTO> candidates = orchestrator.listAccessibleStores().stream()
                .filter(s -> assigned.contains(s.id())).toList();
        StoreDTO store = choose(candidates, StoreDTO::name, STORE);
        if (store != null) {
            accountDb.unassignAccountFromStore(store, account);
        }
    }

    /**
     * Removes the selected rows, or only unlinks them from the current store in the store-specific views.
     */
    private void removeSelectedRows() {
        GenericTableModel<?> model = (GenericTableModel<?>) table.getModel();
        List<? extends Record> selected = Arrays.stream(table.getSelectedRows())
                .map(table::convertRowIndexToModel).mapToObj(model::getRow).toList();
        if (selected.isEmpty() || JOptionPane.showConfirmDialog(this, "Remove " + selected.size() + " item(s)?",
                "Remove", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }

        for (Record row : selected) {
            switch (currentView) {
                case STORES -> {
                    accountDb.unassignAllFromStore((StoreDTO) row);
                    db.removeStore((StoreDTO) row);
                }
                case EMPLOYEES -> db.removeEmployee((EmployeeDTO) row);
                case PRODUCTS -> db.removeProduct((ProductDTO) row);
                case ACCOUNTS -> accountDb.removeAccount((AccountDTO) row);
                case STORE_EMPLOYEES -> db.unlinkEmployeeFromStore(currentStore, (EmployeeDTO) row);
                case STORE_PRODUCTS -> db.removeProductFromStore(currentStore, (ProductDTO) row);
                case STORE_INVENTORY -> {
                    String productID = ((InventoryRelationDTO) row).uuid2();
                    ProductDTO product = db.listProducts().stream().filter(p -> p.id().equals(productID)).findFirst()
                            .orElseThrow();
                    db.removeProductFromStore(currentStore, product);
                }
            }
        }
    }

    /**
     * Asks for one of the given options by name.
     * @return The chosen option, or null if there is none or the dialog was cancelled.
     */
    private <T> T choose(List<T> options, Function<T, String> nameOf, String what) {
        if (options.isEmpty()) {
            JOptionPane.showMessageDialog(this, "There is no " + what + " to choose from.", "Choose " + what,
                    JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        String[] names = options.stream().map(nameOf).toArray(String[]::new);
        Object choice = JOptionPane.showInputDialog(this, "Choose a " + what + ":", "Choose " + what,
                JOptionPane.QUESTION_MESSAGE, null, names, names[0]);
        return choice == null ? null : options.get(List.of(names).indexOf(choice));
    }

    private static boolean isStoreSpecific(Role.View view) {
        return view == Role.View.STORE_EMPLOYEES || view == Role.View.STORE_INVENTORY
                || view == Role.View.STORE_PRODUCTS;
    }

    /**
     * Asks for a store from the ones the current account can access.
     * @return The chosen store, or null if there is none or the dialog was cancelled.
     */
    private StoreDTO chooseStore() {
        return choose(orchestrator.listAccessibleStores(), StoreDTO::name, STORE);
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
     * The store records with their gross profit as an extra, read-only last column (owners only). It is not part of
     * the record, so it is added here instead of in the generic model.
     */
    private TableModel createStoreModel() {
        Map<String, Double> grossProfits = db.listStoreGrossProfits().stream()
                .collect(Collectors.toMap(StoreGrossProfitDTO::storeID, StoreGrossProfitDTO::grossProfit));
        return new GenericTableModel<>(StoreDTO.class, db.listStores(), STORE_COLUMNS, editable("name", "address"),
                db::updateStore) {
            private final int grossProfitColumn = super.getColumnCount();

            @Override
            public int getColumnCount() {
                return grossProfitColumn + 1;
            }

            @Override
            public String getColumnName(int column) {
                return column == grossProfitColumn ? "Gross profit" : super.getColumnName(column);
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return columnIndex == grossProfitColumn ? Double.class : super.getColumnClass(columnIndex);
            }

            @Override
            public Object getValueAt(int rowIndex, int columnIndex) {
                // A store without an entry has no inventory, so its gross profit is 0
                return columnIndex == grossProfitColumn
                        ? grossProfits.getOrDefault(getRow(rowIndex).id(), 0.0)
                        : super.getValueAt(rowIndex, columnIndex);
            }

            @Override
            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return columnIndex != grossProfitColumn && super.isCellEditable(rowIndex, columnIndex);
            }
        };
    }

    /**
     * Rebuilds the table model of the current view from the databases.
     */
    private void refreshView() {
        if (currentView == null) {
            return;
        }
        String[] employeeFields = {"name", "position", "salary", "hasTaxExemption", "exemptionName", "dateJoined",
                "dateTerminated"};
        String[] productFields = {"name", "description", "manufacturer", "supplier", "purchasePrice", "sellingPrice"};
        TableModel model = switch (currentView) {
            // The gross profit is company-level financial data, so only owners see it
            case STORES -> orchestrator.isOwner() ? createStoreModel()
                    : new GenericTableModel<>(StoreDTO.class, db.listStores(), STORE_COLUMNS,
                    editable("name", "address"), db::updateStore);
            case EMPLOYEES -> new GenericTableModel<>(EmployeeDTO.class, db.listEmployees(), EMPLOYEE_COLUMNS,
                    editable(employeeFields), db::updateEmployee);
            case PRODUCTS -> new GenericTableModel<>(ProductDTO.class, db.listProducts(), PRODUCT_COLUMNS,
                    editable(productFields), db::updateProduct);
            case ACCOUNTS -> new GenericTableModel<>(AccountDTO.class, accountDb.listAccounts(), ACCOUNT_COLUMNS,
                    editable("locked", "roleID"), accountDb::updateAccount);
            case STORE_EMPLOYEES -> new GenericTableModel<>(EmployeeDTO.class, db.listStoreEmployees(currentStore),
                    EMPLOYEE_COLUMNS, editable(employeeFields), db::updateEmployee);
            case STORE_INVENTORY -> new GenericTableModel<>(InventoryRelationDTO.class,
                    db.listStoreInventory(currentStore), INVENTORY_COLUMNS,
                    editable("itemsOnDisplay", "stock", "itemsSold", "lastShipment", "nextShipment", "shipmentAmount"),
                    db::updateInventory);
            case STORE_PRODUCTS -> new GenericTableModel<>(ProductDTO.class, db.listStoreProducts(currentStore),
                    PRODUCT_COLUMNS, editable(productFields), db::updateProduct);
        };
        table.setModel(model);
        if (currentView == Role.View.ACCOUNTS) {
            // The role ID is rendered as its name and edited with a drop-down of the roles (the model keeps the ID)
            Map<String, String> roleNames = accountDb.listRoles().stream()
                    .collect(Collectors.toMap(RoleDTO::id, RoleDTO::name, (a, b) -> a, LinkedHashMap::new));
            TableColumnModel columns = table.getColumnModel();
            columns.getColumn(ACCOUNT_ROLE_COLUMN).setCellRenderer(new DefaultTableCellRenderer() {
                @Override
                protected void setValue(Object value) {
                    super.setValue(roleNames.get(value));
                }
            });
            JComboBox<String> roleBox = new JComboBox<>(roleNames.keySet().toArray(String[]::new));
            roleBox.setRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                              boolean isSelected, boolean cellHasFocus) {
                    return super.getListCellRendererComponent(list, roleNames.get(value), index, isSelected,
                            cellHasFocus);
                }
            });
            columns.getColumn(ACCOUNT_ROLE_COLUMN).setCellEditor(new DefaultCellEditor(roleBox));
            // Only hidden from the view, the model still has it, so edits keep the password
            columns.removeColumn(columns.getColumn(PASSWORD_COLUMN));
        }
        if ((currentView == Role.View.EMPLOYEES || currentView == Role.View.STORE_EMPLOYEES)
                && !orchestrator.isOwner()) {
            // Only owners see salaries. Like the password, it is only hidden from the view, so edits keep the salary
            table.removeColumn(table.getColumnModel().getColumn(SALARY_COLUMN));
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

    /**
     * The current password is asked again, so an unattended session cannot be taken over.
     */
    private void changePassword() {
        JPasswordField currentField = new JPasswordField();
        JPasswordField newField = new JPasswordField();
        JPasswordField confirmField = new JPasswordField();
        JPanel panel = new JPanel(new GridLayout(3, 2, 10, 10));
        panel.add(new JLabel("Current password"));
        panel.add(currentField);
        panel.add(new JLabel("New password"));
        panel.add(newField);
        panel.add(new JLabel("Confirm new password"));
        panel.add(confirmField);
        if (JOptionPane.showConfirmDialog(this, panel, CHANGE_PASSWORD, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }

        AccountDTO account = accountDb.getCurrentAccount();
        String newPassword = new String(newField.getPassword());
        String error = null;
        if (!account.password().equals(new String(currentField.getPassword()))) {
            error = "The current password is incorrect.";
        }
        else if (newPassword.isEmpty() || Orchestrator.containsReservedCharacters(newPassword)) {
            error = "The new password cannot be empty or contain the following: # | :";
        }
        else if (!newPassword.equals(new String(confirmField.getPassword()))) {
            error = "The new passwords do not match.";
        }
        if (error != null) {
            JOptionPane.showMessageDialog(this, error, CHANGE_PASSWORD, JOptionPane.ERROR_MESSAGE);
            return;
        }
        runAction(() -> {
            accountDb.updateAccount(new AccountDTO(account.id(), account.username(), newPassword, account.locked(),
                    account.roleID()));
            JOptionPane.showMessageDialog(this, "Password changed.", CHANGE_PASSWORD, JOptionPane.INFORMATION_MESSAGE);
        });
    }

    private void logout() {
        accountDb.logout();
        dispose();
        new LoginWindow(orchestrator).setVisible(true);
    }

    public static void main(String[] args) {
        Orchestrator orchestrator = new Orchestrator();
        // On macOS, Cmd+Q exits without closing the windows, which would skip the save on close
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.APP_QUIT_STRATEGY)) {
            Desktop.getDesktop().setQuitStrategy(QuitStrategy.CLOSE_ALL_WINDOWS);
        }
        SwingUtilities.invokeLater(() -> {
            if (orchestrator.requiresFirstTimeSetup()) {
                JOptionPane.showMessageDialog(null,
                        "The account database seems to be empty. A first time setup is required", STORE_MANAGER,
                        JOptionPane.INFORMATION_MESSAGE);
                new FirstTimeSetupWindow(orchestrator).setVisible(true);
            }
            else {
                // Both are fatal, as the data files are assumed to be only written by the application
                try {
                    orchestrator.loadAll();
                }
                catch (NoSuchFileException e) {
                    JOptionPane.showMessageDialog(null, "Cannot load the database: Missing file: " + e.getMessage(),
                            STORE_MANAGER, JOptionPane.ERROR_MESSAGE);
                    System.exit(1);
                }
                catch (IOException | AccountRules.RuleViolationException e) {
                    JOptionPane.showMessageDialog(null, "Cannot load the database: " + e.getMessage(), STORE_MANAGER,
                            JOptionPane.ERROR_MESSAGE);
                    System.exit(1);
                }
                new LoginWindow(orchestrator).setVisible(true);
            }
        });
    }
}
