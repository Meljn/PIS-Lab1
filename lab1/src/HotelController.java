import java.util.List;
import java.util.Map;

final class HotelController implements AgencySection<Hotel> {
    private final AgencyRepository repository;

    HotelController(AgencyRepository repository) {
        this.repository = repository;
    }

    @Override
    public AgencyPage page() {
        return AgencyPage.HOTELS;
    }

    @Override
    public String list() {
        List<AgencyView.Row> rows =
                repository.hotels().stream()
                        .map(h ->
                                new AgencyView.Row(
                                        h.id(),
                                        h.name(),
                                        destinationLabel(h.destination()),
                                        h.address(),
                                        h.stars() + " ★"))
                        .toList();
        return AgencyView.list(page(), rows, "Отель", "Направление", "Адрес", "Звёзды");
    }

    private static String destinationLabel(Destination destination) {
        return destination.name() + ", " + destination.country();
    }

    @Override
    public Hotel find(long id) {
        return repository.hotel(id);
    }

    @Override
    public String title(Hotel item) {
        return item.name();
    }

    @Override
    public String details(Hotel item) {
        Destination destination = item.destination();
        return AgencyView.details(
                page(),
                item.id(),
                title(item),
                new AgencyView.Field(
                        "Направление",
                        destinationLabel(destination),
                        AgencyPage.DESTINATIONS.item(destination.id())),
                new AgencyView.Field("Адрес", item.address()),
                new AgencyView.Field("Категория", item.stars() + " ★"));
    }

    @Override
    public AgencyFormView form(Hotel item, Map<String, String> submitted) {
        Map<String, String> values =
                item == null
                        ? Map.of()
                        : Map.of(
                                "name",
                                item.name(),
                                "address",
                                item.address(),
                                "stars",
                                Integer.toString(item.stars()),
                                "destinationId",
                                Long.toString(item.destination().id()));
        List<AgencyFormView.Option> options =
                repository.destinations().stream()
                        .map(d -> new AgencyFormView.Option(d.id(), destinationLabel(d)))
                        .toList();
        return AgencyFormView.hotel(submitted == null ? values : submitted, options);
    }

    @Override
    public long save(long id, Map<String, String> fields) {
        long destinationId = AgencyInput.positiveId(fields.get("destinationId"), "направление");
        int stars = AgencyInput.integer(fields.get("stars"), "Звёзды");
        return repository.save(
                new Hotel(
                        id,
                        repository.destination(destinationId),
                        fields.get("name"),
                        fields.get("address"),
                        stars));
    }

    @Override
    public boolean delete(long id) {
        return repository.deleteHotel(id);
    }

    @Override
    public String deletionConflict() {
        return "Этот отель указан в продажах. Сначала измените или удалите связанные продажи.";
    }
}
