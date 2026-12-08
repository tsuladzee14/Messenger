package org.example;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DataBase {
    private String url;
    private String user;
    private String password;

    public DataBase(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    public static DataBase fromFile(String path) {
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream(path)) {
            p.load(in);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Cannot read " + path + ". Create it with db.url, db.user, db.password", e);
        }
        return new DataBase(
                p.getProperty("db.url"),
                p.getProperty("db.user"),
                p.getProperty("db.password"));
    }

    public Connection getConnection() throws SQLException{
        return DriverManager.getConnection(url, user, password);
    }
}
