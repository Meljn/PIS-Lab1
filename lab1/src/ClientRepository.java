import java.util.List;

public interface ClientRepository {
    Client getById(long id);

    List<ClientShort> getKNShortList(int pageNumber, int pageSize);

    long add(Client client);

    boolean replaceById(long id, Client replacement);

    boolean deleteById(long id);

    int getCount();
}
