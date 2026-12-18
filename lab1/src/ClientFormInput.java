import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

record ClientFormInput(Map<String, String> fields, int status, String error) {
    private static final int MAX_FORM_BYTES = 16_384;

    static ClientFormInput read(HttpExchange exchange) throws IOException {
        if ("cross-site".equals(exchange.getRequestHeaders().getFirst("Sec-Fetch-Site"))) {
            return failure(403, "Откройте форму со страницы клиентов");
        }
        String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
        if (contentType == null
                || !contentType
                        .split(";", 2)[0]
                        .strip()
                        .equalsIgnoreCase("application/x-www-form-urlencoded")) {
            return failure(415, "Ожидались данные формы");
        }
        byte[] body = exchange.getRequestBody().readNBytes(MAX_FORM_BYTES + 1);
        if (body.length > MAX_FORM_BYTES) {
            return failure(413, "Данные формы слишком длинные.");
        }
        try {
            return new ClientFormInput(decode(new String(body, StandardCharsets.UTF_8)), 200, null);
        } catch (IllegalArgumentException e) {
            return failure(400, "Не удалось прочитать данные формы.");
        }
    }

    private static ClientFormInput failure(int status, String error) {
        return new ClientFormInput(Map.of(), status, error);
    }

    private static Map<String, String> decode(String body) {
        Map<String, String> fields = new HashMap<>();
        for (String part : body.split("&")) {
            String[] pair = part.split("=", 2);
            if (pair.length == 2) {
                fields.put(
                        URLDecoder.decode(pair[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(pair[1], StandardCharsets.UTF_8).strip());
            }
        }
        return fields;
    }
}
