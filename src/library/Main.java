package library;

import library.exception.DataAccessException;
import library.repository.DocumentRepository;
import library.repository.file.FileDocumentRepository;
import library.repository.jdbc.JdbcDocumentRepository;
import library.service.LibraryService;
import library.ui.ConsoleApp;
import library.ui.Input;

/**
 * Điểm khởi động chương trình: chọn nguồn dữ liệu rồi chạy menu.
 * Cùng 1 Service + 1 giao diện cho cả 2 giai đoạn.
 */
public class Main {

    private static final String DATA_FILE = "data/library.dat";

    public static void main(String[] args) {
        Input in = new Input();
        System.out.println("===== CHỌN NGUỒN DỮ LIỆU =====");
        System.out.println(" 1. File (Giai đoạn 1 - I/O Streams)");
        System.out.println(" 2. SQL Server (Giai đoạn 2 - JDBC)");
        int mode = in.integer("Chọn: ", 1, 2);

        try {
            DocumentRepository fileRepo = new FileDocumentRepository(DATA_FILE);
            if (mode == 1) {
                new ConsoleApp(new LibraryService(fileRepo), in, null).run();
            } else {
                DocumentRepository dbRepo = new JdbcDocumentRepository();
                new ConsoleApp(new LibraryService(dbRepo), in, fileRepo).run();
            }
        } catch (DataAccessException e) {
            System.out.println("Không khởi động được: " + e.getMessage());
            System.out.println("- Chế độ File: kiểm tra file " + DATA_FILE);
            System.out.println("- Chế độ CSDL: đã chạy sql/library_db.sql chưa? user/password trong DBConnect đúng chưa?");
        }
    }
}
