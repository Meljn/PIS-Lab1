import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

record ClientListQuery(int page, String prefix, ClientSort sort) {
    static final int PAGE_SIZE = 10;

    ClientListQuery {
        if (page < 1) {
            throw new IllegalArgumentException("Номер страницы должен быть положительным.");
        }
        prefix = prefix.strip();
    }

    static ClientListQuery parse(String query) {
        int page = 1;
        String prefix = "";
        ClientSort sort = ClientSort.DEFAULT;
        if (query != null && !query.isEmpty()) {
            for (String part : query.split("&")) {
                String[] pair = part.split("=", 2);
                if (pair.length != 2) {
                    throw new IllegalArgumentException("Некорректный параметр списка.");
                }
                String value = URLDecoder.decode(pair[1], StandardCharsets.UTF_8);
                switch (pair[0]) {
                    case "page" -> page = Integer.parseInt(value);
                    case "prefix" -> prefix = value;
                    case "sort" -> sort = ClientSort.valueOf(value);
                    default -> throw new IllegalArgumentException("Неизвестный параметр списка.");
                }
            }
        }
        return new ClientListQuery(page, prefix, sort);
    }

    boolean hasSelectionOptions() {
        return !prefix.isEmpty() || sort != ClientSort.DEFAULT;
    }

    ClientRepository select(ClientFileRepository repository) {
        return hasSelectionOptions()
                ? new ClientFileRepositoryDecorator(repository, prefix, sort)
                : repository;
    }

    String href(String path) {
        return href(path, page);
    }

    String href(String path, int pageNumber) {
        String url = path + "?page=" + pageNumber;
        if (!prefix.isEmpty()) {
            url += "&prefix=" + URLEncoder.encode(prefix, StandardCharsets.UTF_8);
        }
        return sort == ClientSort.DEFAULT ? url : url + "&sort=" + sort.name();
    }

    String returnToList(ClientFileRepository repository) {
        int lastPage = pageCount(select(repository).getCount());
        return href("/", Math.min(page, lastPage));
    }

    static int pageCount(int count) {
        return Math.max(1, (int) ((count + (long) PAGE_SIZE - 1) / PAGE_SIZE));
    }
}
