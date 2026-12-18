import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

final class ClientCreateController {
    static final String PATH = "/clients/new";
    private static final Set<String> REQUIRED_FIELDS =
            Set.of("lastName", "firstName", "phone", "country", "city", "address");
    private final ClientFileRepository repository;

    ClientCreateController(ClientFileRepository repository) {
        this.repository = repository;
    }

    void handle(HttpExchange exchange, int page) throws IOException {
        switch (exchange.getRequestMethod()) {
            case "GET" -> showForm(exchange, page, 200, Map.of(), null);
            case "POST" -> save(exchange, page);
            default -> {
                exchange.getResponseHeaders().set("Allow", "GET, POST");
                HtmlResponse.send(exchange, 405, ClientHtmlView.message("Метод не поддерживается"));
            }
        }
    }

    private void save(HttpExchange exchange, int page) throws IOException {
        ClientFormInput input = ClientFormInput.read(exchange);
        if (input.error() != null) {
            if (input.status() == 403 || input.status() == 415) {
                HtmlResponse.send(exchange, input.status(), ClientHtmlView.message(input.error()));
            } else {
                showForm(exchange, page, input.status(), input.fields(), input.error());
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
            showForm(exchange, page, 422, fields, e.getMessage());
            return;
        }

        try {
            repository.addAndSave(client);
        } catch (ArithmeticException e) {
            showForm(exchange, page, 409, fields, "Свободный ID клиента закончился.");
            return;
        } catch (IOException e) {
            System.err.println("Ошибка записи клиентов: " + e.getMessage());
            showForm(exchange, page, 500, fields, "Не удалось сохранить клиента в файл.");
            return;
        }

        HtmlResponse.redirect(exchange, listLink(page));
    }

    private static String listLink(int page) {
        return "/?page=" + page;
    }

    private static void showForm(
            HttpExchange exchange, int page, int status, Map<String, String> fields, String error)
            throws IOException {
        HtmlResponse.send(
                exchange,
                status,
                ClientFormView.form(
                        "Новый клиент",
                        PATH + "?page=" + page,
                        listLink(page),
                        fields,
                        REQUIRED_FIELDS,
                        error));
    }
}
