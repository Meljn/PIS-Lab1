public record Destination(long id, String name, String country, String climateDescription) {
    public Destination {
        if (id < 0) {
            throw new IllegalArgumentException("Некорректный ID направления.");
        }
        name = ModelText.required(name, "Название", 150);
        country = ModelText.required(country, "Страна", 100);
        climateDescription = ModelText.required(climateDescription, "Описание климата", 2000);
    }
}
