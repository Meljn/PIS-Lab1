enum AgencyPage {
    CLIENTS(
            "/",
            "Клиенты",
            "Добавить клиента",
            "Редактирование клиента",
            "Добавьте первого клиента."),
    DESTINATIONS(
            "/destinations",
            "Направления",
            "Добавить направление",
            "Редактирование направления",
            "Добавьте направление, чтобы привязать к нему отели."),
    HOTELS(
            "/hotels",
            "Отели",
            "Добавить отель",
            "Редактирование отеля",
            "Добавьте отель, чтобы выбирать его при оформлении продажи."),
    SALES(
            "/sales",
            "Продажи",
            "Оформить продажу",
            "Редактирование продажи",
            "Чтобы оформить первую продажу, добавьте клиента и отель.");

    final String path;
    final String title;
    final String create;
    final String edit;
    final String empty;

    AgencyPage(String path, String title, String create, String edit, String empty) {
        this.path = path;
        this.title = title;
        this.create = create;
        this.edit = edit;
        this.empty = empty;
    }

    String item(long id) {
        return (this == CLIENTS ? "/clients" : path) + "/" + id;
    }
}
