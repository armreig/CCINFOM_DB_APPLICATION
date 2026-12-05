package model;

public class Author {
    private String authorId;
    private String firstName;
    private String lastName;
    private String nationality;
    private Integer birthYear;

    public Author() {}

    public Author(String authorId, String firstName, String lastName, String nationality, Integer birthYear) {
        this.authorId = authorId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.nationality = nationality;
        this.birthYear = birthYear;
    }

    public String getAuthorId() { return authorId; }
    public void setAuthorId(String authorId) { this.authorId = authorId; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getNationality() { return nationality; }
    public void setNationality(String nationality) { this.nationality = nationality; }

    public Integer getBirthYear() { return birthYear; }
    public void setBirthYear(Integer birthYear) { this.birthYear = birthYear; }

    public String getFullName() {
        return firstName + " " + lastName;
    }
}