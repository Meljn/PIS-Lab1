import java.util.Map;

// Каждый раздел определяет данные и правила своей формы. Маршруты и HTTP-ответы общие.
interface AgencySection<T> {
    AgencyPage page();

    String list();

    T find(long id);

    String title(T item);

    String details(T item);

    AgencyFormView form(T item, Map<String, String> submitted);

    long save(long id, Map<String, String> fields);

    boolean delete(long id);

    String deletionConflict();
}
