import java.util.Map;

final class ClientCreateView {
    private ClientCreateView() {}

    static String form(String action, String back, Map<String, String> fields, String error) {
        StringBuilder body = new StringBuilder("<header><h1>Новый клиент</h1></header>");
        if (error != null) {
            body.append("<p class=\"form-error\" role=\"alert\">")
                    .append(ClientHtmlView.escape(error))
                    .append("</p>");
        }
        body.append("<form class=\"panel client-form\" method=\"post\" action=\"")
                .append(ClientHtmlView.escape(action))
                .append("\">");
        appendInput(body, fields, "lastName", "Фамилия", "text", true);
        appendInput(body, fields, "firstName", "Имя", "text", true);
        appendInput(body, fields, "middleName", "Отчество", "text", false);
        appendInput(body, fields, "phone", "Телефон", "tel", true);
        appendInput(body, fields, "country", "Страна", "text", true);
        appendInput(body, fields, "city", "Город", "text", true);
        appendInput(body, fields, "address", "Адрес", "text", true);
        body.append(
                        "<div class=\"form-actions\"><button type=\"submit\" class=\"button\">Сохранить</button>")
                .append("<a href=\"")
                .append(ClientHtmlView.escape(back))
                .append("\">Отмена</a></div></form>");
        return ClientHtmlView.document("Новый клиент", body.toString());
    }

    private static void appendInput(
            StringBuilder body,
            Map<String, String> fields,
            String name,
            String label,
            String type,
            boolean required) {
        body.append("<label class=\"form-field\"><span>").append(label);
        if (!required) {
            body.append(" <span class=\"optional\">(необязательно)</span>");
        }
        body.append("</span><input type=\"")
                .append(type)
                .append("\" name=\"")
                .append(name)
                .append("\" value=\"")
                .append(ClientHtmlView.escape(fields.getOrDefault(name, "")))
                .append('"');
        if (required) {
            body.append(" required");
        }
        body.append("></label>");
    }
}
