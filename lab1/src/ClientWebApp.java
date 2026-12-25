import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Path;

final class ClientWebApp {
    private ClientWebApp() {}

    static void start(int port) throws IOException {
        ClientFileRepository repository =
                new ClientFileRepository(
                        Path.of("data", "clients.json"), new ClientJsonSerializer());
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/", controller(repository, false));
        server.start();
        System.out.println("Открой http://127.0.0.1:" + server.getAddress().getPort() + "/");
    }

    static ClientWebController controller(ClientStore repository, boolean agency) {
        return new ClientWebController(
                repository,
                new ClientHtmlView(agency),
                new ClientCreateController(repository, agency),
                new ClientEditController(repository, agency),
                new ClientDeleteController(repository, agency));
    }
}
