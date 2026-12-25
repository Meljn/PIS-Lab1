final class ModelText {
    private ModelText() {}

    static String required(String value, String label, int limit) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Заполните поле «" + label + "».");
        }
        String text = value.strip();
        if (text.indexOf('\0') >= 0 || text.codePointCount(0, text.length()) > limit) {
            throw new IllegalArgumentException(
                    "Проверьте поле «" + label + "». Допустимо до " + limit + " символов.");
        }
        return text;
    }
}
