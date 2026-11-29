package library.ui;

import library.model.CopyStatus;

import java.util.Scanner;

/** Các hàm nhập liệu an toàn từ bàn phím (nhập sai thì hỏi lại, không làm dừng chương trình). */
public class Input {

    private final Scanner sc = new Scanner(System.in);

    public String text(String prompt) {
        System.out.print(prompt);
        if (!sc.hasNextLine()) {
            return "0"; // hết input (vd chạy bằng file test) -> coi như chọn Thoát
        }
        return sc.nextLine().trim();
    }

    public String required(String prompt) {
        while (true) {
            String s = text(prompt);
            if (!s.isEmpty()) {
                return s;
            }
            System.out.println("  ! Không được để trống");
        }
    }

    public int integer(String prompt, int min, int max) {
        while (true) {
            String s = text(prompt);
            try {
                int value = Integer.parseInt(s);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                // rơi xuống thông báo bên dưới
            }
            System.out.printf("  ! Nhập số nguyên từ %d đến %d%n", min, max);
        }
    }

    /** Chọn trạng thái 1-3. Nếu allowEmpty = true, Enter để bỏ qua (trả về null). */
    public CopyStatus status(String prompt, boolean allowEmpty) {
        StringBuilder menu = new StringBuilder(prompt).append(" (");
        for (CopyStatus s : CopyStatus.values()) {
            menu.append(s.ordinal() + 1).append(". ").append(s.getLabel()).append("  ");
        }
        menu.append(allowEmpty ? "| Enter = bỏ qua): " : "): ");
        while (true) {
            String s = text(menu.toString());
            if (s.isEmpty() && allowEmpty) {
                return null;
            }
            try {
                return CopyStatus.fromChoice(Integer.parseInt(s));
            } catch (IllegalArgumentException e) { // NumberFormatException cũng là con của lớp này
                System.out.println("  ! Chọn 1, 2 hoặc 3");
            }
        }
    }

    public boolean confirm(String prompt) {
        return text(prompt + " (y/n): ").equalsIgnoreCase("y");
    }
}
