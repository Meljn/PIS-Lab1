import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public enum DatabaseConnectionManager {
    INSTANCE;

    private volatile ConnectionSettings settings;

    public synchronized void initialize(String url, String user, String password) {
        if (settings != null) {
            throw new IllegalStateException("Менеджер подключений уже настроен.");
        }
        if (url == null || url.isBlank() || user == null || user.isBlank()) {
            throw new IllegalArgumentException("Укажите адрес базы данных и имя пользователя.");
        }
        settings = new ConnectionSettings(url, user, password);
    }

    public Connection getConnection() throws SQLException {
        ConnectionSettings current = settings;
        if (current == null) {
            throw new IllegalStateException(
                    "Сначала настройте менеджер подключений через initialize().");
        }

        // Каждый вызов открывает соединение, которое закрывает вызывающий код.
        return DriverManager.getConnection(current.url(), current.user(), current.password());
    }

    private record ConnectionSettings(String url, String user, String password) {}
}
