package library.repository;

import library.model.BulkStatusCondition;
import library.model.CopyStatus;
import library.model.Document;
import library.model.DocumentCopy;
import library.model.Page;
import library.model.SearchCriteria;
import library.model.SortOption;

import java.util.List;
import java.util.Optional;

/**
 * "Hợp đồng" truy cập dữ liệu tài liệu & bản sao.
 * Có 2 cách cài đặt:
 *   - FileDocumentRepository : Giai đoạn 1 - lưu bằng file (I/O Streams)
 *   - JdbcDocumentRepository : Giai đoạn 2 - lưu bằng SQL Server (JDBC)
 * Service và giao diện chỉ làm việc với interface này, nên đổi cách lưu không phải sửa code ở trên
 * => 2 giai đoạn "liên kết mượt".
 *
 * Mọi lỗi đọc/ghi được báo bằng DataAccessException (unchecked).
 */
public interface DocumentRepository {

    /** Tên hiển thị của nguồn dữ liệu (vd "File data/library.dat"). */
    String getName();

    // ===================== TÀI LIỆU =====================

    /** Toàn bộ tài liệu, mỗi tài liệu kèm danh sách bản sao. */
    List<Document> findAll();

    Optional<Document> findById(String id);

    boolean existsDocument(String id);

    void insertDocument(Document document);

    /** Cập nhật tên, tác giả, thể loại. Trả về false nếu không tồn tại. */
    boolean updateDocument(Document document);

    /** Xóa tài liệu và toàn bộ bản sao của nó. Trả về false nếu không tồn tại. */
    boolean deleteDocument(String id);

    // ===================== BẢN SAO =====================

    boolean existsCopy(String copyId);

    Optional<DocumentCopy> findCopyById(String copyId);

    void insertCopy(DocumentCopy copy);

    boolean updateCopyStatus(String copyId, CopyStatus status);

    boolean deleteCopy(String copyId);

    // ===================== NÂNG CAO =====================

    /** Tìm kiếm nhiều tiêu chí + sắp xếp + phân trang (page bắt đầu từ 1). */
    Page<Document> search(SearchCriteria criteria, SortOption sort, int page, int size);

    /** Thêm nhiều bản sao: thành công TẤT CẢ hoặc KHÔNG thêm bản nào. */
    void insertCopies(List<DocumentCopy> copies);

    /** Đổi trạng thái theo danh sách mã: nếu có 1 mã không tồn tại thì KHÔNG đổi bản nào. Trả về số bản đã đổi. */
    int updateCopyStatusByIds(List<String> copyIds, CopyStatus status);

    /** Đổi trạng thái mọi bản sao thỏa điều kiện. Trả về số bản đã đổi. */
    int updateCopyStatusByCondition(BulkStatusCondition condition);
}
