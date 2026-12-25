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

    private final boolean agency;

    ClientHtmlView(boolean agency) {
        this.agency = agency;
    }

    String list(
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
                        .append(HtmlPage.escape(addLink))
                        .append(
                                "\" data-client-form=\"Добавление клиента\">Добавить клиента</a></header>");
        appendListOptions(body, query);
        body.append("<div class=\"panel\">");
        if (rows.isEmpty()) {
            body.append("<p class=\"empty\">")
                    .append(
                            filtered
                                    ? "Нет клиентов с таким началом фамилии."
                                    : agency ? AgencyPage.CLIENTS.empty : "Список клиентов пуст.")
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
                                    + HtmlPage.escape(row.href())
                                    + "\">"
                                    + lastName
                                    + "</a>";
                }
                body.append("<tr><td>")
                        .append(lastName)
                        .append("</td><td data-label=\"Инициалы\">")
                        .append(text(row.initials()))
                        .append("</td><td class=\"phone\" data-label=\"Телефон\">")
                        .append(text(row.phone()))
                        .append("</td><td><div class=\"row-actions\">");
                if (row.editLink() != null) {
                    body.append("<a data-client-form=\"Редактирование клиента\" href=\"")
                            .append(HtmlPage.escape(row.editLink()))
                            .append("\">Редактировать</a>");
                }
                if (row.deleteLink() != null) {
                    body.append(
                                    "<a class=\"delete-link\" data-client-form=\"Удаление клиента\" data-confirm href=\"")
                            .append(HtmlPage.escape(row.deleteLink()))
                            .append("\">Удалить</a>");
                }
                body.append("</div></td></tr>");
            }
            body.append("</tbody></table>");
        }
        body.append("</div>");
        if (!agency || pages > 1) {
            body.append("<nav class=\"pagination\" aria-label=\"Страницы списка\">");
            appendLink(body, previous, "Назад");
            body.append("<span>Страница ")
                    .append(query.page())
                    .append(" из ")
                    .append(pages)
                    .append("</span>");
            appendLink(body, next, "Дальше");
            body.append("</nav>");
        }
        body.append(CLIENT_DIALOG);
        return agency
                ? AgencyView.page(AgencyPage.CLIENTS, "Клиенты", body.toString())
                : HtmlPage.document("Клиенты", body.toString());
    }

    private void appendListOptions(StringBuilder body, ClientListQuery query) {
        body.append(
                """
                <form class="list-options" method="get" action="/">
                  <label class="form-field">Начало фамилии<input type="search" name="prefix" value="%s" placeholder="Например, См"></label>
                  <label class="form-field">Сортировка<select name="sort">
                """
                        .formatted(HtmlPage.escape(query.prefix())));
        appendSortOption(
                body, query.sort(), ClientSort.DEFAULT, agency ? "По умолчанию" : "Как в файле");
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

    String details(List<Field> fields, String back) {
        StringBuilder body =
                new StringBuilder(
                        """
                        <a class="back" href="%s">← К списку клиентов</a>
                        <header><h1>Карточка клиента</h1></header>
                        <dl class="panel">
                        """
                                .formatted(HtmlPage.escape(back)));
        for (Field field : fields) {
            body.append("<dt>")
                    .append(HtmlPage.escape(field.label()))
                    .append("</dt><dd>")
                    .append(text(field.value()))
                    .append("</dd>");
        }
        body.append("</dl>");
        return agency
                ? AgencyView.page(AgencyPage.CLIENTS, "Карточка клиента", body.toString())
                : HtmlPage.document("Карточка клиента", body.toString());
    }

    String message(String heading) {
        return message(heading, agency);
    }

    static String message(String heading, boolean agency) {
        if (agency) {
            return AgencyView.error(AgencyPage.CLIENTS, heading);
        }
        return HtmlPage.document(
                heading,
                "<h1>" + HtmlPage.escape(heading) + "</h1><a href=\"/\">К списку клиентов</a>");
    }

    private static void appendLink(StringBuilder body, String href, String label) {
        if (href != null) {
            body.append("<a href=\"")
                    .append(HtmlPage.escape(href))
                    .append("\">")
                    .append(label)
                    .append("</a>");
        }
    }

    private static String text(String value) {
        return value == null || value.isBlank() ? "—" : HtmlPage.escape(value);
    }
}
