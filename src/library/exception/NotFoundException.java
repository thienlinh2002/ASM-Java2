package library.exception;

/** Ném ra khi không tìm thấy tài liệu / bản sao theo mã. */
public class NotFoundException extends Exception {

    public NotFoundException(String type, String id) {
        super("Không tìm thấy " + type + " có mã '" + id + "'");
    }
}
