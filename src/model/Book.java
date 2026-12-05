package model;

public class Book {
    private String bookId;       // e.g., BOK-0001
    private String isbn;
    private String title;
    private String authorId;     // Foreign key to authors
    private String publisher;
    private String genre;
    private int publicationYear;
    private String edition;
    private String language;
    private String shelfCode;

    public Book() {}

    public Book(String bookId, String isbn, String title, String authorId, String publisher,
                String genre, int publicationYear, String edition, String language, String shelfCode) {
        this.bookId = bookId;
        this.isbn = isbn;
        this.title = title;
        this.authorId = authorId;
        this.publisher = publisher;
        this.genre = genre;
        this.publicationYear = publicationYear;
        this.edition = edition;
        this.language = language;
        this.shelfCode = shelfCode;
    }

    public String getBookId() { return bookId; }
    public void setBookId(String bookId) { this.bookId = bookId; }

    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getAuthorId() { return authorId; }
    public void setAuthorId(String authorId) { this.authorId = authorId; }

    public String getPublisher() { return publisher; }
    public void setPublisher(String publisher) { this.publisher = publisher; }

    public String getGenre() { return genre; }
    public void setGenre(String genre) { this.genre = genre; }

    public int getPublicationYear() { return publicationYear; }
    public void setPublicationYear(int publicationYear) { this.publicationYear = publicationYear; }

    public String getEdition() { return edition; }
    public void setEdition(String edition) { this.edition = edition; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public String getShelfCode() { return shelfCode; }
    public void setShelfCode(String shelfCode) { this.shelfCode = shelfCode; }
}