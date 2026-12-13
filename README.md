# Hotel Room Booking System (Java + JDBC + MySQL)

Console-based project with a MySQL database.

## Setup
1. Install JDK 17+ and MySQL Server.
2. Create the database and sample data:
       mysql -u root -p < schema.sql
3. Download the MySQL JDBC driver (mysql-connector-j-x.x.x.jar) from
   https://dev.mysql.com/downloads/connector/j/ (choose "Platform Independent") and
   put the .jar in this folder.
4. Set your MySQL password, either:
   - environment variable:  export HOTEL_DB_PASSWORD=yourpass   (Windows: set HOTEL_DB_PASSWORD=yourpass)
   - or edit PASSWORD in DBConnection.java.
   (HOTEL_DB_URL and HOTEL_DB_USER can be overridden the same way.)

## Compile and run
Linux/Mac:
    javac *.java
    java -cp ".:mysql-connector-j-26.10.0.jar" Main

Windows:
    javac *.java
    java -cp ".;mysql-connector-j-26.10.0.jar" Main

(Replace the jar name with the one you downloaded.)
The bundled .class files are compiled for Java 17+. If you re-compile, use `javac --release 17 *.java`
so they run on any JDK 17 or newer.

## Features
- View all rooms / search availability by dates and type
- Book a room (customer auto-created by phone number, total computed from nights)
- Cancel booking, check-out
- View all bookings or bookings by phone
- Add new rooms (admin)

## Database design
rooms (1) --- (many) bookings (many) --- (1) customers
Availability is computed from date overlap, so the same room can be booked
for different date ranges.
