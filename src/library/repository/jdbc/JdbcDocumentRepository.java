package library.repository.jdbc;

import library.exception.DataAccessException;
import library.model.BulkStatusCondition;
import library.model.CopyStatus;
import library.model.Document;
import library.model.DocumentCopy;
import library.model.Page;
import library.model.SearchCriteria;
import library.model.SortOption;
import library.repository.DocumentRepository;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * GIAI ĐOẠN 2: lưu dữ liệu trong SQL Server bằng JDBC.
 *
 * Sinh viên hoàn thiện các method có đánh dấu "TODO GĐ2" (Eclipse: Window › Show View › Tasks để xem hết).
 * Yêu cầu kỹ thuật của đề:
 *   - Kết nối bằng JDBC, 100% câu lệnh dùng PreparedStatement (tham số ?)
 *   - Áp dụng JOIN khi truy vấn (đọc tài liệu kèm bản sao)
 *   - Dùng Transaction khi thao tác nhiều bản sao (setAutoCommit(false) → commit() / rollback())
 *   - Mọi SQLException bọc lại thành DataAccessException để tầng trên xử lý
 *
 * Gợi ý mẫu một method:
 * <pre>
 *   String sql = "SELECT ... WHERE id = ?";
 *   try (Connection conn = DBConnect.getConnection();
 *        PreparedStatement ps = conn.prepareStatement(sql)) {
 *       ps.setString(1, id);
 *       try (ResultSet rs = ps.executeQuery()) { ... }
 *   } catch (SQLException e) {
 *       throw new DataAccessException("Lỗi ...", e);
 *   }
 * </pre>
 * Tham khảo cách làm cùng chức năng trên bộ nhớ trong FileDocumentRepository (Giai đoạn 1).
 */
public class JdbcDocumentRepository implements DocumentRepository {

    public JdbcDocumentRepository() {
        // thử kết nối ngay khi khởi tạo để báo lỗi sớm (sai user/password, chưa chạy script SQL...)
        try (Connection ignored = DBConnect.getConnection()) {
            // kết nối OK
        } catch (SQLException e) {
            throw new DataAccessException("Không kết nối được CSDL library_db", e);
        }
    }

    @Override
    public String getName() {
        return "SQL Server - library_db";
    }

    // ===================== TÀI LIỆU =====================

    /**
     * Toàn bộ tài liệu, mỗi tài liệu kèm danh sách bản sao.
     * Gợi ý: 1 câu SELECT ... FROM DOCUMENT d LEFT JOIN DOCUMENT_COPY c ON c.document_id = d.id ORDER BY d.id, c.id
     * (LEFT JOIN để tài liệu chưa có bản sao vẫn hiện). Kết quả JOIN lặp tài liệu (mỗi bản sao 1 dòng)
     * → gom lại bằng Map<String, Document> (LinkedHashMap để giữ thứ tự).
     */
    @Override
    public List<Document> findAll() {
        // TODO GĐ2: SELECT + LEFT JOIN, gom các dòng thành List<Document>
        throw new UnsupportedOperationException("TODO GĐ2: JdbcDocumentRepository.findAll");
    }

    /** Gợi ý: dùng lại câu JOIN của findAll() thêm "WHERE d.id = ?". */
    @Override
    public Optional<Document> findById(String id) {
        // TODO GĐ2
        throw new UnsupportedOperationException("TODO GĐ2: JdbcDocumentRepository.findById");
    }

    @Override
    public boolean existsDocument(String id) {
        // TODO GĐ2: SELECT 1 FROM DOCUMENT WHERE id = ?
        throw new UnsupportedOperationException("TODO GĐ2: JdbcDocumentRepository.existsDocument");
    }

    @Override
    public void insertDocument(Document document) {
        // TODO GĐ2: INSERT INTO DOCUMENT (id, title, author, category) VALUES (?, ?, ?, ?)
        throw new UnsupportedOperationException("TODO GĐ2: JdbcDocumentRepository.insertDocument");
    }

    /** Trả về false nếu không có dòng nào được cập nhật (mã không tồn tại). */
    @Override
    public boolean updateDocument(Document document) {
        // TODO GĐ2: UPDATE DOCUMENT SET ... WHERE id = ?   → executeUpdate() > 0
        throw new UnsupportedOperationException("TODO GĐ2: JdbcDocumentRepository.updateDocument");
    }

    /**
     * Xóa tài liệu và toàn bộ bản sao.
     * Lưu ý khóa ngoại: phải xóa DOCUMENT_COPY trước rồi mới xóa DOCUMENT, và làm 2 lệnh trong CÙNG 1 transaction.
     */
    @Override
    public boolean deleteDocument(String id) {
        // TODO GĐ2: transaction gồm 2 lệnh DELETE
        throw new UnsupportedOperationException("TODO GĐ2: JdbcDocumentRepository.deleteDocument");
    }

