package library.model;

/**
 * Điều kiện để cập nhật trạng thái NHIỀU bản sao cùng lúc.
 * Ví dụ: "mọi bản sao HƯ HỎNG của tài liệu thể loại 'Văn học' chuyển thành MẤT".
 *
 * @param documentId  chỉ bản sao của tài liệu này (null = mọi tài liệu)
 * @param category    chỉ bản sao của tài liệu thuộc thể loại này (null = mọi thể loại)
 * @param fromStatus  chỉ bản sao đang ở trạng thái này (null = mọi trạng thái)
 * @param toStatus    trạng thái mới (bắt buộc)
 */
public record BulkStatusCondition(String documentId, String category, CopyStatus fromStatus, CopyStatus toStatus) {

    public BulkStatusCondition {
        if (toStatus == null) {
            throw new IllegalArgumentException("Phải chọn trạng thái mới");
        }
        if (isBlank(documentId) && isBlank(category) && fromStatus == null) {
            // tránh vô tình cập nhật TOÀN BỘ bản sao trong thư viện
            throw new IllegalArgumentException("Cần ít nhất một điều kiện lọc (mã tài liệu, thể loại hoặc trạng thái cũ)");
        }
    }

    public boolean hasDocumentId() {
        return !isBlank(documentId);
    }

    public boolean hasCategory() {
        return !isBlank(category);
    }

    /** Kiểm tra 1 bản sao (thuộc tài liệu doc) có thỏa điều kiện không - dùng cho bản lưu file. */
    public boolean matches(Document doc, DocumentCopy copy) {
        return (!hasDocumentId() || doc.getId().equalsIgnoreCase(documentId))
                && (!hasCategory() || doc.getCategory().equalsIgnoreCase(category))
                && (fromStatus == null || copy.getStatus() == fromStatus);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
