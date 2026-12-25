import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class AgencyController<T> implements HttpHandler {
    private static final Pattern ITEM = Pattern.compile("/([1-9][0-9]*)(/edit|/delete)?");
    private final AgencySection<T> section;
    private final AgencyPage page;

    AgencyController(AgencySection<T> section) {
        this.section = section;
        this.page = section.page();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            try {
                route(exchange);
            } catch (RepositoryException e) {
                System.err.println(e.getMessage());
                error(exchange, 500, "Ошибка при обращении к базе данных.");
            }
        }
    }

    private void route(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (!path.startsWith(page.path)) {
            missing(exchange);
            return;
        }
        String suffix = path.substring(page.path.length());
        boolean get = exchange.getRequestMethod().equals("GET");
        boolean post = exchange.getRequestMethod().equals("POST");
        if (suffix.isEmpty() || suffix.equals("/")) {
            if (get) {
                HtmlResponse.send(exchange, 200, section.list());
            } else {
                unsupported(exchange, "GET");
            }
            return;
        }
        Matcher match = ITEM.matcher(suffix);
        long id = 0;
        T item = null;
        String action = "/new";
        if (!suffix.equals("/new")) {
            if (!match.matches()) {
                missing(exchange);
                return;
            }
            try {
                id = Long.parseLong(match.group(1));
            } catch (NumberFormatException e) {
                missing(exchange);
                return;
            }
            item = section.find(id);
            if (item == null) {
                missing(exchange);
                return;
            }
            action = match.group(2);
        }

        if (action == null) {
            if (get) {
                HtmlResponse.send(exchange, 200, section.details(item));
            } else {
                unsupported(exchange, "GET");
            }
        } else if (!get && !post) {
            unsupported(exchange, "GET, POST");
        } else if (get) {
            if (action.equals("/delete")) {
                confirm(exchange, id, item, 200, null);
            } else {
                form(exchange, id, item, null, 200, null);
            }
        } else {
            submit(exchange, id, item, action);
        }
    }

    private void submit(HttpExchange exchange, long id, T item, String action) throws IOException {
        FormInput input = FormInput.read(exchange);
        if (input.error() != null) {
            error(exchange, input.status(), input.error());
            return;
        }
        if (action.equals("/delete")) {
            delete(exchange, id, item, input.fields().get("confirm"));
            return;
        }
        long savedId;
        try {
            savedId = section.save(id, input.fields());
        } catch (IllegalArgumentException e) {
            form(exchange, id, item, input.fields(), 422, e.getMessage());
            return;
        } catch (RepositoryException e) {
            if (!e.referenceConflict()) {
                throw e;
            }
            form(
                    exchange,
                    id,
                    item,
                    input.fields(),
                    409,
                    "Связанная запись удалена. Обновите выбор.");
            return;
        }
        if (savedId == 0) {
            missing(exchange);
            return;
        }
        HtmlResponse.redirect(exchange, page.item(savedId));
    }

    private void delete(HttpExchange exchange, long id, T item, String confirmation)
            throws IOException {
        if (!"yes".equals(confirmation)) {
            confirm(exchange, id, item, 400, "Подтвердите удаление.");
            return;
        }
        try {
            if (!section.delete(id)) {
                missing(exchange);
                return;
            }
        } catch (RepositoryException e) {
            if (!e.referenceConflict()) {
                throw e;
            }
            confirm(exchange, id, item, 409, section.deletionConflict());
            return;
        }
        HtmlResponse.redirect(exchange, page.path);
    }

    private void form(
            HttpExchange exchange,
            long id,
            T item,
            Map<String, String> values,
            int status,
            String error)
            throws IOException {
        AgencyFormView view = section.form(item, values);
        HtmlResponse.send(exchange, status, view.render(page, id, error));
    }

    private void confirm(HttpExchange exchange, long id, T item, int status, String error)
            throws IOException {
        HtmlResponse.send(
                exchange, status, AgencyView.confirm(page, id, section.title(item), error));
    }

    private void unsupported(HttpExchange exchange, String allow) throws IOException {
        exchange.getResponseHeaders().set("Allow", allow);
        error(exchange, 405, "Метод не поддерживается");
    }

    private void missing(HttpExchange exchange) throws IOException {
        error(exchange, 404, "Запись не найдена");
    }

    private void error(HttpExchange exchange, int status, String message) throws IOException {
        HtmlResponse.send(exchange, status, AgencyView.error(page, message));
    }
}
