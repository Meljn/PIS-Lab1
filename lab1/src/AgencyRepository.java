import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

final class AgencyRepository {
    private static final String DESTINATION_FIELDS =
            "d.destination_id, d.name AS destination_name, d.country AS destination_country, d.climate_description";
    private static final String HOTEL_FIELDS =
            "h.hotel_id, h.name AS hotel_name, h.address, h.stars, " + DESTINATION_FIELDS;
    private static final String DESTINATIONS =
            "SELECT " + DESTINATION_FIELDS + " FROM destinations d";
    private static final String HOTELS =
            "SELECT " + HOTEL_FIELDS + " FROM hotels h JOIN destinations d USING (destination_id)";
    private static final String SALES =
            """
            SELECT s.sale_id, s.sale_date, s.departure_date, s.duration_days,
                   s.price_before_discount, s.discount_percent,
                   c.client_id, c.last_name, c.first_name, c.middle_name, c.phone, c.country, c.city, c.address_line,
                   %s
            FROM sales s
            JOIN clients c ON c.client_id = s.client_id
            JOIN hotels h ON h.hotel_id = s.hotel_id
            JOIN destinations d ON d.destination_id = h.destination_id
            """
                    .formatted(HOTEL_FIELDS);

    List<Destination> destinations() {
        return query(
                DESTINATIONS + " ORDER BY d.name, d.destination_id",
                AgencyRepository::readDestination);
    }

    Destination destination(long id) {
        return first(
                query(
                        DESTINATIONS + " WHERE d.destination_id = ?",
                        AgencyRepository::readDestination,
                        id));
    }

    long save(Destination destination) {
        if (destination.id() == 0) {
            return write(
                    """
                    INSERT INTO destinations (name, country, climate_description)
                    VALUES (?, ?, ?) RETURNING destination_id
                    """,
                    destination.name(),
                    destination.country(),
                    destination.climateDescription());
        }
        return write(
                """
                UPDATE destinations SET name = ?, country = ?, climate_description = ?
                WHERE destination_id = ? RETURNING destination_id
                """,
                destination.name(),
                destination.country(),
                destination.climateDescription(),
                destination.id());
    }

    boolean deleteDestination(long id) {
        return write(
                        "DELETE FROM destinations WHERE destination_id = ? RETURNING destination_id",
                        id)
                != 0;
    }

    List<Hotel> hotels() {
        return query(HOTELS + " ORDER BY h.name, h.hotel_id", AgencyRepository::readHotel);
    }

    Hotel hotel(long id) {
        return first(query(HOTELS + " WHERE h.hotel_id = ?", AgencyRepository::readHotel, id));
    }

    long save(Hotel hotel) {
        if (hotel.id() == 0) {
            return write(
                    """
                    INSERT INTO hotels (destination_id, name, address, stars)
                    VALUES (?, ?, ?, ?) RETURNING hotel_id
                    """,
                    hotel.destination().id(),
                    hotel.name(),
                    hotel.address(),
                    hotel.stars());
        }
        return write(
                """
                UPDATE hotels SET destination_id = ?, name = ?, address = ?, stars = ?
                WHERE hotel_id = ? RETURNING hotel_id
                """,
                hotel.destination().id(),
                hotel.name(),
                hotel.address(),
                hotel.stars(),
                hotel.id());
    }

    boolean deleteHotel(long id) {
        return write("DELETE FROM hotels WHERE hotel_id = ? RETURNING hotel_id", id) != 0;
    }

    List<Sale> sales() {
        return query(
                SALES + " ORDER BY s.sale_date DESC, s.sale_id DESC", AgencyRepository::readSale);
    }

    Sale sale(long id) {
        return first(query(SALES + " WHERE s.sale_id = ?", AgencyRepository::readSale, id));
    }

    long save(Sale sale) {
        if (sale.id() == 0) {
            return write(
                    """
                    INSERT INTO sales (client_id, hotel_id, sale_date, departure_date, duration_days,
                                       price_before_discount, discount_percent)
                    VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING sale_id
                    """,
                    sale.client().getClientId(),
                    sale.hotel().id(),
                    sale.saleDate(),
                    sale.departureDate(),
                    sale.durationDays(),
                    sale.priceBeforeDiscount(),
                    sale.discountPercent());
        }
        return write(
                """
                UPDATE sales SET client_id = ?, hotel_id = ?, sale_date = ?, departure_date = ?,
                                 duration_days = ?, price_before_discount = ?, discount_percent = ?
                WHERE sale_id = ? RETURNING sale_id
                """,
                sale.client().getClientId(),
                sale.hotel().id(),
                sale.saleDate(),
                sale.departureDate(),
                sale.durationDays(),
                sale.priceBeforeDiscount(),
                sale.discountPercent(),
                sale.id());
    }

    boolean deleteSale(long id) {
        return write("DELETE FROM sales WHERE sale_id = ? RETURNING sale_id", id) != 0;
    }

    private static Destination readDestination(ResultSet row) throws SQLException {
        return new Destination(
                row.getLong("destination_id"),
                row.getString("destination_name"),
                row.getString("destination_country"),
                row.getString("climate_description"));
    }

    private static Hotel readHotel(ResultSet row) throws SQLException {
        return new Hotel(
                row.getLong("hotel_id"),
                readDestination(row),
                row.getString("hotel_name"),
                row.getString("address"),
                row.getInt("stars"));
    }

    private static Sale readSale(ResultSet row) throws SQLException {
        return new Sale(
                row.getLong("sale_id"),
                ClientDbRepository.readClient(row),
                readHotel(row),
                row.getObject("sale_date", java.time.LocalDate.class),
                row.getObject("departure_date", java.time.LocalDate.class),
                row.getInt("duration_days"),
                row.getBigDecimal("price_before_discount"),
                row.getBigDecimal("discount_percent"));
    }

    @FunctionalInterface
    private interface RowReader<T> {
        T read(ResultSet row) throws SQLException;
    }

    private static <T> T first(List<T> rows) {
        return rows.isEmpty() ? null : rows.getFirst();
    }

    // Каждое изменение — один запрос. RETURNING даёт ID либо пустой результат при исчезнувшей
    // записи.
    private static long write(String sql, Object... parameters) {
        List<Long> ids = query(sql, row -> row.getLong(1), parameters);
        return ids.isEmpty() ? 0 : ids.getFirst();
    }

    private static <T> List<T> query(String sql, RowReader<T> reader, Object... parameters) {
        try (Connection connection = DatabaseConnectionManager.INSTANCE.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int index = 0; index < parameters.length; index++) {
                statement.setObject(index + 1, parameters[index]);
            }
            List<T> result = new ArrayList<>();
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    result.add(reader.read(rows));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new RepositoryException("Не удалось выполнить запрос к базе турагентства.", e);
        }
    }
}
