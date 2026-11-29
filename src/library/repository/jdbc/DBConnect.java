package library.repository.jdbc;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Tạo kết nối tới database library_db.
 * >>> SỬA USER / PASSWORD cho đúng SQL Server trên máy bạn <<<
 * (hoặc ghi đè khi chạy: -Ddb.user=... -Ddb.password=... -Ddb.url=...)
 */
public class DBConnect {

    private static final String URL = System.getProperty("db.url",
            "jdbc:sqlserver://localhost:1433;databaseName=library_db;encrypt=true;trustServerCertificate=true;");
    private static final String USER = System.getProperty("db.user", "sa");
    private static final String PASSWORD = System.getProperty("db.password", "123");

    private DBConnect() {
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
