
package library.service;

import library.exception.DuplicateIdException;
import library.exception.NotFoundException;
import library.model.BulkStatusCondition;
import library.model.CopyStatus;
import library.model.Document;
import library.model.DocumentCopy;
import library.model.Page;
import library.model.SearchCriteria;
import library.model.SortOption;
import library.repository.DocumentRepository;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Tầng nghiệp vụ: kiểm tra dữ liệu, kiểm tra trùng mã, rồi mới gọi Repository.
 * Không biết (và không cần biết) dữ liệu đang được lưu ở file hay CSDL.
 */
public class LibraryService {

    private final DocumentRepository repository;

    public LibraryService(DocumentRepository repository) {
        this.repository = repository;
    }

    public DocumentRepository getRepository() {
        return repository;
    }

    // ===================== TÀI LIỆU =====================

    public List<Document> getAllDocuments() {
        return repository.findAll();
    }

    public Document getDocument(String id) throws NotFoundException {
        return repository.findById(normalizeId(id))
                .orElseThrow(() -> new NotFoundException("tài liệu", id));
    }

    public void addDocument(Document d) throws DuplicateIdException {
        d.setId(normalizeId(d.getId()));
        validate(d);
        if (repository.existsDocument(d.getId())) {
            throw new DuplicateIdException("Tài liệu", d.getId());
        }
        repository.insertDocument(d);
    }

    public void updateDocument(Document d) throws NotFoundException {
        d.setId(normalizeId(d.getId()));
        validate(d);
        if (!repository.updateDocument(d)) {
            throw new NotFoundException("tài liệu", d.getId());
        }
    }

    public void deleteDocument(String id) throws NotFoundException {
        if (!repository.deleteDocument(normalizeId(id))) {
            throw new NotFoundException("tài liệu", id);
        }
    }

    // ===================== BẢN SAO =====================

    public List<DocumentCopy> getCopies(String documentId) throws NotFoundException {
        return getDocument(documentId).getCopies();
    }

    public void addCopy(String documentId, String copyId, CopyStatus status)
            throws NotFoundException, DuplicateIdException {
        String docId = normalizeId(documentId);
        String cId = normalizeId(copyId);
        if (!repository.existsDocument(docId)) {
            throw new NotFoundException("tài liệu", docId);
        }
        if (repository.existsCopy(cId)) {
            throw new DuplicateIdException("Bản sao", cId);
        }
        repository.insertCopy(new DocumentCopy(cId, docId, status));
    }

    /**
     * GIAI ĐOẠN 2 – Thêm nhiều bản sao cùng lúc, mã tự sinh dạng TL001-C04, TL001-C05...
     * Trả về danh sách mã đã tạo.
     * Gợi ý: kiểm tra 1 <= quantity <= 100; lấy tài liệu; sinh mã tiếp theo (bỏ qua mã đã tồn tại);
     * gom thành List<DocumentCopy> rồi gọi repository.insertCopies(...) MỘT lần (transaction ở tầng repository).
     */
    public List<String> addCopies(String documentId, int quantity, CopyStatus status)
            throws NotFoundException {

        // Kiểm tra số lượng bản sao cần thêm.
        if (quantity < 1 || quantity > 100) {
            throw new IllegalArgumentException("Số lượng bản sao phải từ 1 đến 100");
        }

        if (status == null) {
            throw new IllegalArgumentException("Trạng thái bản sao không hợp lệ");
        }

        // Chuẩn hóa mã tài liệu.
        String docId = normalizeId(documentId);

        // Kiểm tra tài liệu có tồn tại hay không.
        Document document = repository.findById(docId)
                .orElseThrow(() -> new NotFoundException("tài liệu", docId));

        // Lấy danh sách mã bản sao hiện có của tài liệu.
        Set<String> existingIds = document.getCopies().stream()
                .map(copy -> copy.getId().toUpperCase(Locale.ROOT))
                .collect(Collectors.toSet());

        List<DocumentCopy> newCopies = new ArrayList<>();
        List<String> generatedIds = new ArrayList<>();

        int number = 1;

        // Sinh mã cho đến khi đủ số lượng yêu cầu.
        while (newCopies.size() < quantity) {

            String copyId = String.format("%s-C%02d", docId, number);
            number++;

            // Bỏ qua mã đã tồn tại trong tài liệu hoặc toàn bộ CSDL.
            if (existingIds.contains(copyId) || repository.existsCopy(copyId)) {
                continue;
            }

            newCopies.add(new DocumentCopy(copyId, docId, status));
            generatedIds.add(copyId);

            // Đánh dấu mã vừa sinh để tránh trùng trong chính danh sách mới.
            existingIds.add(copyId);
        }

        // Chỉ gọi Repository một lần để thêm toàn bộ bản sao.
        // Repository chịu trách nhiệm Transaction.
        repository.insertCopies(newCopies);

        return generatedIds;
    }

    public void updateCopyStatus(String copyId, CopyStatus status) throws NotFoundException {
        if (!repository.updateCopyStatus(normalizeId(copyId), status)) {
            throw new NotFoundException("bản sao", copyId);
        }
    }

    public void deleteCopy(String copyId) throws NotFoundException {
        if (!repository.deleteCopy(normalizeId(copyId))) {
            throw new NotFoundException("bản sao", copyId);
        }
    }

