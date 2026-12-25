import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

final class ClientEditController {
    static final String PATH_SUFFIX = "/edit";

    private final ClientStore repository;
    private final boolean agency;

    ClientEditController(ClientStore repository, boolean agency) {
        this.repository = repository;
        this.agency = agency;
    }

    void handle(HttpExchange exchange, long id, ClientListQuery query) throws IOException {
        String method = exchange.getRequestMethod();
        if (!method.equals("GET") && !method.equals("POST")) {
            exchange.getResponseHeaders().set("Allow", "GET, POST");
            HtmlResponse.send(
                    exchange, 405, ClientHtmlView.message("Метод не поддерживается", agency));
            return;
        }

        Client client = repository.getById(id);
        if (client == null) {
            HtmlResponse.send(exchange, 404, ClientHtmlView.message("Клиент не найден", agency));
            return;
        }
        Map<String, String> original = valuesOf(client);
        Set<String> required = new HashSet<>(original.keySet());
        required.remove("middleName");

        if (method.equals("GET")) {
            showForm(exchange, query, 200, original, required, null);
            return;
        }
        save(exchange, client, query, required);
    }

    private void save(
            HttpExchange exchange, Client client, ClientListQuery query, Set<String> required)
            throws IOException {
        FormInput input = FormInput.read(exchange);
        if (input.error() != null) {
            if (input.status() == 403 || input.status() == 415) {
                HtmlResponse.send(
                        exchange, input.status(), ClientHtmlView.message(input.error(), agency));
            } else {
                showForm(exchange, query, input.status(), input.fields(), required, input.error());
            }
            return;
        }

        Map<String, String> fields = input.fields();
        try {
            applyFields(client, fields);
        } catch (IllegalArgumentException e) {
            showForm(exchange, query, 422, fields, required, e.getMessage());
            return;
        }

        try {
            if (!repository.replaceAndSave(client.getClientId(), client)) {
                HtmlResponse.send(
                        exchange, 404, ClientHtmlView.message("Клиент не найден", agency));
                return;
            }
        } catch (IOException e) {
            System.err.println("Ошибка записи клиентов: " + e.getMessage());
            showForm(
                    exchange,
                    query,
                    500,
                    fields,
                    required,
                    "Не удалось сохранить изменения в файл.");
            return;
        }
        HtmlResponse.redirect(exchange, query.returnToList(repository));
    }

    private static void applyFields(Client client, Map<String, String> fields) {
        applyField(fields.get("lastName"), client.getLastName(), client::setLastName);
        applyField(fields.get("firstName"), client.getFirstName(), client::setFirstName);
        String middleName = fields.getOrDefault("middleName", "");
        client.setMiddleName(middleName.isEmpty() ? null : middleName);
        applyField(fields.get("phone"), client.getPhone(), client::setPhone);
        applyField(fields.get("country"), client.getCountry(), client::setCountry);
        applyField(fields.get("city"), client.getCity(), client::setCity);
        applyField(fields.get("address"), client.getAddress(), client::setAddress);
    }

    private static void applyField(String value, String original, Consumer<String> setter) {
        // Пустое поле из старой записи можно оставить пустым.
        if (original != null || (value != null && !value.isEmpty())) {
            setter.accept(value);
        }
    }

    private static Map<String, String> valuesOf(Client client) {
        Map<String, String> fields = new HashMap<>();
        fields.put("lastName", client.getLastName());
        fields.put("firstName", client.getFirstName());
        fields.put("middleName", client.getMiddleName());
        fields.put("phone", client.getPhone());
        fields.put("country", client.getCountry());
        fields.put("city", client.getCity());
        fields.put("address", client.getAddress());
        fields.values().removeIf(Objects::isNull);
        return fields;
    }

    private void showForm(
            HttpExchange exchange,
            ClientListQuery query,
            int status,
            Map<String, String> fields,
            Set<String> required,
            String error)
            throws IOException {
        String action = query.href(exchange.getRequestURI().getPath());
        HtmlResponse.send(
                exchange,
                status,
                ClientFormView.form(
                        "Редактирование клиента",
                        action,
                        query.href("/"),
                        fields,
                        required,
                        error,
                        agency));
    }
}
