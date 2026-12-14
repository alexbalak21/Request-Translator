package org.julbo;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnect {
    private static final String DB_URL = "jdbc:sqlserver://srvsagebddtest:1433;";
    private static final String DB_NAME = "dbx3v12t";
    private static final String USER = "X3";
    private static final String PASSWORD = "QoYD2HeDop9J5Mv"; // Put your X3 password here

    public static Connection getConnection() throws SQLException {
        String fullUrl = DB_URL + "databaseName=" + DB_NAME + ";encrypt=true;trustServerCertificate=true;";
        return DriverManager.getConnection(fullUrl, USER, PASSWORD);
    }
}