    // ===================== BẢN SAO =====================

    @Override
    public boolean existsCopy(String copyId) {
        // TODO GĐ2
        throw new UnsupportedOperationException("TODO GĐ2: JdbcDocumentRepository.existsCopy");
    }

    @Override
    public Optional<DocumentCopy> findCopyById(String copyId) {
        // TODO GĐ2: cột status lưu tên hằng enum → CopyStatus.valueOf(rs.getString("status"))
        throw new UnsupportedOperationException("TODO GĐ2: JdbcDocumentRepository.findCopyById");
    }

    @Override
    public void insertCopy(DocumentCopy copy) {
        // TODO GĐ2: INSERT INTO DOCUMENT_COPY (id, document_id, status) VALUES (?, ?, ?)  – status lưu copy.getStatus().name()
        throw new UnsupportedOperationException("TODO GĐ2: JdbcDocumentRepository.insertCopy");
    }

    @Override
    public boolean updateCopyStatus(String copyId, CopyStatus status) {
        // TODO GĐ2
        throw new UnsupportedOperationException("TODO GĐ2: JdbcDocumentRepository.updateCopyStatus");
    }

    @Override
    public boolean deleteCopy(String copyId) {
        // TODO GĐ2
        throw new UnsupportedOperationException("TODO GĐ2: JdbcDocumentRepository.deleteCopy");
    }

    // ===================== NÂNG CAO =====================

    /**
     * Tìm kiếm nhiều tiêu chí + sắp xếp + phân trang (page bắt đầu từ 1).
     * Gợi ý:
     *   B1. Ghép WHERE động: bắt đầu " WHERE 1 = 1", tiêu chí nào có (criteria.hasTitle()...) thì thêm
     *       " AND d.title LIKE ?" và lưu giá trị "%từ khóa%" vào một List<Object> params.
     *       Tiêu chí trạng thái: AND EXISTS (SELECT 1 FROM DOCUMENT_COPY x WHERE x.document_id = d.id AND x.status = ?)
     *   B2. SELECT COUNT(*) với cùng WHERE → tổng số tài liệu (để tính số trang).
     *   B3. Lấy 1 trang: ORDER BY sort.getOrderBySql() OFFSET ? ROWS FETCH NEXT ? ROWS ONLY,
     *       OFFSET = (page - 1) * size. Nhớ LEFT JOIN để lấy bản sao của các tài liệu trong trang.
     *   B4. return new Page<>(items, page, size, total);
     * Tên cột ORDER BY không truyền được bằng dấu ?, nên chỉ dùng chuỗi lấy từ enum SortOption (chống SQL Injection).
     */
    @Override
    public Page<Document> search(SearchCriteria criteria, SortOption sort, int page, int size) {
        // TODO GĐ2
        throw new UnsupportedOperationException("TODO GĐ2: JdbcDocumentRepository.search");
    }

    /**
     * Thêm nhiều bản sao: thành công TẤT CẢ hoặc KHÔNG thêm bản nào.
     * Gợi ý: setAutoCommit(false) → addBatch() từng bản → executeBatch() → commit(); lỗi thì rollback().
     */
    @Override
    public void insertCopies(List<DocumentCopy> copies) {
        // TODO GĐ2: Transaction + Batch
        throw new UnsupportedOperationException("TODO GĐ2: JdbcDocumentRepository.insertCopies");
    }

    /**
     * Đổi trạng thái theo danh sách mã. Có 1 mã không tồn tại thì rollback, KHÔNG đổi bản nào.
     * Gợi ý: executeBatch() trả về int[] số dòng bị ảnh hưởng của từng lệnh; phần tử nào = 0 là mã không tồn tại.
     */
    @Override
    public int updateCopyStatusByIds(List<String> copyIds, CopyStatus status) {
        // TODO GĐ2: Transaction + Batch
        throw new UnsupportedOperationException("TODO GĐ2: JdbcDocumentRepository.updateCopyStatusByIds");
    }

    /**
     * Đổi trạng thái mọi bản sao thỏa điều kiện (mã tài liệu / thể loại / trạng thái hiện tại).
     * Gợi ý SQL Server:  UPDATE c SET c.status = ? FROM DOCUMENT_COPY c JOIN DOCUMENT d ON d.id = c.document_id WHERE 1 = 1 ...
     * rồi ghép thêm điều kiện giống search(). Chạy trong transaction, trả về số dòng đã cập nhật.
     */
    @Override
    public int updateCopyStatusByCondition(BulkStatusCondition condition) {
        // TODO GĐ2: UPDATE ... JOIN trong Transaction
        throw new UnsupportedOperationException("TODO GĐ2: JdbcDocumentRepository.updateCopyStatusByCondition");
    }
}
