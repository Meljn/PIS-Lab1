import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

final class AgencyDatabase {
    private AgencyDatabase() {}

    static void initialize() throws IOException, SQLException {
        DatabaseConnectionManager manager = DatabaseConnectionManager.INSTANCE;
        String url = System.getenv("LAB2_DB_URL");
        if (url == null || url.isBlank()) {
            configureLocal(manager);
        } else {
            manager.initialize(
                    url, System.getenv("LAB2_DB_USER"), System.getenv("LAB2_DB_PASSWORD"));
        }

        try (Connection connection = manager.getConnection();
                Statement statement = connection.createStatement()) {
            connection.setAutoCommit(false);
            try {
                statement.execute(Files.readString(Path.of("db", "clients.sql")));
                statement.execute(Files.readString(Path.of("db", "agency.sql")));
                connection.commit();
            } catch (IOException | SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    // Локальная установка PostgreSQL из ЛР2. Пароль остаётся за пределами проекта.
    private static void configureLocal(DatabaseConnectionManager manager) throws IOException {
        Path directory =
                Path.of(System.getProperty("user.home"), "AppData", "Local", "TourismLabDb");
        Path config = directory.resolve("connection.properties");
        if (!Files.isRegularFile(config)) {
            throw new IOException(
                    "Задайте LAB2_DB_URL, LAB2_DB_USER и LAB2_DB_PASSWORD для PostgreSQL.");
        }
        Properties properties = new Properties();
        try (var input = Files.newInputStream(config)) {
            properties.load(input);
        }
        String url = properties.getProperty("url");
        String user = properties.getProperty("user");
        for (String line : Files.readAllLines(directory.resolve("pgpass.conf"))) {
            String[] parts = line.split(":", 5);
            if (parts.length == 5
                    && parts[0].equals("127.0.0.1")
                    && parts[3].equals(user)
                    && ("jdbc:postgresql://" + parts[0] + ":" + parts[1] + "/" + parts[2])
                            .equals(url)) {
                manager.initialize(url, user, parts[4]);
                startLocalServer(directory);
                return;
            }
        }
        throw new IOException("Проверьте параметры подключения в TourismLabDb.");
    }

    private static void startLocalServer(Path directory) throws IOException {
        String control = directory.resolve("server/bin/pg_ctl.exe").toString();
        String data = directory.resolve("data").toString();
        try {
            int status =
                    new ProcessBuilder(control, "-D", data, "status")
                            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                            .redirectError(ProcessBuilder.Redirect.DISCARD)
                            .start()
                            .waitFor();
            if (status == 3) {
                int result =
                        new ProcessBuilder(
                                        control,
                                        "-D",
                                        data,
                                        "-l",
                                        directory.resolve("postgresql.log").toString(),
                                        "-w",
                                        "start")
                                .inheritIO()
                                .start()
                                .waitFor();
                if (result != 0) {
                    throw new IOException(
                            "Не удалось запустить PostgreSQL. Проверьте TourismLabDb/postgresql.log.");
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Запуск PostgreSQL прерван.", e);
        }
    }
}
