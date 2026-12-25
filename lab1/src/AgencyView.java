import java.util.List;

final class AgencyView {
    private static final String STYLESHEET = "<link rel=\"stylesheet\" href=\"/agency.css?v=3\">";

    record Row(long id, String... values) {}

    record Field(String label, String value, String link) {
        Field(String label, String value) {
            this(label, value, null);
        }
    }

    private AgencyView() {}

    static String page(AgencyPage active, String title, String body) {
        StringBuilder navigation =
                new StringBuilder(
                        """
                        <aside class="topbar"><div class="topbar-inner">
                        <nav aria-label="Разделы турагентства">
                        """);
        for (AgencyPage section : AgencyPage.values()) {
            navigation.append("<a href=\"").append(section.path).append("\"");
            if (section == active) {
                navigation.append(" aria-current=\"page\"");
            }
            navigation.append(">").append(section.title).append("</a>");
        }
        navigation.append("</nav></div></aside>");
        return HtmlPage.document(title, STYLESHEET, navigation.toString(), body);
    }

    static String clientForm(String title, String body) {
        return HtmlPage.document(title, STYLESHEET, "", body);
    }

    static String list(AgencyPage section, List<Row> rows, String... headings) {
        StringBuilder body =
                new StringBuilder(
                        """
                        <header class="list-header">
                          <div><h1>%s</h1><p>Всего записей: %d</p></div>
                          <a class="button" href="%s/new">%s</a>
                        </header>
                        <div class="panel">
                        """
                                .formatted(
                                        section.title, rows.size(), section.path, section.create));
        if (rows.isEmpty()) {
            body.append("<p class=\"empty\">").append(section.empty).append("</p>");
        } else {
            body.append("<table><thead><tr>");
            for (String heading : headings) {
                body.append("<th scope=\"col\">").append(heading).append("</th>");
            }
            body.append("<th scope=\"col\">Действия</th></tr></thead><tbody>");
            for (Row row : rows) {
                String path = section.item(row.id());
                body.append("<tr>");
                for (int i = 0; i < row.values().length; i++) {
                    String value = HtmlPage.escape(row.values()[i]);
                    if (i == 0) {
                        body.append("<td><a href=\"")
                                .append(path)
                                .append("\">")
                                .append(value)
                                .append("</a>");
                    } else {
                        body.append("<td data-label=\"")
                                .append(headings[i])
                                .append("\">")
                                .append(value);
                    }
                    body.append("</td>");
                }
                body.append("<td>").append(actions(path)).append("</td></tr>");
            }
            body.append("</tbody></table>");
        }
        return page(section, section.title, body.append("</div>").toString());
    }

    private static String actions(String path) {
        return """
        <div class="row-actions">
          <a href="%s/edit">Редактировать</a>
          <a href="%s/delete" class="delete-link">Удалить</a>
        </div>
        """
                .formatted(path, path);
    }

    static String details(AgencyPage section, long id, String title, Field... fields) {
        StringBuilder body = new StringBuilder(back(section));
        body.append("<header class=\"record-header\"><h1>")
                .append(HtmlPage.escape(title))
                .append("</h1>")
                .append(actions(section.item(id)))
                .append("</header><dl class=\"panel\">");
        for (Field field : fields) {
            body.append("<dt>").append(field.label()).append("</dt><dd>");
            String text = HtmlPage.escape(field.value());
            if (field.link() != null) {
                body.append("<a href=\"")
                        .append(HtmlPage.escape(field.link()))
                        .append("\">")
                        .append(text)
                        .append("</a>");
            } else {
                body.append(text);
            }
            body.append("</dd>");
        }
        return page(section, title, body.append("</dl>").toString());
    }

    static String confirm(AgencyPage section, long id, String title, String error) {
        String body =
                """
                %s<header><h1>Удаление записи</h1></header>
                %s
                <form class="panel delete-form" method="post" action="%s/delete">
                  <p>Удалить запись <strong>%s</strong>?</p>
                  <div class="form-actions"><a href="%s">Отмена</a>
                  <button class="button button-danger" type="submit" name="confirm" value="yes">Удалить</button>
                  </div>
                </form>
                """
                        .formatted(
                                back(section),
                                alert(error),
                                section.item(id),
                                HtmlPage.escape(title),
                                section.path);
        return page(section, "Удаление записи", body);
    }

    static String error(AgencyPage section, String message) {
        return page(section, message, back(section) + "<h1>" + HtmlPage.escape(message) + "</h1>");
    }

    static String back(AgencyPage section) {
        return "<a class=\"back\" href=\"" + section.path + "\">← " + section.title + "</a>";
    }

    static String alert(String message) {
        return message == null
                ? ""
                : "<p class=\"form-error\" role=\"alert\">" + HtmlPage.escape(message) + "</p>";
    }
}
