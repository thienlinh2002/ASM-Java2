
package library.ui;

import library.exception.DataAccessException;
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
import library.service.LibraryService;
import library.service.Statistics;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Giao diện menu console. Chỉ gọi LibraryService, không đụng tới file/SQL. */
public class ConsoleApp {

    private static final int PAGE_SIZE = 5;

    private final LibraryService service;
    private final Input in;
    private final DocumentRepository importSource; // nguồn file để chuyển sang DB (null nếu đang ở chế độ file)

    public ConsoleApp(LibraryService service, Input in, DocumentRepository importSource) {
        this.service = service;
        this.in = in;
        this.importSource = importSource;
    }

    public void run() {
        while (true) {
            System.out.println("\n╔════════════════════════════════════════════════╗");
            System.out.println("║        QUẢN LÝ TÀI LIỆU THƯ VIỆN               ║");
            System.out.println("╚════════════════════════════════════════════════╝");
            System.out.println(" Nguồn dữ liệu: " + service.getRepository().getName());
            System.out.println(" 1. Xem danh sách tài liệu (phân trang)");
            System.out.println(" 2. Thêm tài liệu");
            System.out.println(" 3. Sửa tài liệu");
            System.out.println(" 4. Xóa tài liệu");
            System.out.println(" 5. Quản lý bản sao của một tài liệu");
            System.out.println(" 6. Tìm kiếm nâng cao (nhiều tiêu chí + sắp xếp + phân trang)");
            System.out.println(" 7. Cập nhật trạng thái nhiều bản sao cùng lúc");
            System.out.println(" 8. Thống kê");
            if (importSource != null) {
                System.out.println(" 9. Nhập dữ liệu từ file (Giai đoạn 1) vào CSDL");
            }
            System.out.println(" 0. Thoát");

            String choice = in.text("Chọn: ");

            try {
                switch (choice) {
                    case "1" -> browse(SearchCriteria.none(), SortOption.ID_ASC);
                    case "2" -> addDocument();
                    case "3" -> updateDocument();
                    case "4" -> deleteDocument();
                    case "5" -> manageCopies();
                    case "6" -> advancedSearch();
                    case "7" -> bulkUpdate();
                    case "8" -> showStatistics();
                    case "9" -> {
                        if (importSource != null) {
                            importFromFile();
                        } else {
                            System.out.println("! Lựa chọn không hợp lệ");
                        }
                    }
                    case "0" -> {
                        System.out.println("Tạm biệt!");
                        return;
                    }
                    default -> System.out.println("! Lựa chọn không hợp lệ");
                }
            } catch (DuplicateIdException | NotFoundException e) {
                System.out.println("! " + e.getMessage());
            } catch (IllegalArgumentException e) {
                System.out.println("! Dữ liệu không hợp lệ: " + e.getMessage());
            } catch (DataAccessException e) {
                System.out.println("! Lỗi dữ liệu: " + e.getMessage());
            } catch (UnsupportedOperationException e) {
                System.out.println("! Chức năng chưa làm – " + e.getMessage());
            }
        }
    }

    // ===================== TÀI LIỆU =====================

    /** Hiển thị kết quả theo từng trang: n = trang sau, p = trang trước, số = nhảy tới trang, Enter = quay lại. */
    private void browse(SearchCriteria criteria, SortOption sort) {
        int page = 1;

        while (true) {
            Page<Document> result = service.search(criteria, sort, page, PAGE_SIZE);

            // Xử lý trường hợp không có dữ liệu.
            if (result.totalPages() == 0) {
                printDocuments(result.items());
                System.out.println("Chưa có tài liệu phù hợp.");
                return;
            }

            if (page > result.totalPages()) { // vd: xóa bớt dữ liệu làm số trang giảm
                page = result.totalPages();
                continue;
            }

            printDocuments(result.items());

            System.out.printf("Trang %d/%d - Tổng %d tài liệu - Sắp xếp: %s%n",
                    result.page(), result.totalPages(), result.totalItems(), sort.getLabel());

            String cmd = in.text("[n] trang sau  [p] trang trước  [số] tới trang  [Enter] quay lại: ")
                    .toLowerCase();

            if (cmd.equals("n") && result.hasNext()) {
                page++;
            } else if (cmd.equals("p") && result.hasPrevious()) {
                page--;
            } else if (cmd.matches("\\d+")) {
                try {
                    int targetPage = Integer.parseInt(cmd);
                    page = Math.max(1, Math.min(targetPage, result.totalPages()));
                } catch (NumberFormatException e) {
                    System.out.println("! Số trang quá lớn");
                }
            } else if (cmd.isEmpty() || cmd.equals("0")) {
                return;
            } else {
                System.out.println("! Không có trang đó");
            }
        }
    }

