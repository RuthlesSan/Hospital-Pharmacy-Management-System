💊Hospital Pharmacy Management System

A Java-based desktop application that helps hospitals manage patients, medicines, and prescription allotments efficiently. It connects to a MySQL database for secure data storage and integrates with Google Calendar API to schedule automatic medicine refill reminders.

🧩 Features

Admin & Patient login system

Add, view, and allot medicines

Automatic Google Calendar reminders for refills

Real-time medicine inventory tracking

Input validation and data consistency checks

Simple, interactive GUI built with Java Swing

🛠️ Tech Stack

Language: Java

Database: MySQL

UI Framework: Swing

Build Tool: Apache Maven

Integration: Google Calendar API

📁 Repository Structure
📦 HospitalPharmacyApp/
├── HospitalPharmacyApp.java     # Main source file
├── pom.xml                      # Maven configuration file
├── mysql-connector-java.jar     # JDBC driver (if not managed by Maven)
├── run_app.bat                  # Batch file to run the program easily

⚙️ Installation & Setup
1. Install Java & MySQL

Install Java JDK 17+

Install MySQL Server

Create a database named:

CREATE DATABASE hospital_pharmacy;

2. Install Apache Maven

If Maven isn’t installed, run:

# Windows (using Chocolatey)
choco install maven

# macOS
brew install maven

# Linux (Debian/Ubuntu)
sudo apt install maven


Verify installation:

mvn -v

🚀 How to Run the Application

Clone the repository

git clone https://github.com/yourusername/HospitalPharmacyApp.git
cd HospitalPharmacyApp


Compile and package using Maven

mvn clean package


Run the application

Option 1: Run via Maven

mvn exec:java -Dexec.mainClass="com.hospital.HospitalPharmacyApp"


Option 2: Run using the batch file

run_app.bat

🔑 Default Credentials
Role	Username	Password
Admin	admin	123
🌐 Google Calendar Integration

Requires a valid Google Cloud API credential file named credentials.json.

Place it in the resources folder or the same directory as the .java file.

The app will prompt for Google authorization during the first run.

🧰 Troubleshooting

ClassNotFoundException: com.mysql.cj.jdbc.Driver
→ Add the MySQL connector JAR manually or include it via Maven.

Access denied for user 'root'@'localhost'
→ Update your MySQL username and password inside HospitalPharmacyApp.java.

🩺 Author

V Sanjay Raj
CS Engineering Student | Tech Enthusiast

✅ This project demonstrates Java-Maven integration with MySQL and Google APIs, showcasing GUI-based hospital management with automated scheduling and reminders.
