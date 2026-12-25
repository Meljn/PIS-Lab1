import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;

final class AgencyWebApp {
    private AgencyWebApp() {}

    static void start(int port) throws IOException, SQLException {
        AgencyDatabase.initialize();
        ClientStore clients = new ClientDbRepositoryAdapter(new ClientDbRepository());
        AgencyRepository repository = new AgencyRepository();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/", ClientWebApp.controller(clients, true));
        register(server, new DestinationController(repository));
        register(server, new HotelController(repository));
        register(server, new SaleController(repository, clients));
        asset(server, "agency.css", "text/css; charset=UTF-8");
        server.start();
        System.out.println(
                "Турагентство · http://127.0.0.1:" + server.getAddress().getPort() + "/");
    }

    private static <T> void register(HttpServer server, AgencySection<T> section) {
        server.createContext(section.page().path, new AgencyController<>(section));
    }

    private static void asset(HttpServer server, String filename, String type) throws IOException {
        byte[] content = Files.readAllBytes(Path.of("web", filename));
        String path = "/" + filename;
        server.createContext(
                path,
                exchange -> {
                    try (exchange) {
                        if (!exchange.getRequestURI().getPath().equals(path)) {
                            exchange.sendResponseHeaders(404, -1);
                        } else if (!exchange.getRequestMethod().equals("GET")) {
                            exchange.getResponseHeaders().set("Allow", "GET");
                            exchange.sendResponseHeaders(405, -1);
                        } else {
                            exchange.getResponseHeaders().set("Content-Type", type);
                            exchange.getResponseHeaders()
                                    .set("Cache-Control", "private, max-age=3600");
                            exchange.sendResponseHeaders(200, content.length);
                            exchange.getResponseBody().write(content);
                        }
                    }
                });
    }
}
