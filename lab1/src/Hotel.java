public record Hotel(long id, Destination destination, String name, String address, int stars) {
    public Hotel {
        if (id < 0) {
            throw new IllegalArgumentException("Некорректный ID отеля.");
        }
        if (destination == null || destination.id() <= 0) {
            throw new IllegalArgumentException("Выберите существующее направление.");
        }
        name = ModelText.required(name, "Название", 200);
        address = ModelText.required(address, "Адрес", 250);
        if (stars < 1 || stars > 5) {
            throw new IllegalArgumentException("У отеля должно быть от 1 до 5 звёзд.");
        }
    }
}
