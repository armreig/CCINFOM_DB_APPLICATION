package dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import model.Author;
import model.Book;
import util.DBConnection;
import util.IdGeneratorUtil;
import util.ValidationUtil;

public class AuthorBookDAO {

    public List<Object[]> searchCatalog(String keyword, String genreFilter) throws SQLException {
        StringBuilder sql = new StringBuilder(
            "SELECT b.book_id, b.isbn, b.title, CONCAT(a.first_name, ' ', a.last_name) AS author_name, " +
            "b.genre, b.publication_year, b.shelf_code, " +
            "COUNT(bc.copy_id) AS total_copies, " +
            "SUM(CASE WHEN bc.availability_status = 'AVAILABLE' THEN 1 ELSE 0 END) AS available_copies " +
            "FROM books b " +
            "INNER JOIN authors a ON b.author_id = a.author_id " +
            "LEFT JOIN book_copies bc ON b.book_id = bc.book_id " +
            "WHERE 1=1 "
        );
        List<Object> params = new ArrayList<>();

        if (ValidationUtil.isNotBlank(keyword)) {
            sql.append("AND (b.book_id LIKE ? OR b.isbn LIKE ? OR b.title LIKE ? OR a.first_name LIKE ? OR a.last_name LIKE ?) ");
            String kw = "%" + keyword.trim() + "%";
            for (int i = 0; i < 5; i++) params.add(kw);
        }
        if (ValidationUtil.isNotBlank(genreFilter) && !"ALL".equalsIgnoreCase(genreFilter)) {
            sql.append("AND b.genre = ? ");
            params.add(genreFilter);
        }
        sql.append("GROUP BY b.book_id, b.isbn, b.title, author_name, b.genre, b.publication_year, b.shelf_code ");
        sql.append("ORDER BY b.title ASC, b.book_id ASC");

        List<Object[]> rows = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) stmt.setObject(i + 1, params.get(i));
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    rows.add(new Object[]{
                        rs.getString("book_id"),
                        rs.getString("isbn"),
                        rs.getString("title"),
                        rs.getString("author_name"),
                        rs.getString("genre"),
                        rs.getInt("publication_year"),
                        rs.getString("shelf_code"),
                        rs.getInt("total_copies"),
                        rs.getInt("available_copies")
                    });
                }
            }
        }
        return rows;
    }

    public List<Author> getAllAuthors() throws SQLException {
        List<Author> list = new ArrayList<>();
        String sql = "SELECT * FROM authors ORDER BY last_name ASC, first_name ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                int by = rs.getInt("birth_year");
                Integer birthYear = rs.wasNull() ? null : by;
                list.add(new Author(
                    rs.getString("author_id"),
                    rs.getString("first_name"),
                    rs.getString("last_name"),
                    rs.getString("nationality"),
                    birthYear
                ));
            }
        }
        return list;
    }

    public String addAuthor(Author a) throws SQLException {
        if (!ValidationUtil.isNotBlank(a.getFirstName()) || !ValidationUtil.isNotBlank(a.getLastName())) {
            throw new IllegalArgumentException("Author first and last name are required.");
        }
        try (Connection conn = DBConnection.getConnection()) {
            String newId = IdGeneratorUtil.nextId(conn, "authors", "author_id", "AUT");
            String sql = "INSERT INTO authors (author_id, first_name, last_name, nationality, birth_year) VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, newId);
                stmt.setString(2, a.getFirstName().trim());
                stmt.setString(3, a.getLastName().trim());
                stmt.setString(4, ValidationUtil.isNotBlank(a.getNationality()) ? a.getNationality().trim() : "Unknown");
                if (a.getBirthYear() == null) stmt.setNull(5, Types.SMALLINT);
                else stmt.setInt(5, a.getBirthYear());
                stmt.executeUpdate();
            }
            return newId;
        }
    }

    public String addBook(Book b) throws SQLException {
        if (!ValidationUtil.isValidIsbn13(b.getIsbn())) {
            throw new IllegalArgumentException("ISBN must follow 978-X-XXX-XXXXX-X format.");
        }
        if (!ValidationUtil.isValidAuthorId(b.getAuthorId())) {
            throw new IllegalArgumentException("Author ID must follow AUT-XXXX format.");
        }
        if (!ValidationUtil.isValidPublicationYear(b.getPublicationYear())) {
            throw new IllegalArgumentException("Invalid publication year.");
        }
        if (!ValidationUtil.isNotBlank(b.getTitle()) || !ValidationUtil.isNotBlank(b.getShelfCode())) {
            throw new IllegalArgumentException("Title and Shelf Code are required.");
        }

        try (Connection conn = DBConnection.getConnection()) {
            String newId = IdGeneratorUtil.nextId(conn, "books", "book_id", "BOK");
            String sql = "INSERT INTO books (book_id, isbn, title, author_id, publisher, genre, publication_year, edition, language, shelf_code) " +
                         "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, newId);
                stmt.setString(2, b.getIsbn().trim());
                stmt.setString(3, b.getTitle().trim());
                stmt.setString(4, b.getAuthorId().trim());
                stmt.setString(5, b.getPublisher().trim());
                stmt.setString(6, b.getGenre());
                stmt.setInt(7, b.getPublicationYear());
                stmt.setString(8, ValidationUtil.isNotBlank(b.getEdition()) ? b.getEdition().trim() : "1st Edition");
                stmt.setString(9, ValidationUtil.isNotBlank(b.getLanguage()) ? b.getLanguage().trim() : "English");
                stmt.setString(10, b.getShelfCode().trim());
                stmt.executeUpdate();
            }
            return newId;
        }
    }

    public void updateBookMetadata(String bookId, String title, String edition, String shelfCode) throws SQLException {
        if (!ValidationUtil.isNotBlank(title) || !ValidationUtil.isNotBlank(shelfCode)) {
            throw new IllegalArgumentException("Title and Shelf Code cannot be blank.");
        }
        String sql = "UPDATE books SET title = ?, edition = ?, shelf_code = ? WHERE book_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, title.trim());
            stmt.setString(2, edition.trim());
            stmt.setString(3, shelfCode.trim());
            stmt.setString(4, bookId);
            if (stmt.executeUpdate() == 0) {
                throw new SQLException("Book not found: " + bookId);
            }
        }
    }

    public void deleteBook(String bookId) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement chk = conn.prepareStatement("SELECT COUNT(*) FROM book_copies WHERE book_id = ?")) {
                chk.setString(1, bookId);
                try (ResultSet rs = chk.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new SQLException("Cannot delete " + bookId + ": Physical copies still exist in inventory.");
                    }
                }
            }
            try (PreparedStatement del = conn.prepareStatement("DELETE FROM books WHERE book_id = ?")) {
                del.setString(1, bookId);
                if (del.executeUpdate() == 0) throw new SQLException("Book not found.");
            }
        }
    }
}