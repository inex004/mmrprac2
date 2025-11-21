package com.unibasel.mmir.mysql;

import com.unibasel.mmir.mysql.MySQLConnection;

import java.sql.Connection;
import java.sql.Statement;

public class MySQLTest {
    public static void main(String[] args) {
        try {
            MySQLConnection connection = MySQLConnection.getInstance();
            Connection conn = connection.getConnection();

            // Test connection
            Statement stmt = conn.createStatement();
            stmt.execute("SELECT 1");
            System.out.println("✅ MySQL connection test successful!");

            connection.closeConnection();
        } catch (Exception e) {
            System.err.println("❌ MySQL connection failed: " + e.getMessage());
            e.printStackTrace();
        }
    }
}