    /**
     * GIAI ĐOẠN 2 – Đổi trạng thái nhiều bản sao theo danh sách mã.
     * Gợi ý: chuẩn hóa danh sách bằng Stream (trim, bỏ rỗng, viết hoa, distinct); rỗng thì ném
     * IllegalArgumentException; rồi gọi repository.updateCopyStatusByIds(...).
     */
    public int updateCopyStatusByIds(List<String> copyIds, CopyStatus status) {

        if (copyIds == null) {
            throw new IllegalArgumentException("Danh sách mã bản sao không được null");
        }

        if (status == null) {
            throw new IllegalArgumentException("Trạng thái mới không hợp lệ");
        }

        // Chuẩn hóa danh sách mã bằng Stream API và Lambda.
        List<String> normalizedIds = copyIds.stream()
                .filter(id -> id != null)
                .map(String::trim)
                .filter(id -> !id.isEmpty())
                .map(id -> id.toUpperCase(Locale.ROOT))
                .distinct()
                .toList();

        if (normalizedIds.isEmpty()) {
            throw new IllegalArgumentException("Phải nhập ít nhất một mã bản sao");
        }

        // Chuyển danh sách đã chuẩn hóa xuống Repository.
        return repository.updateCopyStatusByIds(normalizedIds, status);
    }

    /** GIAI ĐOẠN 2 – Đổi trạng thái mọi bản sao thỏa điều kiện. */
    public int updateCopyStatusByCondition(BulkStatusCondition condition) {

        if (condition == null) {
            throw new IllegalArgumentException("Điều kiện cập nhật không được null");
        }

        if (condition.toStatus() == null) {
            throw new IllegalArgumentException("Trạng thái mới không hợp lệ");
        }

        // Repository sẽ xây dựng câu SQL UPDATE dựa trên các điều kiện.
        return repository.updateCopyStatusByCondition(condition);
    }

    // ===================== TÌM KIẾM / PHÂN TRANG =====================

    public Page<Document> search(SearchCriteria criteria, SortOption sort, int page, int size) {
        if (page < 1 || size < 1) {
            throw new IllegalArgumentException("Số trang và kích thước trang phải >= 1");
        }
        return repository.search(criteria, sort, page, size);
    }

    // ===================== THỐNG KÊ (Stream API + Lambda) =====================

    public Statistics statistics() {
        return Statistics.of(repository.findAll());
    }

    // ===================== CHUYỂN DỮ LIỆU GIỮA 2 NGUỒN =====================

    /**
     * GIAI ĐOẠN 2 – Chép toàn bộ tài liệu + bản sao từ nguồn khác (vd file của Giai đoạn 1) vào repository hiện tại.
     * Tài liệu/bản sao đã tồn tại (trùng mã) sẽ được bỏ qua.
     *
     * @return mảng {số tài liệu đã thêm, số bản sao đã thêm}
     */
    public int[] importFrom(DocumentRepository source) {

        if (source == null) {
            throw new IllegalArgumentException("Nguồn dữ liệu không được null");
        }

        int numDocsAdded = 0;
        int numCopiesAdded = 0;

        List<DocumentCopy> copiesToImport = new ArrayList<>();

        // Lấy toàn bộ tài liệu từ nguồn dữ liệu cũ.
        List<Document> sourceDocuments = source.findAll();

        // Lưu mã bản sao đã được chọn để import, tránh trùng trong nguồn.
        Set<String> selectedCopyIds = new HashSet<>();

        for (Document sourceDocument : sourceDocuments) {

            String documentId = normalizeId(sourceDocument.getId());

            // Kiểm tra tài liệu đã tồn tại trong repository đích chưa.
            if (!repository.existsDocument(documentId)) {

                // Tạo Document mới KHÔNG kèm danh sách bản sao.
                Document newDocument = new Document(
                        documentId,
                        sourceDocument.getTitle(),
                        sourceDocument.getAuthor(),
                        sourceDocument.getCategory()
                );

                repository.insertDocument(newDocument);
                numDocsAdded++;
            }

            // Kiểm tra và gom các bản sao chưa tồn tại.
            for (DocumentCopy sourceCopy : sourceDocument.getCopies()) {

                String copyId = normalizeId(sourceCopy.getId());

                if (!selectedCopyIds.add(copyId)) {
                    continue;
                }

                if (!repository.existsCopy(copyId)) {

                    copiesToImport.add(new DocumentCopy(
                            copyId,
                            documentId,
                            sourceCopy.getStatus()
                    ));
                }
            }
        }

        // Thêm tất cả bản sao bằng một lần gọi Repository.
        // Repository chịu trách nhiệm Transaction.
        if (!copiesToImport.isEmpty()) {
            repository.insertCopies(copiesToImport);
            numCopiesAdded = copiesToImport.size();
        }

        return new int[]{numDocsAdded, numCopiesAdded};
    }

    // ===================== KIỂM TRA DỮ LIỆU =====================

    private static String normalizeId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Mã không được để trống");
        }
        String result = id.trim().toUpperCase();
        if (!result.matches("[A-Z0-9_-]{1,30}")) {
            throw new IllegalArgumentException("Mã chỉ gồm chữ không dấu, số, '-' hoặc '_' (tối đa 30 ký tự)");
        }
        return result;
    }

    private static void validate(Document d) {
        if (d.getId().length() > 20) {
            throw new IllegalArgumentException("Mã tài liệu tối đa 20 ký tự");
        }
        requireText(d.getTitle(), "Tên tài liệu", 200);
        requireText(d.getAuthor(), "Tác giả", 100);
        requireText(d.getCategory(), "Thể loại", 100);
        d.setTitle(d.getTitle().trim());
        d.setAuthor(d.getAuthor().trim());
        d.setCategory(d.getCategory().trim());
    }

    private static void requireText(String value, String field, int max) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " không được để trống");
        }
        if (value.trim().length() > max) {
            throw new IllegalArgumentException(field + " tối đa " + max + " ký tự");
        }
    }
}
