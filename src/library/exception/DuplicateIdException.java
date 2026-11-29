package library.exception;

/** Ném ra khi thêm tài liệu / bản sao có mã đã tồn tại. */
public class DuplicateIdException extends Exception {

    private final String id;

    public DuplicateIdException(String type, String id) {
        super(type + " có mã '" + id + "' đã tồn tại");
        this.id = id;
    }

    public String getId() {
        return id;
    }
}
