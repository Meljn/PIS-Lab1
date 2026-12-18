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
        server.createContext(
                "/",
                new ClientWebController(
                        repository,
                        new ClientCreateController(repository),
                        new ClientEditController(repository),
                        new ClientDeleteController(repository)));
        server.start();
        System.out.println("Открой http://127.0.0.1:" + server.getAddress().getPort() + "/");
    }
}
