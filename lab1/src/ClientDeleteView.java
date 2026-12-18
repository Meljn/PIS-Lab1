final class ClientDeleteView {
    private ClientDeleteView() {}

    static String confirm(String action, String back, long id, String fullName, String error) {
        String errorHtml =
                error == null
                        ? ""
                        : "<p class=\"form-error\" role=\"alert\">"
                                + ClientHtmlView.escape(error)
                                + "</p>";
        String name = fullName.isEmpty() ? "Клиент" : ClientHtmlView.escape(fullName);
        String body =
                """
                <header><h1>Удаление клиента</h1></header>
                %s
                <form class="panel delete-form" method="post" action="%s">
                  <p>Удалить запись <strong>%s</strong> (ID %d)?</p>
                  <div class="form-actions">
                    <a href="%s">Отмена</a>
                    <button class="button button-danger" type="submit" name="confirm" value="yes">Удалить клиента</button>
                  </div>
                </form>
                """
                        .formatted(
                                errorHtml,
                                ClientHtmlView.escape(action),
                                name,
                                id,
                                ClientHtmlView.escape(back));
        return ClientHtmlView.document("Удаление клиента", body);
    }
}
