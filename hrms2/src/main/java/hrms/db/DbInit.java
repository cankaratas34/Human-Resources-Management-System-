package hrms.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DbInit {

    // JDBC URL: Sunucu, Veritabanı adı ve Güvenlik ayarları tam haliyle eklendi.
    private static final String URL =
            "jdbc:sqlserver://localhost\\SQLEXPRESS;"
                    + "databaseName=hr_db;"
                    + "encrypt=true;"
                    + "trustServerCertificate=true;"
                    + "integratedSecurity=true;";

    private static DbInit instance;
    private Connection connection;

    private DbInit() {
        try {
            // ÖNEMLİ: Java'ya projenin ana dizinindeki DLL dosyasını görmesini söylüyoruz.
            System.setProperty("java.library.path", System.getProperty("user.dir"));

            // MS SQL Sürücüsünü yüklüyoruz
            Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");

            // Windows Authentication ile bağlantı kuruluyor
            this.connection = DriverManager.getConnection(URL);
            System.out.println("[DbInit] MS SQL Server'a başarıyla bağlanıldı (Windows Auth).");

        } catch (ClassNotFoundException e) {
            throw new RuntimeException(
                    "[DbInit] MS SQL Sürücüsü bulunamadı! pom.xml'e mssql-jdbc eklemelisin.\n"
                            + "Eğer Maven dependency'leri indirmemişse: mvn clean install", e);
        } catch (SQLException e) {
            throw new RuntimeException(
                    "[DbInit] Veritabanına bağlanılamadı. URL/Instance/Database kontrol et.\n"
                            + "URL: " + URL + "\n"
                            + "Hata: " + e.getMessage(), e);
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
                connection = DriverManager.getConnection(URL);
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