package ua.sumdu.coursework.model;

/** Порядок сортування. Фрагмент SQL задано тут, тому введений текст не потрапляє в запит. */
public enum SortOrder {
    BY_NAME("За ім'ям", "e.ename, e.empno"),
    SALARY_ASC("Зарплата: за зростанням", "e.sal ASC NULLS LAST, e.ename"),
    SALARY_DESC("Зарплата: за спаданням", "e.sal DESC NULLS LAST, e.ename");

    private final String title;
    private final String sql;

    SortOrder(String title, String sql) {
        this.title = title;
        this.sql = sql;
    }

    public String sql() {
        return sql;
    }

    @Override
    public String toString() {
        return title;
    }
}
