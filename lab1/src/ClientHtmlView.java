import java.util.List;

final class ClientHtmlView {
    record Row(String lastName, String initials, String phone, String href) {}

    record Field(String label, String value) {}

    private static final String DOCUMENT =
            """
            <!doctype html>
            <html lang="ru">
            <head>
              <meta charset="UTF-8">
              <meta name="viewport" content="width=device-width, initial-scale=1">
              <title>%s</title>
              <style>
                :root {
                  color-scheme: light;
                  font-family: system-ui, sans-serif;
                  color: #192b3a;
                  background: #f3f6f7;
                }
                * { box-sizing: border-box; }
                body { margin: 0; }
                main { max-width: 880px; margin: 0 auto; padding: 48px 24px; }
                header { margin-bottom: 24px; }
                h1 { font-size: clamp(2rem, 5vw, 2.8rem); margin: 0 0 12px; }
                p { margin: 0; color: #465e6e; }
                a { color: #075e57; text-underline-offset: .2em; }
                a:hover { color: #003e39; }
                a:focus-visible { outline: 2px solid #075e57; outline-offset: 3px; }
                .panel {
                  border: 1px solid #dae3e7;
                  border-radius: 12px;
                  overflow: auto;
                  background: #fff;
                }
                table { width: 100%%; border-collapse: collapse; }
                th, td { padding: 16px 20px; text-align: left; }
                th { background: #e8f0f2; font-weight: 650; }
                td { border-top: 1px solid #e6ecee; }
                td.phone { white-space: nowrap; font-variant-numeric: tabular-nums; }
                .empty { padding: 20px; }
                nav { display: flex; flex-wrap: wrap; align-items: center; gap: 16px; margin-top: 20px; }
                .back { display: inline-block; margin-bottom: 16px; }
                dl {
                  display: grid;
                  grid-template-columns: minmax(100px, 1fr) 3fr;
                  gap: 12px 20px;
                  margin: 0;
                  padding: 20px;
                }
                dt { color: #465e6e; }
                dd { margin: 0; overflow-wrap: anywhere; }
                @media (max-width: 480px) {
                  main { padding: 28px 14px; }
                  th, td { padding: 12px 9px; }
                  dl { gap: 12px; padding: 16px; }
                }
              </style>
            </head>
            <body><main>%s</main></body>
            </html>
            """;

    private ClientHtmlView() {}

    static String list(
            List<Row> rows, int count, int page, int pages, String previous, String next) {
        StringBuilder body =
                new StringBuilder("<header><h1>Клиенты</h1><p>Всего записей: ")
                        .append(count)
                        .append("</p></header><div class=\"panel\">");
        if (rows.isEmpty()) {
            body.append("<p class=\"empty\">Список клиентов пуст.</p>");
        } else {
            body.append(
                    """
                    <table>
                    <thead><tr><th scope="col">Фамилия</th><th scope="col">Инициалы</th><th scope="col">Телефон</th></tr></thead>
                    <tbody>
                    """);
            for (Row row : rows) {
                String lastName = text(row.lastName());
                if (row.href() != null) {
                    lastName =
                            "<a target=\"_blank\" rel=\"noopener\" href=\""
                                    + escape(row.href())
                                    + "\">"
                                    + lastName
                                    + "</a>";
                }
                body.append("<tr><td>")
                        .append(lastName)
                        .append("</td><td>")
                        .append(text(row.initials()))
                        .append("</td><td class=\"phone\">")
                        .append(text(row.phone()))
                        .append("</td></tr>");
            }
            body.append("</tbody></table>");
        }
        body.append("</div><nav aria-label=\"Страницы списка\">");
        appendLink(body, previous, "Назад");
        body.append("<span>Страница ").append(page).append(" из ").append(pages).append("</span>");
        appendLink(body, next, "Дальше");
        body.append("</nav>");
        return DOCUMENT.formatted("Клиенты", body);
    }

    static String details(List<Field> fields) {
        StringBuilder body =
                new StringBuilder(
                        """
                        <a class="back" href="/">← К списку клиентов</a>
                        <header><h1>Карточка клиента</h1></header>
                        <dl class="panel">
                        """);
        for (Field field : fields) {
            body.append("<dt>")
                    .append(escape(field.label()))
                    .append("</dt><dd>")
                    .append(text(field.value()))
                    .append("</dd>");
        }
        body.append("</dl>");
        return DOCUMENT.formatted("Карточка клиента", body);
    }

    static String message(String heading) {
        String title = escape(heading);
        return DOCUMENT.formatted(
                title, "<h1>" + title + "</h1><a href=\"/\">К списку клиентов</a>");
    }

    private static void appendLink(StringBuilder body, String href, String label) {
        if (href != null) {
            body.append("<a href=\"")
                    .append(escape(href))
                    .append("\">")
                    .append(label)
                    .append("</a>");
        }
    }

    private static String text(String value) {
        return value == null || value.isBlank() ? "—" : escape(value);
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