    private void addDocument() throws DuplicateIdException {
        System.out.println("--- THÊM TÀI LIỆU ---");

        Document d = new Document(
                in.required("Mã tài liệu: "),
                in.required("Tên tài liệu: "),
                in.required("Tác giả: "),
                in.required("Thể loại: "));

        service.addDocument(d);
        System.out.println("✔ Đã thêm tài liệu " + d.getId());
    }

    private void updateDocument() throws NotFoundException {
        System.out.println("--- SỬA TÀI LIỆU ---");

        Document d = service.getDocument(in.required("Mã tài liệu cần sửa: "));
        System.out.println("Hiện tại: " + d);
        System.out.println("(Enter để giữ nguyên giá trị cũ)");

        String title = in.text("Tên mới: ");
        String author = in.text("Tác giả mới: ");
        String category = in.text("Thể loại mới: ");

        if (!title.isEmpty()) d.setTitle(title);
        if (!author.isEmpty()) d.setAuthor(author);
        if (!category.isEmpty()) d.setCategory(category);

        service.updateDocument(d);
        System.out.println("✔ Đã cập nhật: " + service.getDocument(d.getId()));
    }

    private void deleteDocument() throws NotFoundException {
        System.out.println("--- XÓA TÀI LIỆU ---");

        Document d = service.getDocument(in.required("Mã tài liệu cần xóa: "));
        System.out.println(d);

        if (in.confirm("Xóa tài liệu này và " + d.getCopies().size() + " bản sao của nó?")) {
            service.deleteDocument(d.getId());
            System.out.println("✔ Đã xóa");
        } else {
            System.out.println("Đã hủy");
        }
    }

    // ===================== BẢN SAO =====================

    private void manageCopies() throws NotFoundException {
        String docId = service.getDocument(in.required("Mã tài liệu: ")).getId();

        while (true) {
            Document d = service.getDocument(docId);

            System.out.println("\n--- BẢN SAO CỦA: " + d.getTitle() + " (" + d.getId() + ") ---");
            printCopies(d.getCopies());

            System.out.println(" 1. Thêm 1 bản sao   2. Thêm nhiều bản sao   3. Sửa trạng thái   4. Xóa bản sao   0. Quay lại");

            String c = in.text("Chọn: ");

            try {
                switch (c) {
                    case "1" -> {
                        String copyId = in.required("Mã bản sao (vd " + docId + "-C01): ");
                        CopyStatus status = in.status("Trạng thái", false);

                        service.addCopy(docId, copyId, status);
                        System.out.println("✔ Đã thêm bản sao " + copyId.toUpperCase());
                    }
                    case "2" -> { // GIAI ĐOẠN 2: cần hoàn thiện LibraryService.addCopies + repository.insertCopies
                        int qty = in.integer("Số lượng bản sao cần thêm: ", 1, 100);
                        CopyStatus status = in.status("Trạng thái", false);

                        System.out.println("✔ Đã thêm (transaction): " + service.addCopies(docId, qty, status));
                    }
                    case "3" -> {
                        String copyId = in.required("Mã bản sao: ");
                        checkCopyBelongs(d, copyId);

                        service.updateCopyStatus(copyId, in.status("Trạng thái mới", false));
                        System.out.println("✔ Đã cập nhật");
                    }
                    case "4" -> {
                        String copyId = in.required("Mã bản sao cần xóa: ");
                        checkCopyBelongs(d, copyId);

                        service.deleteCopy(copyId);
                        System.out.println("✔ Đã xóa");
                    }
                    case "0" -> {
                        return;
                    }
                    default -> System.out.println("! Lựa chọn không hợp lệ");
                }
            } catch (DuplicateIdException | NotFoundException e) {
                System.out.println("! " + e.getMessage());
            } catch (IllegalArgumentException | DataAccessException e) {
                System.out.println("! " + e.getMessage());
            } catch (UnsupportedOperationException e) {
                System.out.println("! Chức năng chưa làm – " + e.getMessage());
            }
        }
    }

