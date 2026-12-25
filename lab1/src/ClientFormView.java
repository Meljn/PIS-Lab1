import java.util.Map;
import java.util.Set;

final class ClientFormView {
    private ClientFormView() {}

    static String form(
            String title,
            String action,
            String back,
            Map<String, String> fields,
            Set<String> required,
            String error,
            boolean agency) {
        StringBuilder body =
                new StringBuilder("<header><h1>")
                        .append(HtmlPage.escape(title))
                        .append("</h1></header>");
        if (error != null) {
            body.append("<p class=\"form-error\" role=\"alert\">")
                    .append(HtmlPage.escape(error))
                    .append("</p>");
        }
        body.append("<form class=\"panel client-form\" method=\"post\" action=\"")
                .append(HtmlPage.escape(action))
                .append("\">");
        appendInput(body, fields, required, "lastName", "Фамилия", "text");
        appendInput(body, fields, required, "firstName", "Имя", "text");
        appendInput(body, fields, required, "middleName", "Отчество", "text");
        appendInput(body, fields, required, "phone", "Телефон", "tel");
        appendInput(body, fields, required, "country", "Страна", "text");
        appendInput(body, fields, required, "city", "Город", "text");
        appendInput(body, fields, required, "address", "Адрес", "text");
        body.append(
                        "<div class=\"form-actions\"><button type=\"submit\" class=\"button\">Сохранить</button>")
                .append("<a href=\"")
                .append(HtmlPage.escape(back))
                .append("\">Отмена</a></div></form>");
        return agency
                ? AgencyView.clientForm(title, body.toString())
                : HtmlPage.document(title, body.toString());
    }

    private static void appendInput(
            StringBuilder body,
            Map<String, String> fields,
            Set<String> required,
            String name,
            String label,
            String type) {
        boolean isRequired = required.contains(name);
        body.append("<label class=\"form-field\"><span>").append(label);
        if (!isRequired) {
            body.append(" <span class=\"optional\">(необязательно)</span>");
        }
        body.append("</span><input type=\"")
                .append(type)
                .append("\" name=\"")
                .append(name)
                .append("\" value=\"")
                .append(HtmlPage.escape(fields.getOrDefault(name, "")))
                .append('"');
        if (isRequired) {
            body.append(" required");
        }
        body.append("></label>");
    }
}
