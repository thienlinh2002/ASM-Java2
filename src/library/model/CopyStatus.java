package library.model;

/** Trạng thái của một bản sao tài liệu. Tên hằng (GOOD...) cũng là giá trị lưu trong CSDL. */
public enum CopyStatus {
    GOOD("Còn tốt"),
    DAMAGED("Hư hỏng"),
    LOST("Mất");

    private final String label;

    CopyStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Chọn trạng thái theo số thứ tự 1, 2, 3 (dùng cho menu). */
    public static CopyStatus fromChoice(int choice) {
        CopyStatus[] all = values();
        if (choice < 1 || choice > all.length) {
            throw new IllegalArgumentException("Trạng thái không hợp lệ: " + choice);
        }
        return all[choice - 1];
    }
}