    /** Chỉ cho sửa/xóa bản sao thuộc đúng tài liệu đang chọn. */
    private void checkCopyBelongs(Document d, String copyId) throws NotFoundException {
        boolean belongs = d.getCopies().stream()
                .anyMatch(c -> c.getId().equalsIgnoreCase(copyId.trim()));

        if (!belongs) {
            throw new NotFoundException("bản sao thuộc tài liệu " + d.getId(), copyId);
        }
    }

    // ===================== NÂNG CAO – GIAI ĐOẠN 2 =====================

    /**
     * Menu 6. Tìm kiếm theo nhiều tiêu chí:
     *   - Tên tài liệu
     *   - Tác giả
     *   - Thể loại
     *   - Trạng thái bản sao
     *   - Kiểu sắp xếp
     *
     * Enter ở các tiêu chí là bỏ qua tiêu chí đó.
     * Kết quả được hiển thị bằng browse() nên có phân trang.
     */
    private void advancedSearch() {
        System.out.println("\n--- TÌM KIẾM NÂNG CAO ---");
        System.out.println("(Nhấn Enter nếu không muốn lọc theo tiêu chí đó)");

        String title = in.text("Tên tài liệu: ");
        String author = in.text("Tác giả: ");
        String category = in.text("Thể loại: ");
        CopyStatus status = in.status("Trạng thái bản sao", true);

        SearchCriteria criteria = new SearchCriteria(
                title.isEmpty() ? null : title,
                author.isEmpty() ? null : author,
                category.isEmpty() ? null : category,
                status
        );

        System.out.println("\n--- CHỌN KIỂU SẮP XẾP ---");

        SortOption[] options = SortOption.values();

        for (int i = 0; i < options.length; i++) {
            System.out.printf(" %d. %s%n", i + 1, options[i].getLabel());
        }

        int choice = in.integer("Chọn kiểu sắp xếp: ", 1, options.length);
        SortOption sort = options[choice - 1];

        System.out.println("\nĐang tìm kiếm...");
        browse(criteria, sort);
    }

