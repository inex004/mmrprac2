package com.unibasel.mmir.mysql;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class MySQLConnection {
    private static final String URL = "jdbc:mysql://localhost:3306/movie_search";
    private static final String USER = "root";
    private static final String PASSWORD = "random123";

    private static MySQLConnection instance;
    private Connection connection;

    private MySQLConnection() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            this.connection = DriverManager.getConnection(URL, USER, PASSWORD);
            System.out.println("✅ MySQL connection established");
        } catch (ClassNotFoundException | SQLException e) {
            System.err.println("❌ Failed to connect to MySQL: " + e.getMessage());
        }
    }

    public static MySQLConnection getInstance() {
        if (instance == null) {
            instance = new MySQLConnection();
        }
        return instance;
    }

    public Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                connection = DriverManager.getConnection(URL, USER, PASSWORD);
            }
        } catch (SQLException e) {
            System.err.println("Error reconnecting to MySQL: " + e.getMessage());
        }
        return connection;
    }

    public void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("✅ MySQL connection closed");
            }
        } catch (SQLException e) {
            System.err.println("Error closing MySQL connection: " + e.getMessage());
        }
    }
}