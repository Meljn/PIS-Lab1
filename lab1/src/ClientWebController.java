import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

final class ClientWebController implements HttpHandler {
    private static final String DETAILS_PREFIX = "/clients/";
    private final ClientStore repository;
    private final ClientHtmlView view;
    private final ClientCreateController createController;
    private final ClientEditController editController;
    private final ClientDeleteController deleteController;

    ClientWebController(
            ClientStore repository,
            ClientHtmlView view,
            ClientCreateController createController,
            ClientEditController editController,
            ClientDeleteController deleteController) {
        this.repository = repository;
        this.view = view;
        this.createController = createController;
        this.editController = editController;
        this.deleteController = deleteController;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            try {
                dispatch(exchange);
            } catch (RepositoryException e) {
                System.err.println(e.getMessage());
                HtmlResponse.send(
                        exchange, 500, view.message("Ошибка при обращении к базе данных."));
            }
        }
    }

    private void dispatch(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (path.equals(ClientCreateController.PATH)) {
            ClientListQuery query = readQuery(exchange);
            if (query != null) {
                createController.handle(exchange, query);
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
            HtmlResponse.send(exchange, 405, view.message("Метод не поддерживается"));
            return;
        }

        if (path.equals("/")) {
            showList(exchange);
        } else if (path.startsWith(DETAILS_PREFIX)) {
            openDetails(exchange, path.substring(DETAILS_PREFIX.length()));
        } else {
            HtmlResponse.send(exchange, 404, view.message("Страница не найдена"));
        }
    }

    private void showList(HttpExchange exchange) throws IOException {
        ClientListQuery query = readQuery(exchange);
        if (query == null) {
            return;
        }

        ClientRepository selection = query.select(repository);
        int page = query.page();
        int count = selection.getCount();
        int pages = ClientListQuery.pageCount(count);
        if (page > pages) {
            HtmlResponse.send(exchange, 404, view.message("Страница списка не найдена"));
            return;
        }

        List<ClientHtmlView.Row> rows = new ArrayList<>();
        for (ClientShort client : selection.getKNShortList(page, ClientListQuery.PAGE_SIZE)) {
            String href = client.getClientId() > 0 ? DETAILS_PREFIX + client.getClientId() : null;
            String editLink =
                    href == null ? null : query.href(href + ClientEditController.PATH_SUFFIX);
            String deleteLink =
                    href == null ? null : query.href(href + ClientDeleteController.PATH_SUFFIX);
            String detailLink =
                    href == null || (!query.hasSelectionOptions() && page == 1)
                            ? href
                            : query.href(href);
            rows.add(
                    new ClientHtmlView.Row(
                            client.getLastName(),
                            client.getInitials(),
                            client.getPhone(),
                            detailLink,
                            editLink,
                            deleteLink));
        }
        String previous = page > 1 ? query.href("/", page - 1) : null;
        String next = page < pages ? query.href("/", page + 1) : null;
        String addLink = query.href(ClientCreateController.PATH);
        HtmlResponse.send(
                exchange, 200, view.list(rows, count, query, pages, previous, next, addLink));
    }

    private void openDetails(HttpExchange exchange, String pathId) throws IOException {
        long id;
        try {
            id = Long.parseLong(pathId);
        } catch (NumberFormatException e) {
            HtmlResponse.send(exchange, 404, view.message("Клиент не найден"));
            return;
        }

        ClientListQuery query = readQuery(exchange);
        if (query != null) {
            String back = query.hasSelectionOptions() || query.page() > 1 ? query.href("/") : "/";
            new ClientDetailsController(exchange, back, view)
                    .open(new ObservableClientDetails(repository), id);
        }
    }

    private void openClientAction(HttpExchange exchange, String clientPath) throws IOException {
        int separator = clientPath.lastIndexOf('/');
        long id;
        try {
            id = Long.parseLong(clientPath.substring(0, separator));
        } catch (NumberFormatException e) {
            HtmlResponse.send(exchange, 404, view.message("Клиент не найден"));
            return;
        }
        ClientListQuery query = readQuery(exchange);
        if (query == null) {
            return;
        }
        if (clientPath.endsWith(ClientDeleteController.PATH_SUFFIX)) {
            deleteController.handle(exchange, id, query);
        } else {
            editController.handle(exchange, id, query);
        }
    }

    private ClientListQuery readQuery(HttpExchange exchange) throws IOException {
        try {
            return ClientListQuery.parse(exchange.getRequestURI().getRawQuery());
        } catch (IllegalArgumentException e) {
            HtmlResponse.send(exchange, 400, view.message("Некорректные параметры списка"));
            return null;
        }
    }
}
