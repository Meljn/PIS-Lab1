import java.io.IOException;
import java.io.Reader;
import java.util.List;
import java.util.Map;

public interface ClientFileSerializer {
    List<Map<?, ?>> readRows(Reader reader) throws IOException;

    String writeRows(List<Map<String, Object>> rows);
}
