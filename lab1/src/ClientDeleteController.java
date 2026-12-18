import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

final class ClientDeleteController {
    static final String PATH_SUFFIX = "/delete";

    private final ClientFileRepository repository;

    ClientDeleteController(ClientFileRepository repository) {
        this.repository = repository;
    }

    void handle(HttpExchange exchange, long id, ClientListQuery query) throws IOException {
        String method = exchange.getRequestMethod();
        if (!method.equals("GET") && !method.equals("POST")) {
            exchange.getResponseHeaders().set("Allow", "GET, POST");
            HtmlResponse.send(exchange, 405, ClientHtmlView.message("Метод не поддерживается"));
            return;
        }

        Client client = repository.getById(id);
        if (client == null) {
            HtmlResponse.send(exchange, 404, ClientHtmlView.message("Клиент не найден"));
            return;
        }

        if (method.equals("GET")) {
            showConfirmation(exchange, client, query, 200, null);
            return;
        }
        delete(exchange, client, query);
    }

    private void delete(HttpExchange exchange, Client client, ClientListQuery query)
            throws IOException {
        ClientFormInput input = ClientFormInput.read(exchange);
        if (input.error() != null) {
            HtmlResponse.send(exchange, input.status(), ClientHtmlView.message(input.error()));
            return;
        }
        if (!"yes".equals(input.fields().get("confirm"))) {
            showConfirmation(exchange, client, query, 400, "Подтвердите удаление клиента.");
            return;
        }

        boolean deleted;
        try {
            deleted = repository.deleteAndSave(client.getClientId());
        } catch (IOException e) {
            System.err.println("Ошибка записи клиентов: " + e.getMessage());
            showConfirmation(exchange, client, query, 500, "Не удалось удалить клиента из файла.");
            return;
        }
        if (!deleted) {
            HtmlResponse.send(exchange, 404, ClientHtmlView.message("Клиент не найден"));
            return;
        }
        HtmlResponse.redirect(exchange, query.returnToList(repository));
    }

    private static void showConfirmation(
            HttpExchange exchange, Client client, ClientListQuery query, int status, String error)
            throws IOException {
        String fullName =
                Stream.of(client.getLastName(), client.getFirstName(), client.getMiddleName())
                        .filter(Objects::nonNull)
                        .collect(Collectors.joining(" "));
        String action = query.href(exchange.getRequestURI().getPath());
        HtmlResponse.send(
                exchange,
                status,
                ClientDeleteView.confirm(
                        action, query.href("/"), client.getClientId(), fullName, error));
    }
}
