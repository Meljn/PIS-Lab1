import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

final class SaleController implements AgencySection<Sale> {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.uuuu");
    private final AgencyRepository repository;
    private final ClientRepository clients;

    SaleController(AgencyRepository repository, ClientRepository clients) {
        this.repository = repository;
        this.clients = clients;
    }

    @Override
    public AgencyPage page() {
        return AgencyPage.SALES;
    }

    @Override
    public String list() {
        List<AgencyView.Row> rows =
                repository.sales().stream()
                        .map(s ->
                                new AgencyView.Row(
                                        s.id(),
                                        "№ " + s.id(),
                                        clientName(s.client()),
                                        s.hotel().name(),
                                        DATE.format(s.departureDate()),
                                        money(s.finalPrice())))
                        .toList();
        return AgencyView.list(page(), rows, "Продажа", "Клиент", "Отель", "Выезд", "Итого");
    }

    private static String clientName(Client client) {
        String name =
                Stream.of(client.getLastName(), client.getFirstName(), client.getMiddleName())
                        .filter(Objects::nonNull)
                        .collect(Collectors.joining(" "));
        return name.isBlank() ? "Клиент № " + client.getClientId() : name;
    }

    private static String money(BigDecimal value) {
        return String.format(Locale.forLanguageTag("ru-RU"), "%,.2f ₽", value);
    }

    @Override
    public Sale find(long id) {
        return repository.sale(id);
    }

    @Override
    public String title(Sale item) {
        return "Продажа № " + item.id();
    }

    @Override
    public String details(Sale item) {
        Client client = item.client();
        Hotel hotel = item.hotel();
        Destination destination = hotel.destination();
        return AgencyView.details(
                page(),
                item.id(),
                title(item),
                new AgencyView.Field(
                        "Клиент",
                        clientName(client),
                        AgencyPage.CLIENTS.item(client.getClientId())),
                new AgencyView.Field("Отель", hotel.name(), AgencyPage.HOTELS.item(hotel.id())),
                new AgencyView.Field(
                        "Направление",
                        destination.name() + ", " + destination.country(),
                        AgencyPage.DESTINATIONS.item(destination.id())),
                new AgencyView.Field("Дата продажи", DATE.format(item.saleDate())),
                new AgencyView.Field("Дата выезда", DATE.format(item.departureDate())),
                new AgencyView.Field("Дней", Integer.toString(item.durationDays())),
                new AgencyView.Field("Цена до скидки", money(item.priceBeforeDiscount())),
                new AgencyView.Field(
                        "Скидка", item.discountPercent().toPlainString().replace('.', ',') + " %"),
                new AgencyView.Field("Итого", money(item.finalPrice())));
    }

    @Override
    public AgencyFormView form(Sale item, Map<String, String> submitted) {
        List<AgencyFormView.Option> clientOptions =
                clients.getKNShortList(1, Integer.MAX_VALUE).stream()
                        .map(c ->
                                new AgencyFormView.Option(
                                        c.getClientId(), c + " · № " + c.getClientId()))
                        .toList();
        List<AgencyFormView.Option> hotels =
                repository.hotels().stream()
                        .map(h ->
                                new AgencyFormView.Option(
                                        h.id(),
                                        h.name()
                                                + " · "
                                                + h.destination().name()
                                                + " · № "
                                                + h.id()))
                        .toList();
        return AgencyFormView.sale(
                submitted == null ? values(item) : submitted, clientOptions, hotels);
    }

    private static Map<String, String> values(Sale sale) {
        if (sale == null) {
            return Map.of("saleDate", LocalDate.now().toString(), "discountPercent", "0");
        }
        return Map.of(
                "clientId",
                Long.toString(sale.client().getClientId()),
                "hotelId",
                Long.toString(sale.hotel().id()),
                "saleDate",
                sale.saleDate().toString(),
                "departureDate",
                sale.departureDate().toString(),
                "durationDays",
                Integer.toString(sale.durationDays()),
                "priceBeforeDiscount",
                sale.priceBeforeDiscount().toPlainString(),
                "discountPercent",
                sale.discountPercent().toPlainString());
    }

    @Override
    public long save(long id, Map<String, String> fields) {
        long clientId = AgencyInput.positiveId(fields.get("clientId"), "клиента");
        long hotelId = AgencyInput.positiveId(fields.get("hotelId"), "отель");
        Sale sale =
                new Sale(
                        id,
                        clients.getById(clientId),
                        repository.hotel(hotelId),
                        AgencyInput.date(fields.get("saleDate"), "Дата продажи"),
                        AgencyInput.date(fields.get("departureDate"), "Дата выезда"),
                        AgencyInput.integer(fields.get("durationDays"), "Дней"),
                        AgencyInput.decimal(fields.get("priceBeforeDiscount"), "Цена до скидки"),
                        AgencyInput.decimal(fields.get("discountPercent"), "Скидка"));
        return repository.save(sale);
    }

    @Override
    public boolean delete(long id) {
        return repository.deleteSale(id);
    }

    @Override
    public String deletionConflict() {
        return "Продажа используется в другой записи.";
    }
}
