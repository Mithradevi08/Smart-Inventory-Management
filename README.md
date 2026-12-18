# Smart Inventory Management System

A desktop inventory management application built with Java Swing and MySQL. It supports inventory, supplier, stock movement, point-of-sale, and reporting workflows.

## Features

- User login and account registration
- Dashboard with inventory and sales statistics
- Product management, including add, update, delete, search, and filtering
- Category and supplier management
- Stock-in and stock-out transactions
- Low-stock alerts
- Sales billing and sales history
- Business reports with CSV export

## Technology

- Java JDK 27
- Java Swing with FlatLaf
- MySQL 8.x and JDBC
- Maven Wrapper (Maven 3.9.12)
- JUnit 5 and H2 for automated tests

## Requirements

- Windows 11 (commands below use PowerShell)
- JDK 27 installed and available on `PATH` or configured with `JAVA_HOME`
- MySQL 8.x installed and running
- A MySQL account with permission to create the application database and its tables

Maven does not need to be installed separately. The included `mvnw.cmd` downloads and runs the pinned Maven version.

## Setup

1. Clone the repository and open its directory in PowerShell:

	```powershell
	git clone <repository-url>
	cd SmartInventoryManagement
	```

2. Create your local database configuration from the template:

	```powershell
	Copy-Item .env.example .env
	notepad .env
	```

	Set `DB_HOST`, `DB_PORT`, `DB_NAME`, and `DB_USER` to match your MySQL server. Replace the placeholder `DB_PASSWORD` with your own MySQL password. Keep `.env` private; it is excluded from Git. Never commit it or paste its contents into an issue or public message.

3. Start MySQL. On first application startup, the app creates the configured database and tables if they do not already exist. Existing records are not deleted.

## Build and Test

Run these commands from the project directory:

```powershell
.\mvnw.cmd clean test
```

To build the executable JAR:

```powershell
.\mvnw.cmd clean package
```

The automated integration tests use an in-memory H2 database. They do not replace a live MySQL setup.

## Run

After configuring MySQL and building the project, run:

```powershell
java -jar target\SmartInventoryManagement.jar
```

The application needs to be launched with the project directory as the current directory so it can load the local `.env` file. On startup it initializes the database and opens the login window. If startup reports a database connection error, check that MySQL is running and verify the local `.env` settings.

## Database Schema

The application initializes its tables on startup. The SQL schema is also provided in [`database.sql`](database.sql). If you prefer to initialize it manually, run the script with the MySQL command-line client:

```powershell
Get-Content .\database.sql | mysql -h localhost -P 3306 -u root -p
```

Enter the MySQL password at the prompt; do not put it in the command. Configure the application to use the same database name and an appropriately permissioned MySQL account in `.env`.

## Security Before Public Deployment

The current source code provisions a default administrator using a fixed bootstrap password and displays that password on the login screen. Change this behavior in `DatabaseInitializer` and `LoginFrame` before publishing a public production deployment. This README intentionally does not repeat the password. Never commit real MySQL credentials or a populated `.env` file.

## Project Structure

```text
src/main/java/com/inventory/
  config/       Database and application configuration
  controller/   UI-to-service controllers
  dao/          Database access
  model/        Domain models
  service/      Business logic
  util/         Shared utilities
  view/         Swing windows, panels, and dialogs
src/test/java/  Automated tests
database.sql    Database schema
mvnw.cmd        Windows Maven Wrapper
```

## Developer

**Mithradevi R**  
Computer Science and Design  
Kongu Engineering College