package ua.sumdu.coursework.model;

/** Підрозділ (рядок таблиці dept): номер, назва, розташування. */
public record Department(int id, String name, String location) {

    @Override
    public String toString() {
        return name;
    }
}
