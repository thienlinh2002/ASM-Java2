package library.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Tài liệu (phía "1" trong quan hệ 1 - N).
 * Mỗi tài liệu giữ một List các bản sao của nó.
 */
public class Document implements Serializable {

    private static final long serialVersionUID = 1L;

    private String id;
    private String title;
    private String author;
    private String category;
    private List<DocumentCopy> copies = new ArrayList<>();

    public Document() {
    }

    public Document(String id, String title, String author, String category) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.category = category;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public List<DocumentCopy> getCopies() {
        return copies;
    }

    public void setCopies(List<DocumentCopy> copies) {
        this.copies = copies;
    }

    /** Đếm số bản sao đang ở một trạng thái. */
    public long countCopies(CopyStatus status) {
        return copies.stream().filter(c -> c.getStatus() == status).count();
    }

    @Override
    public String toString() {
        return String.format("%-7s | %-32s | %-20s | %-20s | %2d bản (Tốt %d, Hỏng %d, Mất %d)",
                id, cut(title, 32), cut(author, 20), cut(category, 20), copies.size(),
                countCopies(CopyStatus.GOOD), countCopies(CopyStatus.DAMAGED), countCopies(CopyStatus.LOST));
    }

    private static String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
