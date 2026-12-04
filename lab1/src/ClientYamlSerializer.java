import org.snakeyaml.engine.v2.api.Dump;
import org.snakeyaml.engine.v2.api.DumpSettings;
import org.snakeyaml.engine.v2.api.Load;
import org.snakeyaml.engine.v2.api.LoadSettings;
import org.snakeyaml.engine.v2.common.FlowStyle;
import org.snakeyaml.engine.v2.exceptions.YamlEngineException;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ClientYamlSerializer implements ClientFileSerializer {
    private static final LoadSettings LOAD_SETTINGS = LoadSettings.builder().build();
    private static final DumpSettings DUMP_SETTINGS = DumpSettings.builder()
            .setDefaultFlowStyle(FlowStyle.BLOCK)
            .build();

    @Override
    public List<Map<?, ?>> readRows(Reader reader) throws IOException {
        Object root;
        try {
            root = new Load(LOAD_SETTINGS).loadFromReader(reader);
        } catch (YamlEngineException e) {
            throw new IOException("Некорректный YAML.", e);
        }
        if (root == null) {
            return List.of();
        }
        if (!(root instanceof List<?> elements)) {
            throw new IOException("Ожидался YAML-список клиентов.");
        }

        List<Map<?, ?>> rows = new ArrayList<>();
        for (Object element : elements) {
            if (element instanceof Map<?, ?> row) {
                rows.add(row);
            }
        }
        return rows;
    }

    @Override
    public String writeRows(List<Map<String, Object>> rows) {
        return new Dump(DUMP_SETTINGS).dumpToString(rows);
    }
}
