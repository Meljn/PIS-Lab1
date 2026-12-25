import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.util.List;

final class ClientDetailsController implements ObservableClientDetails.Observer {
    private final HttpExchange exchange;
    private final String back;
    private final ClientHtmlView view;

    ClientDetailsController(HttpExchange exchange, String back, ClientHtmlView view) {
        this.exchange = exchange;
        this.back = back;
        this.view = view;
    }

    void open(ObservableClientDetails source, long id) throws IOException {
        source.subscribe(this);
        try {
            source.read(id);
        } finally {
            source.unsubscribe(this);
        }
    }

    @Override
    public void onClientRead(Client client) throws IOException {
        if (client == null) {
            HtmlResponse.send(exchange, 404, view.message("Клиент не найден"));
            return;
        }

        List<ClientHtmlView.Field> fields =
                List.of(
                        new ClientHtmlView.Field("ID", Long.toString(client.getClientId())),
                        new ClientHtmlView.Field("Фамилия", client.getLastName()),
                        new ClientHtmlView.Field("Имя", client.getFirstName()),
                        new ClientHtmlView.Field("Отчество", client.getMiddleName()),
                        new ClientHtmlView.Field("Телефон", client.getPhone()),
                        new ClientHtmlView.Field("Страна", client.getCountry()),
                        new ClientHtmlView.Field("Город", client.getCity()),
                        new ClientHtmlView.Field("Адрес", client.getAddress()));
        HtmlResponse.send(exchange, 200, view.details(fields, back));
    }
}
