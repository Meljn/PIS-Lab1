import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

final class ClientCreateController {
    static final String PATH = "/clients/new";
    private static final int MAX_FORM_BYTES = 16_384;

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
        if ("cross-site".equals(exchange.getRequestHeaders().getFirst("Sec-Fetch-Site"))) {
            HtmlResponse.send(
                    exchange, 403, ClientHtmlView.message("Откройте форму со страницы клиентов"));
            return;
        }
        String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
        if (contentType == null
                || !contentType
                        .split(";", 2)[0]
                        .strip()
                        .equalsIgnoreCase("application/x-www-form-urlencoded")) {
            HtmlResponse.send(exchange, 415, ClientHtmlView.message("Ожидались данные формы"));
            return;
        }
        byte[] body = exchange.getRequestBody().readNBytes(MAX_FORM_BYTES + 1);
        if (body.length > MAX_FORM_BYTES) {
            showForm(exchange, page, 413, Map.of(), "Данные формы слишком длинные.");
            return;
        }

        Map<String, String> fields;
        try {
            fields = decodeForm(new String(body, StandardCharsets.UTF_8));
        } catch (IllegalArgumentException e) {
            showForm(exchange, page, 400, Map.of(), "Не удалось прочитать данные формы.");
            return;
        }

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

        exchange.getResponseHeaders().set("Location", listLink(page));
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(303, -1);
    }

    private static Map<String, String> decodeForm(String body) {
        Map<String, String> fields = new HashMap<>();
        for (String part : body.split("&")) {
            String[] pair = part.split("=", 2);
            if (pair.length == 2) {
                fields.put(
                        URLDecoder.decode(pair[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(pair[1], StandardCharsets.UTF_8).strip());
            }
        }
        return fields;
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
                ClientCreateView.form(PATH + "?page=" + page, listLink(page), fields, error));
    }
}
