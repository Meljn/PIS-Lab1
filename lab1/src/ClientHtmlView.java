import java.util.List;

final class ClientHtmlView {
    record Row(
            String lastName,
            String initials,
            String phone,
            String href,
            String editLink,
            String deleteLink) {}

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
                .list-header { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 16px; }
                .list-options {
                  display: flex;
                  flex-wrap: wrap;
                  align-items: end;
                  gap: 12px;
                  margin-bottom: 16px;
                }
                .list-options label { flex: 1 1 180px; max-width: 280px; }
                .list-options a { padding-block: 10px; }
                .button {
                  display: inline-block;
                  padding: 10px 16px;
                  border: 1px solid #075e57;
                  border-radius: 8px;
                  background: #075e57;
                  color: #fff;
                  font: inherit;
                  font-weight: 650;
                  text-decoration: none;
                  cursor: pointer;
                }
                .button:hover { background: #003e39; color: #fff; }
                .button-danger { background: #9c2a2a; border-color: #9c2a2a; }
                .button-danger:hover { background: #7d1e1e; }
                .delete-link { color: #9c2a2a; }
                .delete-link:hover { color: #7d1e1e; }
                .row-actions { display: flex; flex-wrap: wrap; gap: 8px 14px; }
                dialog {
                  padding: 0;
                  width: min(690px, calc(100%% - 24px));
                  max-height: calc(100dvh - 24px);
                  border: 1px solid #dae3e7;
                  border-radius: 12px;
                  box-shadow: 0 16px 48px #192b3a26;
                }
                dialog::backdrop { background: #192b3a66; }
                dialog > form { display: flex; justify-content: flex-end; padding: 8px 12px; }
                .close {
                  border: 0;
                  background: transparent;
                  padding: 4px 10px;
                  cursor: pointer;
                  color: #465e6e;
                  font: inherit;
                }
                dialog iframe {
                  display: block;
                  width: 100%%;
                  height: min(650px, calc(100dvh - 70px));
                  border: 0;
                }
                .confirm-dialog { width: min(560px, calc(100%% - 24px)); }
                .confirm-dialog iframe { height: min(365px, calc(100dvh - 70px)); }
                .client-form { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 16px; padding: 20px; }
                .form-field { display: grid; gap: 6px; font-weight: 550; }
                .form-field input, .form-field select {
                  min-width: 0;
                  padding: 9px 10px;
                  border: 1px solid #abbfc7;
                  border-radius: 6px;
                  color: #192b3a;
                  background: #fff;
                  font: inherit;
                }
                .form-actions { display: flex; align-items: center; gap: 16px; grid-column: 1 / -1; }
                .delete-form { padding: 20px; }
                .delete-form .form-actions { margin-top: 20px; }
                .form-error { padding: 12px 16px; color: #852924; background: #fbecea; margin-bottom: 16px; }
                .optional { color: #465e6e; font-weight: 400; }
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
                  .client-form { grid-template-columns: 1fr; padding: 16px; }
                }
              </style>
            </head>
            <body><main>%s</main></body>
            </html>
            """;

    private static final String CLIENT_DIALOG =
            """
            <dialog id="client-dialog" aria-label="Форма клиента">
              <form method="dialog"><button class="close">Закрыть</button></form>
              <iframe title="Форма клиента"></iframe>
            </dialog>
            <script>
              const dialog = document.getElementById('client-dialog');
              const frame = dialog.querySelector('iframe');
              let returnUrl = null;
              document.querySelectorAll('a[data-client-form]').forEach(link => {
                link.addEventListener('click', event => {
                  event.preventDefault();
                  returnUrl = null;
                  dialog.classList.toggle('confirm-dialog', link.hasAttribute('data-confirm'));
                  dialog.setAttribute('aria-label', link.dataset.clientForm);
                  frame.title = link.dataset.clientForm;
                  frame.src = link.href;
                  dialog.showModal();
                });
              });
              frame.addEventListener('load', () => {
                if (dialog.open && frame.contentWindow.location.pathname === '/') {
                  returnUrl = frame.contentWindow.location.href;
                  dialog.close();
                }
              });
              dialog.addEventListener('close', () => {
                if (returnUrl === null) {
                  window.location.reload();
                } else {
                  window.location.replace(returnUrl);
                }
              });
            </script>
            """;

    private ClientHtmlView() {}

    static String list(
            List<Row> rows,
            int count,
            ClientListQuery query,
            int pages,
            String previous,
            String next,
            String addLink) {
        boolean filtered = !query.prefix().isEmpty();
        StringBuilder body =
                new StringBuilder("<header class=\"list-header\"><div><h1>Клиенты</h1><p>")
                        .append(filtered ? "Найдено записей: " : "Всего записей: ")
                        .append(count)
                        .append("</p></div><a id=\"add-client\" class=\"button\" href=\"")
                        .append(escape(addLink))
                        .append(
                                "\" data-client-form=\"Добавление клиента\">Добавить клиента</a></header>");
        appendListOptions(body, query);
        body.append("<div class=\"panel\">");
        if (rows.isEmpty()) {
            body.append("<p class=\"empty\">")
                    .append(
                            filtered
                                    ? "Нет клиентов с таким началом фамилии."
                                    : "Список клиентов пуст.")
                    .append("</p>");
        } else {
            body.append(
                    """
                    <table>
                    <thead><tr><th scope="col">Фамилия</th><th scope="col">Инициалы</th><th scope="col">Телефон</th><th scope="col">Действия</th></tr></thead>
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
                        .append("</td><td><div class=\"row-actions\">");
                if (row.editLink() != null) {
                    body.append("<a data-client-form=\"Редактирование клиента\" href=\"")
                            .append(escape(row.editLink()))
                            .append("\">Редактировать</a>");
                }
                if (row.deleteLink() != null) {
                    body.append(
                                    "<a class=\"delete-link\" data-client-form=\"Удаление клиента\" data-confirm href=\"")
                            .append(escape(row.deleteLink()))
                            .append("\">Удалить</a>");
                }
                body.append("</div></td></tr>");
            }
            body.append("</tbody></table>");
        }
        body.append("</div><nav aria-label=\"Страницы списка\">");
        appendLink(body, previous, "Назад");
        body.append("<span>Страница ")
                .append(query.page())
                .append(" из ")
                .append(pages)
                .append("</span>");
        appendLink(body, next, "Дальше");
        body.append("</nav>").append(CLIENT_DIALOG);
        return document("Клиенты", body.toString());
    }

    private static void appendListOptions(StringBuilder body, ClientListQuery query) {
        body.append(
                """
                <form class="list-options" method="get" action="/">
                  <label class="form-field">Начало фамилии<input type="search" name="prefix" value="%s" placeholder="Например, См"></label>
                  <label class="form-field">Сортировка<select name="sort">
                """
                        .formatted(escape(query.prefix())));
        appendSortOption(body, query.sort(), ClientSort.DEFAULT, "Как в файле");
        appendSortOption(body, query.sort(), ClientSort.LAST_NAME_ASC, "По фамилии (А–Я)");
        appendSortOption(body, query.sort(), ClientSort.LAST_NAME_DESC, "По фамилии (Я–А)");
        appendSortOption(body, query.sort(), ClientSort.BY_ID, "По ID");
        body.append("</select></label><button class=\"button\" type=\"submit\">Применить</button>");
        if (query.hasSelectionOptions()) {
            body.append("<a href=\"/\">Сбросить</a>");
        }
        body.append("</form>");
    }

    private static void appendSortOption(
            StringBuilder body, ClientSort current, ClientSort option, String label) {
        body.append("<option value=\"").append(option.name()).append('"');
        if (current == option) {
            body.append(" selected");
        }
        body.append('>').append(label).append("</option>");
    }

    static String details(List<Field> fields, String back) {
        StringBuilder body =
                new StringBuilder(
                        """
                        <a class="back" href="%s">← К списку клиентов</a>
                        <header><h1>Карточка клиента</h1></header>
                        <dl class="panel">
                        """
                                .formatted(escape(back)));
        for (Field field : fields) {
            body.append("<dt>")
                    .append(escape(field.label()))
                    .append("</dt><dd>")
                    .append(text(field.value()))
                    .append("</dd>");
        }
        body.append("</dl>");
        return document("Карточка клиента", body.toString());
    }

    static String message(String heading) {
        String title = escape(heading);
        return document(heading, "<h1>" + title + "</h1><a href=\"/\">К списку клиентов</a>");
    }

    static String document(String title, String body) {
        return DOCUMENT.formatted(escape(title), body);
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

    static String escape(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
