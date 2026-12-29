package carrental.model;

public record Customer(long id, String name, String phone) {

    /** The ID shown to people, for example CUS1. */
    public String code() {
        return "CUS" + id;
    }
}
