package com.zodiac.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConfig {

    // MySQL connection details
    private static final String URL = "jdbc:mysql://localhost:3306/employee_db?useSSL=false&serverTimezone=UTC";
    private static final String USER = "root";
    private static final String PASSWORD = "P@ssw0rd";

    // Method to get connection
    //public static Connection getConnection() throws SQLException, ClassNotFoundException {
        //Class.forName("com.mysql.cj.jdbc.Driver");
       // return DriverManager.getConnection(URL, USER, PASSWORD);

        public static Connection getConnection() throws SQLException {
            try {
                // Load MySQL driver (only needs once, safe to repeat)
                Class.forName("com.mysql.cj.jdbc.Driver");
            } catch (ClassNotFoundException e) {
                System.err.println("MySQL JDBC Driver not found!");
                e.printStackTrace();
                throw new SQLException("Unable to load JDBC Driver", e);
            }

            // Return live connection
            return DriverManager.getConnection(URL, USER, PASSWORD);
        }
    }