    /**
     * Menu 7. Có 2 cách cập nhật:
     *   1. Theo danh sách mã bản sao.
     *   2. Theo điều kiện: mã tài liệu / thể loại / trạng thái hiện tại.
     *
     * Cập nhật theo điều kiện cần xác nhận trước khi thực hiện.
     */
    private void bulkUpdate() {
        System.out.println("\n--- CẬP NHẬT TRẠNG THÁI HÀNG LOẠT ---");
        System.out.println(" 1. Cập nhật theo danh sách mã bản sao");
        System.out.println(" 2. Cập nhật theo điều kiện");
        System.out.println(" 0. Quay lại");

        String choice = in.text("Chọn: ");

        switch (choice) {
            case "1" -> {
                System.out.println("\nVí dụ: TL001-C01, TL001-C02, TL002-C01");

                String rawIds = in.required("Nhập danh sách mã bản sao: ");

                List<String> copyIds = Arrays.stream(rawIds.split(","))
                        .map(String::trim)
                        .filter(id -> !id.isEmpty())
                        .distinct()
                        .collect(Collectors.toList());

                if (copyIds.isEmpty()) {
                    System.out.println("! Danh sách mã không hợp lệ");
                    return;
                }

                CopyStatus newStatus = in.status("Trạng thái mới", false);

                System.out.println("Số mã bản sao nhập vào: " + copyIds.size());

                if (!in.confirm("Xác nhận cập nhật trạng thái cho danh sách này?")) {
                    System.out.println("Đã hủy");
                    return;
                }

                int updated = service.updateCopyStatusByIds(copyIds, newStatus);

                System.out.println("✔ Đã cập nhật " + updated + " bản sao");
            }

            case "2" -> {
                System.out.println("\n--- ĐIỀU KIỆN CẬP NHẬT ---");
                System.out.println("(Enter để bỏ qua từng điều kiện)");

                String documentId = in.text("Mã tài liệu: ");
                String category = in.text("Thể loại: ");
                CopyStatus fromStatus = in.status("Trạng thái hiện tại", true);

                if (documentId.isEmpty() && category.isEmpty() && fromStatus == null) {
                    System.out.println("! Phải nhập ít nhất một điều kiện để tránh cập nhật toàn bộ bản sao");
                    return;
                }

                CopyStatus toStatus = in.status("Trạng thái mới", false);

                BulkStatusCondition condition = new BulkStatusCondition(
                        documentId.isEmpty() ? null : documentId,
                        category.isEmpty() ? null : category,
                        fromStatus,
                        toStatus
                );

                System.out.println("\nĐiều kiện cập nhật:");
                System.out.println("- Mã tài liệu: " + (documentId.isEmpty() ? "Không giới hạn" : documentId));
                System.out.println("- Thể loại: " + (category.isEmpty() ? "Không giới hạn" : category));
                System.out.println("- Trạng thái hiện tại: " + (fromStatus == null ? "Không giới hạn" : fromStatus.getLabel()));
                System.out.println("- Trạng thái mới: " + toStatus.getLabel());

                if (!in.confirm("Bạn có chắc chắn muốn cập nhật các bản sao thỏa điều kiện trên?")) {
                    System.out.println("Đã hủy");
                    return;
                }

                int updated = service.updateCopyStatusByCondition(condition);

                System.out.println("✔ Đã cập nhật " + updated + " bản sao");
            }

            case "0" -> {
                return;
            }

            default -> System.out.println("! Lựa chọn không hợp lệ");
        }
    }

    /**
     * Menu 8. Gọi service.statistics() rồi in:
     * tổng tài liệu, tổng bản sao, bản sao theo trạng thái (kèm %),
     * số tài liệu theo thể loại, top 3 tài liệu nhiều bản tốt,
     * tài liệu cần bổ sung, top tác giả.
     */
    private void showStatistics() {
        System.out.println("\n========== THỐNG KÊ THƯ VIỆN ==========");

        Statistics stats = service.statistics();

        // 1. Tổng quan
        System.out.println("\n--- 1. TỔNG QUAN ---");
        System.out.println("Tổng số tài liệu : " + stats.totalDocuments());
        System.out.println("Tổng số bản sao  : " + stats.totalCopies());

        // 2. Số lượng bản sao theo trạng thái
        System.out.println("\n--- 2. BẢN SAO THEO TRẠNG THÁI ---");

        Map<CopyStatus, Double> percentages = stats.percentByStatus();

        for (CopyStatus status : CopyStatus.values()) {
            long count = stats.copiesByStatus().getOrDefault(status, 0L);
            double percent = percentages.getOrDefault(status, 0.0);

            System.out.printf("%-15s : %5d bản sao (%6.2f%%)%n",
                    status.getLabel(), count, percent);
        }

        // 3. Số tài liệu theo thể loại
        System.out.println("\n--- 3. SỐ TÀI LIỆU THEO THỂ LOẠI ---");

        if (stats.documentsByCategory().isEmpty()) {
            System.out.println("(Chưa có dữ liệu)");
        } else {
            stats.documentsByCategory().forEach((category, count) ->
                    System.out.printf("%-25s : %d tài liệu%n", category, count));
        }

        // 4. Top 3 tài liệu có nhiều bản sao tốt nhất
        System.out.println("\n--- 4. TOP 3 TÀI LIỆU CÓ NHIỀU BẢN SAO TỐT ---");

        if (stats.topGoodCopies().isEmpty()) {
            System.out.println("(Chưa có dữ liệu)");
        } else {
            int rank = 1;

            for (Document d : stats.topGoodCopies()) {
                System.out.printf("%d. %s - %s | %d bản tốt%n",
                        rank++,
                        d.getId(),
                        d.getTitle(),
                        d.countCopies(CopyStatus.GOOD));
            }
        }

        // 5. Tài liệu không còn bản sao tốt
        System.out.println("\n--- 5. TÀI LIỆU CẦN BỔ SUNG BẢN SAO ---");

        if (stats.needMoreCopies().isEmpty()) {
            System.out.println("(Không có tài liệu nào cần bổ sung)");
        } else {
            for (Document d : stats.needMoreCopies()) {
                System.out.printf("- %s | %s | Tác giả: %s%n",
                        d.getId(), d.getTitle(), d.getAuthor());
            }
        }

        // 6. Top 3 tác giả có nhiều tài liệu nhất
        System.out.println("\n--- 6. TOP 3 TÁC GIẢ CÓ NHIỀU TÀI LIỆU NHẤT ---");

        if (stats.topAuthors().isEmpty()) {
            System.out.println("(Chưa có dữ liệu)");
        } else {
            int rank = 1;

            for (Map.Entry<String, Long> entry : stats.topAuthors().entrySet()) {
                System.out.printf("%d. %-25s : %d tài liệu%n",
                        rank++, entry.getKey(), entry.getValue());
            }
        }

        System.out.println("\n========================================");
    }

