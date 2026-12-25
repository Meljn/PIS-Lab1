import java.util.List;
import java.util.Map;

final class AgencyFormView {
    record Option(long id, String text) {}

    private final Map<String, String> values;
    private final StringBuilder fields = new StringBuilder();
    private boolean missingOptions;

    private AgencyFormView(Map<String, String> values) {
        this.values = values;
    }

    static AgencyFormView destination(Map<String, String> values) {
        AgencyFormView form = new AgencyFormView(values);
        form.input("name", "Название", "text", "maxlength=\"150\"");
        form.input("country", "Страна", "text", "maxlength=\"100\"");
        form.fields.append(
                """
                <label class="form-field wide">Описание климата
                <textarea name="climateDescription" rows="4" maxlength="2000" required>%s</textarea></label>
                """
                        .formatted(form.value("climateDescription")));
        return form;
    }

    static AgencyFormView hotel(Map<String, String> values, List<Option> destinations) {
        AgencyFormView form = new AgencyFormView(values);
        form.select("destinationId", "Направление", destinations, AgencyPage.DESTINATIONS);
        form.input("name", "Название отеля", "text", "maxlength=\"200\"");
        form.input("address", "Адрес", "text", "maxlength=\"250\"");
        form.input("stars", "Звёзды", "number", "min=\"1\" max=\"5\"");
        return form;
    }

    static AgencyFormView sale(
            Map<String, String> values, List<Option> clients, List<Option> hotels) {
        AgencyFormView form = new AgencyFormView(values);
        form.select("clientId", "Клиент", clients, AgencyPage.CLIENTS);
        form.select("hotelId", "Отель", hotels, AgencyPage.HOTELS);
        form.input("saleDate", "Дата продажи", "date", "max=\"9999-12-31\"");
        form.input("departureDate", "Дата выезда", "date", "max=\"9999-12-31\"");
        form.input("durationDays", "Продолжительность, дней", "number", "min=\"1\"");
        form.input("priceBeforeDiscount", "Цена до скидки, ₽", "text", "inputmode=\"decimal\"");
        form.input("discountPercent", "Скидка, %", "text", "inputmode=\"decimal\"");
        return form;
    }

    private void input(String name, String label, String type, String constraints) {
        fields.append(
                """
                <label class="form-field">%s
                <input type="%s" name="%s" value="%s" %s required></label>
                """
                        .formatted(label, type, name, value(name), constraints));
    }

    private String value(String name) {
        return HtmlPage.escape(values.getOrDefault(name, ""));
    }

    private void select(String name, String label, List<Option> options, AgencyPage source) {
        if (options.isEmpty()) {
            missingOptions = true;
            String href =
                    source == AgencyPage.CLIENTS
                            ? ClientCreateController.PATH
                            : source.path + "/new";
            fields.append("<p class=\"wide\">Сначала заполните раздел «")
                    .append(source.title)
                    .append("». <a href=\"")
                    .append(href)
                    .append("\">")
                    .append(source.create)
                    .append("</a></p>");
            return;
        }
        fields.append("<label class=\"form-field\">")
                .append(label)
                .append("<select name=\"")
                .append(name)
                .append("\" required><option value=\"\">Выберите из списка</option>");
        for (Option option : options) {
            fields.append("<option value=\"").append(option.id()).append("\"");
            if (Long.toString(option.id()).equals(values.get(name))) {
                fields.append(" selected");
            }
            fields.append(">").append(HtmlPage.escape(option.text())).append("</option>");
        }
        fields.append("</select></label>");
    }

    String render(AgencyPage section, long id, String error) {
        String title = id == 0 ? section.create : section.edit;
        String action = id == 0 ? section.path + "/new" : section.item(id) + "/edit";
        String body =
                """
                %s<header><h1>%s</h1></header>
                %s
                <form class="panel client-form" method="post" action="%s">
                  %s
                  <div class="form-actions">
                    <button class="button" type="submit"%s>Сохранить</button>
                    <a href="%s">Отмена</a>
                  </div>
                </form>
                """
                        .formatted(
                                AgencyView.back(section),
                                title,
                                AgencyView.alert(error),
                                action,
                                fields,
                                missingOptions ? " disabled" : "",
                                section.path);
        return AgencyView.page(section, title, body);
    }
}
