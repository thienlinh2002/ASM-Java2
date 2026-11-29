package library.repository.file;

import library.exception.DataAccessException;
import library.model.BulkStatusCondition;
import library.model.CopyStatus;
import library.model.Document;
import library.model.DocumentCopy;
import library.model.Page;
import library.model.SearchCriteria;
import library.model.SortOption;
import library.repository.DocumentRepository;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InvalidClassException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.StreamCorruptedException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * GIAI ĐOẠN 1: lưu dữ liệu bằng file nhị phân (ObjectOutputStream / ObjectInputStream).
 *
 * - Dữ liệu trong bộ nhớ: Map<mã tài liệu, Document>  (tra cứu theo mã nhanh, giữ thứ tự thêm vào)
 * - Quan hệ 1 - N: mỗi Document chứa List<DocumentCopy>
 * - Mỗi thao tác thay đổi dữ liệu đều ghi lại file ngay => tắt chương trình đột ngột không mất dữ liệu
 */
public class FileDocumentRepository implements DocumentRepository {

    private final File file;
    private Map<String, Document> documents = new LinkedHashMap<>();

    public FileDocumentRepository(String filePath) {
        this.file = new File(filePath);
        load();
    }

    @Override
    public String getName() {
        return "File " + file.getPath();
    }

    // ===================== ĐỌC / GHI FILE =====================

    @SuppressWarnings("unchecked")
    private void load() {
        if (!file.exists() || file.length() == 0) {
            documents = new LinkedHashMap<>(); // lần chạy đầu tiên: chưa có file
            return;
        }
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            documents = (Map<String, Document>) ois.readObject();
        } catch (StreamCorruptedException | InvalidClassException e) {
            throw new DataAccessException("File dữ liệu sai định dạng hoặc tạo bởi phiên bản cũ (" + file + ")", e);
        } catch (IOException | ClassNotFoundException e) {
            throw new DataAccessException("Không đọc được file " + file, e);
        }
    }

    private void save() {
        File parent = file.getAbsoluteFile().getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(file))) {
            oos.writeObject(documents);
        } catch (IOException e) {
            throw new DataAccessException("Không ghi được file " + file, e);
        }
    }

    // ===================== TÀI LIỆU =====================

    @Override
    public List<Document> findAll() {
        return new ArrayList<>(documents.values());
    }

    @Override
    public Optional<Document> findById(String id) {
        return Optional.ofNullable(documents.get(key(id)));
    }

    @Override
    public boolean existsDocument(String id) {
        return documents.containsKey(key(id));
    }

    @Override
    public void insertDocument(Document document) {
        documents.put(key(document.getId()), document);
        save();
    }

    @Override
    public boolean updateDocument(Document document) {
        Document old = documents.get(key(document.getId()));
        if (old == null) {
            return false;
        }
        old.setTitle(document.getTitle());
        old.setAuthor(document.getAuthor());
        old.setCategory(document.getCategory());
        save();
        return true;
    }

    @Override
    public boolean deleteDocument(String id) {
        // bản sao nằm bên trong Document nên bị xóa theo
        boolean removed = documents.remove(key(id)) != null;
        if (removed) {
            save();
        }
        return removed;
    }

    // ===================== BẢN SAO =====================

    /** Tìm 1 bản sao trên toàn bộ thư viện (mã bản sao là duy nhất). */
    private Optional<DocumentCopy> locateCopy(String copyId) {
        return documents.values().stream()
                .flatMap(d -> d.getCopies().stream())
                .filter(c -> c.getId().equalsIgnoreCase(copyId))
                .findFirst();
    }

    @Override
    public boolean existsCopy(String copyId) {
        return locateCopy(copyId).isPresent();
    }

    @Override
    public Optional<DocumentCopy> findCopyById(String copyId) {
        return locateCopy(copyId);
    }

    @Override
    public void insertCopy(DocumentCopy copy) {
        Document doc = documents.get(key(copy.getDocumentId()));
        if (doc == null) {
            throw new DataAccessException("Tài liệu " + copy.getDocumentId() + " không tồn tại");
        }
        doc.getCopies().add(copy);
        save();
    }

    @Override
    public boolean updateCopyStatus(String copyId, CopyStatus status) {
        Optional<DocumentCopy> copy = locateCopy(copyId);
        copy.ifPresent(c -> {
            c.setStatus(status);
            save();
        });
        return copy.isPresent();
    }

    @Override
    public boolean deleteCopy(String copyId) {
        for (Document d : documents.values()) {
            if (d.getCopies().removeIf(c -> c.getId().equalsIgnoreCase(copyId))) {
                save();
                return true;
            }
        }
        return false;
    }

    // ===================== NÂNG CAO (xử lý bằng Stream API) =====================

    @Override
    public Page<Document> search(SearchCriteria criteria, SortOption sort, int page, int size) {
        Predicate<Document> filter = d -> true;
        if (criteria.hasTitle()) {
            filter = filter.and(d -> containsIgnoreCase(d.getTitle(), criteria.title()));
        }
        if (criteria.hasAuthor()) {
            filter = filter.and(d -> containsIgnoreCase(d.getAuthor(), criteria.author()));
        }
        if (criteria.hasCategory()) {
            filter = filter.and(d -> containsIgnoreCase(d.getCategory(), criteria.category()));
        }
        if (criteria.hasStatus()) {
            filter = filter.and(d -> d.countCopies(criteria.status()) > 0);
        }

        List<Document> matched = documents.values().stream()
                .filter(filter)
                .sorted(sort.comparator())
                .collect(Collectors.toList());

        List<Document> pageItems = matched.stream()
                .skip((long) (page - 1) * size)   // bỏ qua các trang trước
                .limit(size)                       // lấy đúng 1 trang
                .collect(Collectors.toList());
        return new Page<>(pageItems, page, size, matched.size());
    }

    @Override
    public void insertCopies(List<DocumentCopy> copies) {
        // Kiểm tra TẤT CẢ trước rồi mới thêm => "tất cả hoặc không" giống transaction
        for (DocumentCopy c : copies) {
            if (!existsDocument(c.getDocumentId())) {
                throw new DataAccessException("Tài liệu " + c.getDocumentId() + " không tồn tại");
            }
            if (existsCopy(c.getId())) {
                throw new DataAccessException("Bản sao " + c.getId() + " đã tồn tại");
            }
        }
        copies.forEach(c -> documents.get(key(c.getDocumentId())).getCopies().add(c));
        save();
    }

    @Override
    public int updateCopyStatusByIds(List<String> copyIds, CopyStatus status) {
        List<DocumentCopy> targets = new ArrayList<>();
        for (String id : copyIds) {
            DocumentCopy c = locateCopy(id)
                    .orElseThrow(() -> new DataAccessException("Bản sao " + id + " không tồn tại - không cập nhật bản nào"));
            targets.add(c);
        }
        targets.forEach(c -> c.setStatus(status));
        save();
        return targets.size();
    }

    @Override
    public int updateCopyStatusByCondition(BulkStatusCondition condition) {
        List<DocumentCopy> targets = documents.values().stream()
                .flatMap(d -> d.getCopies().stream().filter(c -> condition.matches(d, c)))
                .collect(Collectors.toList());
        targets.forEach(c -> c.setStatus(condition.toStatus()));
        if (!targets.isEmpty()) {
            save();
        }
        return targets.size();
    }

    // ===================== TIỆN ÍCH =====================

    private static String key(String id) {
        return Objects.requireNonNull(id).trim().toUpperCase();
    }

    private static boolean containsIgnoreCase(String text, String keyword) {
        return text.toLowerCase().contains(keyword.trim().toLowerCase());
    }
}
