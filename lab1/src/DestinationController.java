import java.util.List;
import java.util.Map;

final class DestinationController implements AgencySection<Destination> {
    private final AgencyRepository repository;

    DestinationController(AgencyRepository repository) {
        this.repository = repository;
    }

    @Override
    public AgencyPage page() {
        return AgencyPage.DESTINATIONS;
    }

    @Override
    public String list() {
        List<AgencyView.Row> rows =
                repository.destinations().stream()
                        .map(d ->
                                new AgencyView.Row(
                                        d.id(), d.name(), d.country(), d.climateDescription()))
                        .toList();
        return AgencyView.list(page(), rows, "Направление", "Страна", "Климат");
    }

    @Override
    public Destination find(long id) {
        return repository.destination(id);
    }

    @Override
    public String title(Destination item) {
        return item.name();
    }

    @Override
    public String details(Destination item) {
        return AgencyView.details(
                page(),
                item.id(),
                title(item),
                new AgencyView.Field("Страна", item.country()),
                new AgencyView.Field("Климат", item.climateDescription()));
    }

    @Override
    public AgencyFormView form(Destination item, Map<String, String> submitted) {
        Map<String, String> values =
                item == null
                        ? Map.of()
                        : Map.of(
                                "name",
                                item.name(),
                                "country",
                                item.country(),
                                "climateDescription",
                                item.climateDescription());
        return AgencyFormView.destination(submitted == null ? values : submitted);
    }

    @Override
    public long save(long id, Map<String, String> fields) {
        return repository.save(
                new Destination(
                        id,
                        fields.get("name"),
                        fields.get("country"),
                        fields.get("climateDescription")));
    }

    @Override
    public boolean delete(long id) {
        return repository.deleteDestination(id);
    }

    @Override
    public String deletionConflict() {
        return "В этом направлении есть отели. Сначала перенесите или удалите их.";
    }
}
