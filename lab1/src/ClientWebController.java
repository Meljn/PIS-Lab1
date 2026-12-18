import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

final class ClientWebController implements HttpHandler {
    private static final String DETAILS_PREFIX = "/clients/";
    private static final int PAGE_SIZE = 10;

    private final ClientRepository repository;
    private final ClientCreateController createController;
    private final ClientEditController editController;
    private final ClientDeleteController deleteController;

    ClientWebController(
            ClientRepository repository,
            ClientCreateController createController,
            ClientEditController editController,
            ClientDeleteController deleteController) {
        this.repository = repository;
        this.createController = createController;
        this.editController = editController;
        this.deleteController = deleteController;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            String path = exchange.getRequestURI().getPath();
            if (path.equals(ClientCreateController.PATH)) {
                int page = readRequestedPage(exchange);
                if (page > 0) {
                    createController.handle(exchange, page);
                }
                return;
            }
            if (path.startsWith(DETAILS_PREFIX)) {
                String clientPath = path.substring(DETAILS_PREFIX.length());
                if (clientPath.endsWith(ClientEditController.PATH_SUFFIX)
                        || clientPath.endsWith(ClientDeleteController.PATH_SUFFIX)) {
                    openClientAction(exchange, clientPath);
                    return;
                }
            }
            if (!exchange.getRequestMethod().equals("GET")) {
                exchange.getResponseHeaders().set("Allow", "GET");
                HtmlResponse.send(exchange, 405, ClientHtmlView.message("Метод не поддерживается"));
                return;
            }

            if (path.equals("/")) {
                showList(exchange);
            } else if (path.startsWith(DETAILS_PREFIX)) {
                openDetails(exchange, path.substring(DETAILS_PREFIX.length()));
            } else {
                HtmlResponse.send(exchange, 404, ClientHtmlView.message("Страница не найдена"));
            }
        }
    }

    private void showList(HttpExchange exchange) throws IOException {
        int page = readRequestedPage(exchange);
        if (page == 0) {
            return;
        }

        int count = repository.getCount();
        int pages = Math.max(1, (int) ((count + (long) PAGE_SIZE - 1) / PAGE_SIZE));
        if (page > pages) {
            HtmlResponse.send(exchange, 404, ClientHtmlView.message("Страница списка не найдена"));
            return;
        }

        List<ClientHtmlView.Row> rows = new ArrayList<>();
        for (ClientShort client : repository.getKNShortList(page, PAGE_SIZE)) {
            String href = client.getClientId() > 0 ? DETAILS_PREFIX + client.getClientId() : null;
            String editLink =
                    href == null ? null : href + ClientEditController.PATH_SUFFIX + "?page=" + page;
            String deleteLink =
                    href == null
                            ? null
                            : href + ClientDeleteController.PATH_SUFFIX + "?page=" + page;
            rows.add(
                    new ClientHtmlView.Row(
                            client.getLastName(),
                            client.getInitials(),
                            client.getPhone(),
                            href,
                            editLink,
                            deleteLink));
        }
        String previous = page > 1 ? "/?page=" + (page - 1) : null;
        String next = page < pages ? "/?page=" + (page + 1) : null;
        String addLink = ClientCreateController.PATH + "?page=" + page;
        HtmlResponse.send(
                exchange,
                200,
                ClientHtmlView.list(rows, count, page, pages, previous, next, addLink));
    }

    private void openDetails(HttpExchange exchange, String pathId) throws IOException {
        long id;
        try {
            id = Long.parseLong(pathId);
        } catch (NumberFormatException e) {
            HtmlResponse.send(exchange, 404, ClientHtmlView.message("Клиент не найден"));
            return;
        }

        new ClientDetailsController(exchange).open(new ObservableClientDetails(repository), id);
    }

    private void openClientAction(HttpExchange exchange, String clientPath) throws IOException {
        int separator = clientPath.lastIndexOf('/');
        long id;
        try {
            id = Long.parseLong(clientPath.substring(0, separator));
        } catch (NumberFormatException e) {
            HtmlResponse.send(exchange, 404, ClientHtmlView.message("Клиент не найден"));
            return;
        }
        int page = readRequestedPage(exchange);
        if (page == 0) {
            return;
        }
        if (clientPath.endsWith(ClientDeleteController.PATH_SUFFIX)) {
            deleteController.handle(exchange, id, page, PAGE_SIZE);
        } else {
            editController.handle(exchange, id, page);
        }
    }

    private static int readRequestedPage(HttpExchange exchange) throws IOException {
        try {
            return readPage(exchange.getRequestURI().getRawQuery());
        } catch (IllegalArgumentException e) {
            HtmlResponse.send(
                    exchange, 400, ClientHtmlView.message("Укажите положительный номер страницы"));
            return 0;
        }
    }

    private static int readPage(String query) {
        if (query == null) {
            return 1;
        }
        if (!query.startsWith("page=")) {
            throw new IllegalArgumentException("Ожидался параметр page.");
        }
        int page = Integer.parseInt(query.substring("page=".length()));
        if (page < 1) {
            throw new IllegalArgumentException("Номер страницы должен быть положительным.");
        }
        return page;
    }
}
