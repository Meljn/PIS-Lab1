import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

final class ObservableClientDetails {
    @FunctionalInterface
    interface Observer {
        void onClientRead(Client client) throws IOException;
    }

    private final ClientRepository repository;
    private final List<Observer> observers = new ArrayList<>();

    ObservableClientDetails(ClientRepository repository) {
        this.repository = repository;
    }

    void subscribe(Observer observer) {
        observers.add(observer);
    }

    void unsubscribe(Observer observer) {
        observers.remove(observer);
    }

    void read(long id) throws IOException {
        Client client = repository.getById(id);
        for (Observer observer : List.copyOf(observers)) {
            observer.onClientRead(client);
        }
    }
}
