package model;

/**
 * Represents a single candidate's resume.
 */
public class Resume {

    private String name;
    private String text;

    /**
     * Creates a new Resume.
     *
     * @param name The candidate's name.
     * @param text The resume content/text.
     */
    public Resume(String name, String text) {
        this.name = name;
        this.text = text;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    @Override
    public String toString() {
        return "Resume{name='" + name + "', textLength=" + (text != null ? text.length() : 0) + "}";
    }
}
