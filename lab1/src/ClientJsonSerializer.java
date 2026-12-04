import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.Strictness;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ClientJsonSerializer implements ClientFileSerializer {
    private static final Gson JSON =
            new GsonBuilder()
                    .setStrictness(Strictness.STRICT)
                    .setPrettyPrinting()
                    .serializeNulls()
                    .create();

    @Override
    public List<Map<?, ?>> readRows(Reader reader) throws IOException {
        JsonElement root;
        try {
            root = JSON.fromJson(reader, JsonElement.class);
        } catch (JsonParseException e) {
            throw new IOException("Некорректный JSON.", e);
        }
        if (root == null) {
            return List.of();
        }
        if (!root.isJsonArray()) {
            throw new IOException("Ожидался JSON-массив клиентов.");
        }

        List<Map<?, ?>> rows = new ArrayList<>();
        for (JsonElement element : root.getAsJsonArray()) {
            if (element instanceof JsonObject object) {
                rows.add(readRow(object));
            }
        }
        return rows;
    }

    @Override
    public String writeRows(List<Map<String, Object>> rows) {
        return JSON.toJson(rows);
    }

    private static Map<String, Object> readRow(JsonObject object) {
        Map<String, Object> row = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> field : object.entrySet()) {
            if (field.getValue() instanceof JsonPrimitive value) {
                if (value.isString()) {
                    row.put(field.getKey(), value.getAsString());
                } else if (value.isNumber()) {
                    row.put(field.getKey(), value.getAsNumber());
                }
            }
        }
        return row;
    }
}
