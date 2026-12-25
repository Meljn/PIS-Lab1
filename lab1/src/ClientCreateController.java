import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

final class ClientCreateController {
    static final String PATH = "/clients/new";
    private static final Set<String> REQUIRED_FIELDS =
            Set.of("lastName", "firstName", "phone", "country", "city", "address");
    private final ClientStore repository;
    private final boolean agency;

    ClientCreateController(ClientStore repository, boolean agency) {
        this.repository = repository;
        this.agency = agency;
    }

    void handle(HttpExchange exchange, ClientListQuery query) throws IOException {
        switch (exchange.getRequestMethod()) {
            case "GET" -> showForm(exchange, query, 200, Map.of(), null);
            case "POST" -> save(exchange, query);
            default -> {
                exchange.getResponseHeaders().set("Allow", "GET, POST");
                HtmlResponse.send(
                        exchange, 405, ClientHtmlView.message("Метод не поддерживается", agency));
            }
        }
    }

    private void save(HttpExchange exchange, ClientListQuery query) throws IOException {
        FormInput input = FormInput.read(exchange);
        if (input.error() != null) {
            if (input.status() == 403 || input.status() == 415) {
                HtmlResponse.send(
                        exchange, input.status(), ClientHtmlView.message(input.error(), agency));
            } else {
                showForm(exchange, query, input.status(), input.fields(), input.error());
            }
            return;
        }

        Map<String, String> fields = input.fields();
        String middleName = fields.getOrDefault("middleName", "");
        Client client;
        try {
            client =
                    Client.createDraft(
                            fields.get("lastName"),
                            fields.get("firstName"),
                            middleName.isEmpty() ? null : middleName,
                            fields.get("phone"),
                            fields.get("country"),
                            fields.get("city"),
                            fields.get("address"));
        } catch (IllegalArgumentException e) {
            showForm(exchange, query, 422, fields, e.getMessage());
            return;
        }

        try {
            repository.addAndSave(client);
        } catch (ArithmeticException e) {
            showForm(exchange, query, 409, fields, "Свободный ID клиента закончился.");
            return;
        } catch (IOException e) {
            System.err.println("Ошибка записи клиентов: " + e.getMessage());
            showForm(exchange, query, 500, fields, "Не удалось сохранить клиента в файл.");
            return;
        }

        HtmlResponse.redirect(exchange, query.returnToList(repository));
    }

    private void showForm(
            HttpExchange exchange,
            ClientListQuery query,
            int status,
            Map<String, String> fields,
            String error)
            throws IOException {
        HtmlResponse.send(
                exchange,
                status,
                ClientFormView.form(
                        "Новый клиент",
                        query.href(PATH),
                        query.href("/"),
                        fields,
                        REQUIRED_FIELDS,
                        error,
                        agency));
    }
}
