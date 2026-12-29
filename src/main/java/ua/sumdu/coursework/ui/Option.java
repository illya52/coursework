package ua.sumdu.coursework.ui;

/** Елемент випадного списку у формі; id = null означає «не призначено». */
record Option(Integer id, String label) {

    @Override
    public String toString() {
        return label;
    }
}
