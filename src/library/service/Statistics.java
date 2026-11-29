package library.service;

import library.model.CopyStatus;
import library.model.Document;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * GIAI ĐOẠN 2 – Kết quả thống kê, tính bằng Stream API + Lambda trên danh sách đã truy vấn.
 * Các thành phần của record đã có sẵn; sinh viên hoàn thiện of() và percentByStatus().
 *
 * @param totalDocuments      tổng số tài liệu
 * @param totalCopies         tổng số bản sao
 * @param copiesByStatus      số bản sao theo từng trạng thái (trạng thái nào chưa có thì ghi 0)
 * @param documentsByCategory số tài liệu theo thể loại (sắp xếp theo tên thể loại)
 * @param topGoodCopies       top 3 tài liệu có nhiều bản sao "Còn tốt" nhất
 * @param needMoreCopies      tài liệu không còn bản sao "Còn tốt" nào (cần bổ sung)
 * @param topAuthors          top 3 tác giả có nhiều tài liệu nhất
 */
public record Statistics(
        long totalDocuments,
        long totalCopies,
        Map<CopyStatus, Long> copiesByStatus,
        Map<String, Long> documentsByCategory,
        List<Document> topGoodCopies,
        List<Document> needMoreCopies,
        Map<String, Long> topAuthors) {

    /**
     * Gợi ý các thao tác Stream:
     *   - tổng bản sao:     docs.stream().mapToLong(d -> d.getCopies().size()).sum()
     *   - theo trạng thái:  flatMap(d -> d.getCopies().stream()) + Collectors.groupingBy(..., Collectors.counting())
     *   - theo thể loại:    groupingBy(Document::getCategory, TreeMap::new, counting())
     *   - top 3:            sorted(Comparator...reversed()).limit(3)
     *   - cần bổ sung:      filter(d -> d.countCopies(CopyStatus.GOOD) == 0)
     */
    public static Statistics of(List<Document> docs) {
        // TODO GĐ2: tính các số liệu bằng Stream API + Lambda rồi return new Statistics(...)
        throw new UnsupportedOperationException("TODO GĐ2: Statistics.of");
    }

    /** Tỉ lệ % bản sao theo trạng thái (totalCopies = 0 thì 0%). */
    public Map<CopyStatus, Double> percentByStatus() {
        // TODO GĐ2: Stream trên copiesByStatus.entrySet() + Collectors.toMap
        throw new UnsupportedOperationException("TODO GĐ2: Statistics.percentByStatus");
    }

    /** Hàm tiện ích nhỏ để in nhanh 1 map (minh họa Function làm tham số). */
    public static <K, V> String format(Map<K, V> map, Function<K, String> keyLabel) {
        return map.entrySet().stream()
                .map(e -> keyLabel.apply(e.getKey()) + ": " + e.getValue())
                .collect(Collectors.joining(" | "));
    }
}
