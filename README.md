# Hospital Pharmacy Management System

A Java Swing desktop app for managing hospital patients, medicine stock and medicine allotments. It stores data in MySQL and adds refill reminders to Google Calendar.

## Features

- Separate admin and patient logins
- Add medicines, view stock and allot medicines to patients
- Automatic refill reminders through the Google Calendar API

## Tech stack

Java 17, Swing, MySQL (JDBC), Google Calendar API, Maven

## Run it

You need JDK 17 or later, Maven and MySQL.

1. Create the database:

   ```sql
   CREATE DATABASE hospital_pharmacy;
   ```

2. Set your MySQL login in PowerShell. `DB_USER` defaults to `root`.

   ```powershell
   $env:DB_USER = "root"
   $env:DB_PASSWORD = "your-mysql-password"
   ```

3. For calendar reminders, create an OAuth client in Google Cloud and save it as `src/main/resources/credentials.json`. Never commit this file.

4. Build and run:

   ```powershell
   mvn clean package
   java -jar target/pharmacy-reminder-1.0-SNAPSHOT-shaded.jar
   ```

   On Windows you can run `runPharmacyApp.bat` instead.

The tables are created on first run.

## Limitations

This is a university project. Do not use it with real patient data: account passwords are not hashed.

## Team

V Sanjay Raj, Sivaguru Adaikkalam and Hemanthu M K. SRM Institute of Science and Technology, 2025.
