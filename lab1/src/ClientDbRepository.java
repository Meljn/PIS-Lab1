import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ClientDbRepository {
    private static final String CLIENT_COLUMNS =
            "client_id, last_name, first_name, middle_name, phone, country, city, address_line";
    private static final String LAST_NAME_FILTER =
            """
             WHERE (CAST(? AS text) IS NULL OR
                    starts_with(lower(last_name COLLATE "ru-x-icu"), lower(CAST(? AS text) COLLATE "ru-x-icu")))
            """;

    private final DatabaseConnectionManager connectionManager = DatabaseConnectionManager.INSTANCE;

    public Client getById(long id) throws SQLException {
        if (id <= 0) {
            return null;
        }

        String sql = "SELECT " + CLIENT_COLUMNS + " FROM clients WHERE client_id = ?";
        try (Connection connection = connectionManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? readClient(rows) : null;
            }
        }
    }

    public List<ClientShort> getKNShortList(int pageNumber, int pageSize) throws SQLException {
        return getKNShortList(pageNumber, pageSize, null, ClientSort.BY_ID);
    }

    List<ClientShort> getKNShortList(
            int pageNumber, int pageSize, String lastNamePrefix, ClientSort sort)
            throws SQLException {
        if (pageNumber < 1 || pageSize < 1) {
            throw new IllegalArgumentException(
                    "Номер и размер страницы должны быть положительными.");
        }

        long offset = (long) (pageNumber - 1) * pageSize;
        String orderBy =
                switch (sort) {
                    case DEFAULT, BY_ID -> "client_id";
                    case LAST_NAME_ASC ->
                            "last_name COLLATE \"ru-x-icu\" ASC NULLS LAST, client_id";
                    case LAST_NAME_DESC ->
                            "last_name COLLATE \"ru-x-icu\" DESC NULLS LAST, client_id";
                };
        String sql =
                "SELECT "
                        + CLIENT_COLUMNS
                        + " FROM clients"
                        + LAST_NAME_FILTER
                        + " ORDER BY "
                        + orderBy
                        + " LIMIT ? OFFSET ?";
        List<ClientShort> page = new ArrayList<>();
        try (Connection connection = connectionManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            setLastNamePrefix(statement, lastNamePrefix);
            statement.setInt(3, pageSize);
            statement.setLong(4, offset);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    page.add(ClientMapper.toShort(readClient(rows)));
                }
            }
        }
        return page;
    }

    public long add(Client client) throws SQLException {
        Objects.requireNonNull(client, "Клиент должен быть указан.");
        String sql =
                """
                INSERT INTO clients (last_name, first_name, middle_name, phone, country, city, address_line)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                RETURNING client_id
                """;
        try (Connection connection = connectionManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            setClientFields(statement, client);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw new SQLException("База данных не вернула ID добавленного клиента.");
                }
                return rows.getLong("client_id");
            }
        }
    }

    public boolean replaceById(long id, Client replacement) throws SQLException {
        if (id <= 0) {
            return false;
        }
        Objects.requireNonNull(replacement, "Клиент должен быть указан.");
        String sql =
                """
                UPDATE clients
                SET last_name = ?, first_name = ?, middle_name = ?, phone = ?, country = ?, city = ?, address_line = ?
                WHERE client_id = ?
                """;
        try (Connection connection = connectionManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            setClientFields(statement, replacement);
            statement.setLong(8, id);
            return statement.executeUpdate() == 1;
        }
    }

    public boolean deleteById(long id) throws SQLException {
        if (id <= 0) {
            return false;
        }

        String sql = "DELETE FROM clients WHERE client_id = ?";
        try (Connection connection = connectionManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() == 1;
        }
    }

    public int getCount() throws SQLException {
        return getCount(null);
    }

    int getCount(String lastNamePrefix) throws SQLException {
        String sql = "SELECT COUNT(*) FROM clients" + LAST_NAME_FILTER;
        try (Connection connection = connectionManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            setLastNamePrefix(statement, lastNamePrefix);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getInt(1);
            }
        }
    }

    private static void setLastNamePrefix(PreparedStatement statement, String lastNamePrefix)
            throws SQLException {
        String prefix =
                lastNamePrefix == null || lastNamePrefix.isBlank() ? null : lastNamePrefix.strip();
        statement.setString(1, prefix);
        statement.setString(2, prefix);
    }

    static Client readClient(ResultSet row) throws SQLException {
        return Client.fromImportedData(
                row.getString("client_id"),
                row.getString("last_name"),
                row.getString("first_name"),
                row.getString("middle_name"),
                row.getString("phone"),
                row.getString("country"),
                row.getString("city"),
                row.getString("address_line"));
    }

    private static void setClientFields(PreparedStatement statement, Client client)
            throws SQLException {
        statement.setString(1, client.getLastName());
        statement.setString(2, client.getFirstName());
        statement.setString(3, client.getMiddleName());
        statement.setString(4, client.getPhone());
        statement.setString(5, client.getCountry());
        statement.setString(6, client.getCity());
        statement.setString(7, client.getAddress());
    }
}
