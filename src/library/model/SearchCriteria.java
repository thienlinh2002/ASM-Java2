package library.model;

/**
 * Tiêu chí tìm kiếm tài liệu. Tiêu chí nào để null/rỗng nghĩa là "không lọc theo tiêu chí đó".
 *
 * @param title    tên tài liệu chứa từ khóa
 * @param author   tác giả chứa từ khóa
 * @param category thể loại chứa từ khóa
 * @param status   tài liệu có ít nhất 1 bản sao ở trạng thái này
 */
public record SearchCriteria(String title, String author, String category, CopyStatus status) {

    public static SearchCriteria none() {
        return new SearchCriteria(null, null, null, null);
    }

    public boolean hasTitle() {
        return title != null && !title.isBlank();
    }

    public boolean hasAuthor() {
        return author != null && !author.isBlank();
    }

    public boolean hasCategory() {
        return category != null && !category.isBlank();
    }

    public boolean hasStatus() {
        return status != null;
    }
}
