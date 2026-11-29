package library.exception;

/**
 * Lỗi khi đọc/ghi dữ liệu (file hoặc CSDL).
 * Bọc IOException / SQLException thành unchecked exception để interface DocumentRepository
 * dùng chung được cho cả 2 cách lưu trữ mà không phụ thuộc vào kiểu lỗi riêng của từng cách.
 */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message + ": " + cause.getMessage(), cause);
    }

    public DataAccessException(String message) {
        super(message);
    }
}