    /**
     * Menu 9 (chỉ hiện khi chạy chế độ SQL Server). Chuyển dữ liệu file của Giai đoạn 1 vào CSDL:
     * in số tài liệu trong importSource, hỏi xác nhận, gọi service.importFrom(importSource) và in kết quả.
     */
    private void importFromFile() {
        if (importSource == null) {
            System.out.println("! Chức năng chỉ dùng khi chạy với CSDL");
            return;
        }

        System.out.println("\n--- NHẬP DỮ LIỆU TỪ FILE VÀO CSDL ---");

        // Đọc dữ liệu từ nguồn file để thống kê trước khi import.
        List<Document> sourceDocuments = importSource.findAll();

        long totalCopies = sourceDocuments.stream()
                .mapToLong(d -> d.getCopies().size())
                .sum();

        System.out.println("Nguồn dữ liệu: " + importSource.getName());
        System.out.println("Số tài liệu trong file: " + sourceDocuments.size());
        System.out.println("Số bản sao trong file: " + totalCopies);

        if (sourceDocuments.isEmpty()) {
            System.out.println("! File không có dữ liệu để nhập");
            return;
        }

        System.out.println("\nLưu ý: dữ liệu đã tồn tại trong CSDL sẽ được bỏ qua.");

        if (!in.confirm("Bạn có muốn nhập dữ liệu từ file vào CSDL?")) {
            System.out.println("Đã hủy");
            return;
        }

        // importFrom trả về mảng gồm:
        // [0] = số tài liệu được thêm
        // [1] = số bản sao được thêm
        int[] result = service.importFrom(importSource);

        System.out.println("\n✔ IMPORT HOÀN TẤT");
        System.out.println("Số tài liệu đã thêm : " + result[0]);
        System.out.println("Số bản sao đã thêm  : " + result[1]);
    }

    // ===================== IN DỮ LIỆU =====================

    private void printDocuments(List<Document> docs) {
        System.out.println("-".repeat(130));
        System.out.printf("%-7s | %-32s | %-20s | %-20s | %s%n",
                "Mã", "Tên tài liệu", "Tác giả", "Thể loại", "Bản sao");
        System.out.println("-".repeat(130));

        if (docs.isEmpty()) {
            System.out.println("(Không có tài liệu nào)");
        }

        docs.forEach(System.out::println);
        System.out.println("-".repeat(130));
    }

    private void printCopies(List<DocumentCopy> copies) {
        if (copies.isEmpty()) {
            System.out.println("(Chưa có bản sao)");
            return;
        }

        System.out.printf("%-12s | %-8s | %s%n", "Mã bản sao", "Tài liệu", "Trạng thái");
        copies.forEach(System.out::println);
    }
}
