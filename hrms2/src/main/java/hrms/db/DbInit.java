package hrms.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * DbInit.java  —  MS SQL Server Singleton Connection
 * Updated for MS SQL Server (SSMS) - Final Version
 */
public class DbInit {

    // MS SQL Server bağlantı adresi (URL)
    private static final String URL = "jdbc:sqlserver://localhost:1433;"
            + "databaseName=hr_db;"
            + "encrypt=true;"
            + "trustServerCertificate=true;";

    // Buradaki değişkenleri sadece birer kez tanımlıyoruz
    private static final String USER     = "sa";
    private static final String PASSWORD = "123456";

    private static DbInit instance;
    private Connection connection;

    private DbInit() {
        try {
            // MS SQL Sürücüsünü yüklüyoruz
            Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
            this.connection = DriverManager.getConnection(URL, USER, PASSWORD);
            System.out.println("[DbInit] MS SQL Server'a başarıyla bağlanıldı.");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(
                    "[DbInit] MS SQL Sürücüsü bulunamadı! pom.xml'e mssql-jdbc eklemelisin.", e);
        } catch (SQLException e) {
            throw new RuntimeException(
                    "[DbInit] Veritabanına bağlanılamadı. URL/Kullanıcı/Şifre kontrol et.\n"
                            + "URL: " + URL, e);
        }
    }

    public static DbInit getInstance() {
        if (instance == null) {
            instance = new DbInit();
        }
        return instance;
    }

    public Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                connection = DriverManager.getConnection(URL, USER, PASSWORD);
            }
        } catch (SQLException e) {
            throw new RuntimeException("[DbInit] Yeniden bağlantı başarısız.", e);
        }
        return connection;
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("[DbInit] Bağlantı kapatıldı.");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}