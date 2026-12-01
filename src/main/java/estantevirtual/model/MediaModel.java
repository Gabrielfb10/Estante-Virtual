package estantevirtual.model;

import estantevirtual.strategy.XPCalculator;

public abstract class MediaModel {
    private Long id;
    private String title;
    private String author;
    private String genre;
    private String description;

    protected MediaModel(Long id, String title, String author, String genre, String description){

        this.id = id;
        this.title = title;
        this.author = author;
        this.genre = genre;
        this.description = description;

    }
    //getters
    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public String getGenre() {
        return genre;
    }

    public String getDescription() {
        return description;
    }

    public void updateDetails(String title, String author, String genre, String description) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Informe o título!");
        }
        if (author == null || author.isBlank()) {
            throw new IllegalArgumentException("Informe o nome do autor!");
        }
        this.title = title;
        this.author = author;
        this.genre = genre;
        this.description = description;
    }
    //metodos abstratos
    public abstract int getTotalUnits();

    public abstract String formatSize();
    public abstract XPCalculator getXpCalculator();

}
