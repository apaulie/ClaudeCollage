package app.learning.curriculum;

public record Stage(int number, String title) {

    public String label() {
        return "Stage " + number + ": " + title;
    }
}
