# StoreManager

A desktop (Swing) application for managing a chain of stores: stores, their employees, products and inventory, and
gross profit records. Access is controlled by user accounts and roles. Written as a homework submission for Basics of Programming 3 at BME (BMEVIIIAB00).

> **Archived:** this project is no longer maintained.

## Requirements

- JDK 21 or newer
- Maven 3.x

## Build, test, run

```sh
mvn test
mvn compile exec:java -Dexec.mainClass=com.feeblescholar.storemanager.ui.MainWindow
```

The entry point is `com.feeblescholar.storemanager.ui.MainWindow`, so it can also be run directly from an IDE.

On the first start, when `data/accounts.xml` does not exist, a first time setup window creates the owner account.
Afterwards the login window is shown.

## Data

All data is stored as XML files in the `data/` directory next to where the application is started (it is git-ignored).
Both databases are loaded at startup and saved when the main window is closed. The files are assumed to be written only
by the application, so they are not validated against hand edits.

## Views

Stores, all employees, all products, accounts, and the store-specific employees, inventory and products. Each view has
a per-role access level: none, read or write.

## Accounts and roles

Users log in with a username and password. Each account has exactly one role, and higher roles can access everything
the lower ones can.

- **Owner**: built-in, cannot be modified. Full access to every view, including employee wages and the stores'
  revenue and expenses, and can fully edit the account database. The first start requires creating an owner account.
  The account database must always contain an unlocked owner, otherwise the application reports an error and exits.
- **Store manager**: built-in, cannot be modified. Sees only the information (and traffic data) of their own stores
  and can create employee accounts. A manager can be assigned to multiple stores.
- **Employee**: custom roles with freely configurable per-view permissions. They can never read the accounts view
  and can never have owner or manager equivalent rights.

Accounts can be locked but not deleted by the user themselves, nobody can lock themselves, and a user can only change
the password of their own account. User IDs cannot be modified.

## Project structure

Sources are under `src/main/java/com/feeblescholar/storemanager`:

| Package             | Contents                                                                           |
|---------------------|------------------------------------------------------------------------------------|
| `db`                | Store database: entities and DTOs, storages, junctions, `DatabaseFacade`           |
| `accountdb`         | Accounts and roles, validation rules (`AccountRules`), `AccountDatabaseFacade`     |
| `filehandler`       | File I/O (`FileHandler`, `XMLHandler`)                                             |
| `ui`                | Swing windows and the `Orchestrator` that wires everything together                |

Entities are converted to and from immutable record DTOs (`Transferable`). Storages share an `AbstractStorage` base and
are serialized by pluggable DSL parser and generator strategies. Parent-child relations (e.g. store-employee) are held
by `Junction`s. The UI only talks to the `DatabaseCommand` and `AccountDatabaseCommand` interfaces.
