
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
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class JdbcDocumentRepository implements DocumentRepository {

    public JdbcDocumentRepository() {
        try (Connection ignored = DBConnect.getConnection()) {
        } catch (SQLException e) {
            throw new DataAccessException("Không kết nối được CSDL library_db", e);
        }
    }

    @Override
    public String getName() {
        return "SQL Server - library_db";
    }

    // =====================================================
    // 1. DOCUMENT CRUD
    // =====================================================

    @Override
    public List<Document> findAll() {
        String sql = """
                SELECT d.id, d.title, d.author, d.category,
                       c.id AS copy_id, c.status
                FROM DOCUMENT d
                LEFT JOIN DOCUMENT_COPY c ON d.id = c.document_id
                ORDER BY d.id, c.id
                """;

        try (Connection conn = DBConnect.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            Map<String, Document> documents = new LinkedHashMap<>();

            while (rs.next()) {
                String documentId = rs.getString("id");

                Document document = documents.get(documentId);

                if (document == null) {
                    document = new Document(
                            documentId,
                            rs.getString("title"),
                            rs.getString("author"),
                            rs.getString("category")
                    );

                    documents.put(documentId, document);
                }

                String copyId = rs.getString("copy_id");

                if (copyId != null) {
                    document.getCopies().add(new DocumentCopy(
                            copyId,
                            documentId,
                            CopyStatus.valueOf(rs.getString("status"))
                    ));
                }
            }

            // Stream API: convert grouped map values to a List.
            return documents.values().stream().toList();

        } catch (SQLException e) {
            throw new DataAccessException("Không thể lấy danh sách tài liệu", e);
        }
    }

    @Override
    public Optional<Document> findById(String id) {
        String sql = """
                SELECT d.id, d.title, d.author, d.category,
                       c.id AS copy_id, c.status
                FROM DOCUMENT d
                LEFT JOIN DOCUMENT_COPY c ON d.id = c.document_id
                WHERE d.id = ?
                ORDER BY c.id
                """;

        try (Connection conn = DBConnect.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                Document document = null;

                while (rs.next()) {
                    if (document == null) {
                        document = new Document(
                                rs.getString("id"),
                                rs.getString("title"),
                                rs.getString("author"),
                                rs.getString("category")
                        );
                    }

                    String copyId = rs.getString("copy_id");

                    if (copyId != null) {
                        document.getCopies().add(new DocumentCopy(
                                copyId,
                                id,
                                CopyStatus.valueOf(rs.getString("status"))
                        ));
                    }
                }

                return Optional.ofNullable(document);
            }

        } catch (SQLException e) {
            throw new DataAccessException("Không thể tìm tài liệu " + id, e);
        }
    }

    @Override
    public boolean existsDocument(String id) {
        String sql = "SELECT 1 FROM DOCUMENT WHERE id = ?";

        try (Connection conn = DBConnect.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }

        } catch (SQLException e) {
            throw new DataAccessException("Lỗi kiểm tra tài liệu", e);
        }
    }

    @Override
    public void insertDocument(Document document) {
        String sql = """
                INSERT INTO DOCUMENT (id, title, author, category)
                VALUES (?, ?, ?, ?)
                """;

        try (Connection conn = DBConnect.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, document.getId());
            ps.setString(2, document.getTitle());
            ps.setString(3, document.getAuthor());
            ps.setString(4, document.getCategory());

            ps.executeUpdate();

        } catch (SQLException e) {
            throw new DataAccessException("Không thể thêm tài liệu", e);
        }
    }

    @Override
    public boolean updateDocument(Document document) {
        String sql = """
                UPDATE DOCUMENT
                SET title = ?, author = ?, category = ?
                WHERE id = ?
                """;

        try (Connection conn = DBConnect.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, document.getTitle());
            ps.setString(2, document.getAuthor());
            ps.setString(3, document.getCategory());
            ps.setString(4, document.getId());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            throw new DataAccessException("Không thể cập nhật tài liệu", e);
        }
    }

    @Override
    public boolean deleteDocument(String id) {
        String deleteCopies = "DELETE FROM DOCUMENT_COPY WHERE document_id = ?";
        String deleteDocument = "DELETE FROM DOCUMENT WHERE id = ?";

        try (Connection conn = DBConnect.getConnection()) {
            conn.setAutoCommit(false);

            try {
                try (PreparedStatement ps = conn.prepareStatement(deleteCopies)) {
                    ps.setString(1, id);
                    ps.executeUpdate();
                }

                int affectedRows;

                try (PreparedStatement ps = conn.prepareStatement(deleteDocument)) {
                    ps.setString(1, id);
                    affectedRows = ps.executeUpdate();
                }

                conn.commit();
                return affectedRows > 0;

            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new DataAccessException("Không thể xóa tài liệu " + id, e);
        }
    }

    // =====================================================
    // 2. DOCUMENT COPY CRUD
    // =====================================================

    @Override
    public boolean existsCopy(String copyId) {
        String sql = "SELECT 1 FROM DOCUMENT_COPY WHERE id = ?";

        try (Connection conn = DBConnect.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, copyId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }

        } catch (SQLException e) {
            throw new DataAccessException("Lỗi kiểm tra bản sao", e);
        }
    }

    @Override
    public Optional<DocumentCopy> findCopyById(String copyId) {
        String sql = """
                SELECT id, document_id, status
                FROM DOCUMENT_COPY
                WHERE id = ?
                """;

        try (Connection conn = DBConnect.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, copyId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    DocumentCopy copy = new DocumentCopy(
                            rs.getString("id"),
                            rs.getString("document_id"),
                            CopyStatus.valueOf(rs.getString("status"))
                    );

                    return Optional.of(copy);
                }

                return Optional.empty();
            }

        } catch (SQLException e) {
            throw new DataAccessException("Không thể tìm bản sao " + copyId, e);
        }
    }

    @Override
    public void insertCopy(DocumentCopy copy) {
        String sql = """
                INSERT INTO DOCUMENT_COPY (id, document_id, status)
                VALUES (?, ?, ?)
                """;

        try (Connection conn = DBConnect.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, copy.getId());
            ps.setString(2, copy.getDocumentId());
            ps.setString(3, copy.getStatus().name());

            ps.executeUpdate();

        } catch (SQLException e) {
            throw new DataAccessException("Không thể thêm bản sao", e);
        }
    }

    @Override
    public boolean updateCopyStatus(String copyId, CopyStatus status) {
        String sql = "UPDATE DOCUMENT_COPY SET status = ? WHERE id = ?";

        try (Connection conn = DBConnect.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, status.name());
            ps.setString(2, copyId);

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            throw new DataAccessException("Không thể cập nhật trạng thái bản sao", e);
        }
    }

    @Override
    public boolean deleteCopy(String copyId) {
        String sql = "DELETE FROM DOCUMENT_COPY WHERE id = ?";

        try (Connection conn = DBConnect.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, copyId);

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            throw new DataAccessException("Không thể xóa bản sao " + copyId, e);
        }
    }

    // =====================================================
    // 3. SEARCH + SORT + PAGINATION
    // =====================================================


        @Override
        public Page<Document> search(
                SearchCriteria criteria,
                SortOption sort,
                int page,
                int size) {

            if (page < 1 || size < 1) {
                throw new IllegalArgumentException("Trang và kích thước phải lớn hơn 0");
            }

            if (criteria == null) {
                criteria = new SearchCriteria(null, null, null, null);
            }

            if (sort == null) {
                sort = SortOption.ID_ASC;
            }

            // 1. Xây dựng điều kiện tìm kiếm
            StringBuilder where = new StringBuilder(" WHERE 1 = 1 ");
            List<Object> params = new ArrayList<>();

            if (criteria.hasTitle()) {
                where.append(" AND d.title LIKE ? ");
                params.add("%" + criteria.title().trim() + "%");
            }

            if (criteria.hasAuthor()) {
                where.append(" AND d.author LIKE ? ");
                params.add("%" + criteria.author().trim() + "%");
            }

            if (criteria.hasCategory()) {
                where.append(" AND d.category LIKE ? ");
                params.add("%" + criteria.category().trim() + "%");
            }

            if (criteria.hasStatus()) {
                where.append("""
                        AND EXISTS (
                            SELECT 1
                            FROM DOCUMENT_COPY sc
                            WHERE sc.document_id = d.id
                            AND sc.status = ?
                        )
                        """);
                params.add(criteria.status().name());
            }

            // 2. Đếm tổng số tài liệu phù hợp điều kiện
            String countSql = "SELECT COUNT(*) FROM DOCUMENT d " + where;

            // 3. Chuyển ORDER BY từ alias d sang alias pd
            // Các giá trị này đến từ enum SortOption cố định, không phải input người dùng.
            String pagedOrderBy = sort.getOrderBySql().replace("d.", "pd.");

            // 4. Phân trang tài liệu trước, sau đó mới JOIN bản sao
            String dataSql =
                    "WITH PagedDocuments AS ( " +
                    "    SELECT d.id, d.title, d.author, d.category " +
                    "    FROM DOCUMENT d " +
                        where +
                    "    ORDER BY " + sort.getOrderBySql() + " " +
                    "    OFFSET ? ROWS FETCH NEXT ? ROWS ONLY " +
                    ") " +
                    "SELECT pd.id, pd.title, pd.author, pd.category, " +
                    "       c.id AS copy_id, c.status " +
                    "FROM PagedDocuments pd " +
                    "LEFT JOIN DOCUMENT_COPY c ON pd.id = c.document_id " +
                    "ORDER BY " + pagedOrderBy + ", c.id ASC";

            try (Connection conn = DBConnect.getConnection()) {

                long totalItems;

                // 5. Thực hiện truy vấn COUNT
                try (PreparedStatement ps = conn.prepareStatement(countSql)) {
                    bindParameters(ps, params);

                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        totalItems = rs.getLong(1);
                    }
                }

                // 6. Lấy danh sách tài liệu của trang hiện tại
                Map<String, Document> documents = new LinkedHashMap<>();

                try (PreparedStatement ps = conn.prepareStatement(dataSql)) {

                    // Gắn các tham số tìm kiếm trước
                    int nextIndex = bindParameters(ps, params);

                    // Sau đó mới gắn OFFSET và FETCH
                    ps.setInt(nextIndex++, (page - 1) * size);
                    ps.setInt(nextIndex, size);

                    try (ResultSet rs = ps.executeQuery()) {

                        while (rs.next()) {
                            String documentId = rs.getString("id");

                            Document document = documents.get(documentId);

                            // Tạo Document nếu chưa có trong Map
                            if (document == null) {
                                document = new Document(
                                        documentId,
                                        rs.getString("title"),
                                        rs.getString("author"),
                                        rs.getString("category")
                                );

                                documents.put(documentId, document);
                            }

                            // Thêm bản sao nếu tài liệu có bản sao
                            String copyId = rs.getString("copy_id");

                            if (copyId != null) {
                                document.getCopies().add(new DocumentCopy(
                                        copyId,
                                        documentId,
                                        CopyStatus.valueOf(rs.getString("status"))
                                ));
                            }
                        }
                    }
                }

                // 7. Chuyển Map thành List và trả về Page
                List<Document> result = documents.values()
                        .stream()
                        .toList();

                return new Page<>(result, page, size, totalItems);

            } catch (SQLException e) {
                throw new DataAccessException("Lỗi tìm kiếm tài liệu", e);
            }
        }

    private int bindParameters(PreparedStatement ps, List<Object> params)
            throws SQLException {

        int index = 1;

        for (Object param : params) {
            if (param instanceof String value) {
                ps.setString(index++, value);
            } else {
                ps.setObject(index++, param);
            }
        }

        return index;
    }

    // =====================================================
    // 4. TRANSACTION: INSERT MANY COPIES
    // =====================================================

    @Override
    public void insertCopies(List<DocumentCopy> copies) {
        if (copies == null || copies.isEmpty()) {
            return;
        }

        String sql = """
                INSERT INTO DOCUMENT_COPY (id, document_id, status)
                VALUES (?, ?, ?)
                """;

        try (Connection conn = DBConnect.getConnection()) {
            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(sql)) {

                for (DocumentCopy copy : copies) {
                    ps.setString(1, copy.getId());
                    ps.setString(2, copy.getDocumentId());
                    ps.setString(3, copy.getStatus().name());
                    ps.addBatch();
                }

                ps.executeBatch();
                conn.commit();

            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new DataAccessException("Không thể thêm nhiều bản sao", e);
        }
    }

    // =====================================================
    // 5. TRANSACTION: UPDATE MANY COPIES BY IDS
    // =====================================================

    @Override
    public int updateCopyStatusByIds(List<String> copyIds, CopyStatus status) {
        if (copyIds == null || copyIds.isEmpty()) {
            return 0;
        }

        String sql = "UPDATE DOCUMENT_COPY SET status = ? WHERE id = ?";

        try (Connection conn = DBConnect.getConnection()) {
            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (String id : copyIds) {
                    ps.setString(1, status.name());
                    ps.setString(2, id);
                    ps.addBatch();
                }

                int[] results = ps.executeBatch();
                int updated = 0;

                for (int result : results) {
                    if (result == Statement.EXECUTE_FAILED) {
                        throw new SQLException("Có bản sao cập nhật thất bại");
                    }

                    if (result == 0) {
                        throw new SQLException("Không tìm thấy một hoặc nhiều bản sao");
                    }

                    if (result == Statement.SUCCESS_NO_INFO) {
                        updated++;
                    } else {
                        updated += result;
                    }
                }

                conn.commit();
                return updated;

            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new DataAccessException("Không thể cập nhật nhiều bản sao", e);
        }
    }

    // =====================================================
    // 6. UPDATE MANY COPIES BY CONDITIONS
    // =====================================================

    @Override
    public int updateCopyStatusByCondition(BulkStatusCondition condition) {
        if (condition == null) {
            throw new IllegalArgumentException("Điều kiện không được để trống");
        }

        StringBuilder sql = new StringBuilder("""
                UPDATE c
                SET c.status = ?
                FROM DOCUMENT_COPY c
                INNER JOIN DOCUMENT d ON d.id = c.document_id
                WHERE 1 = 1
                """);

        List<Object> params = new ArrayList<>();

        params.add(condition.toStatus().name());

        if (condition.hasDocumentId()) {
            sql.append(" AND d.id = ? ");
            params.add(condition.documentId());
        }

        if (condition.hasCategory()) {
            sql.append(" AND d.category = ? ");
            params.add(condition.category());
        }

        if (condition.fromStatus() != null) {
            sql.append(" AND c.status = ? ");
            params.add(condition.fromStatus().name());
        }

        try (Connection conn = DBConnect.getConnection()) {
            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                bindParameters(ps, params);

                int updated = ps.executeUpdate();

                conn.commit();
                return updated;

            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new DataAccessException(
                    "Không thể cập nhật trạng thái theo điều kiện", e);
        }
    }
}
