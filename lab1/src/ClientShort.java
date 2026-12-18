public class ClientShort {
    private final long clientId;
    private final String lastName;
    private final String initials;
    private final String phone;

    public ClientShort(String lastName, String initials, String phone) {
        this(0, lastName, initials, phone);
    }

    public ClientShort(long clientId, String lastName, String initials, String phone) {
        this.clientId = clientId;
        this.lastName = lastName;
        this.initials = initials;
        this.phone = phone;
    }

    public long getClientId() {
        return clientId;
    }

    public String getLastName() {
        return lastName;
    }

    public String getInitials() {
        return initials;
    }

    public String getPhone() {
        return phone;
    }

    @Override
    public String toString() {
        String name =
                ((lastName == null ? "" : lastName) + " " + (initials == null ? "" : initials))
                        .trim();
        return (name.isEmpty() ? "имя не указано" : name)
                + ", "
                + (phone == null ? "телефон не указан" : phone);
    }
}
