# ABC Payroll System

## Overview
This is a Java-based Payroll Management System using Swing for the UI and SQLite as the database.

## Features
- Admin & Employee login
- Password hashing using SHA-256
- Employee CRUD (Admin)
- Time tracking (Employee)
- Payroll calculation (Salaried & Hourly)
- Deductions: Taxes, Medical, Stipends
- SQLite-backed persistent storage

## Getting Started

### 1. Compile the Application
```
javac -cp ".:sqlite-jdbc-<version>.jar" src/**/*.java
```

### 2. Run the Application
```
java -cp ".:sqlite-jdbc-<version>.jar" src.Main
```

### 3. Default Admin Login
- Email: admin@abc.com
- Password: admin123

## Database
On first launch, the SQLite database (`payroll.db`) will be created with the required tables:
- `employees`
- `admins`
- `payroll_entries`

