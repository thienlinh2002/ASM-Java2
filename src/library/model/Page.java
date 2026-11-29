package library.model;

import java.util.List;

/**
 * Một trang dữ liệu khi phân trang.
 *
 * @param items      các phần tử của trang hiện tại
 * @param page       số trang hiện tại (bắt đầu từ 1)
 * @param size       số phần tử tối đa mỗi trang
 * @param totalItems tổng số phần tử thỏa điều kiện (của tất cả các trang)
 */
public record Page<T>(List<T> items, int page, int size, long totalItems) {

    public int totalPages() {
        return (int) Math.max(1, (totalItems + size - 1) / size); // làm tròn lên
    }

    public boolean hasNext() {
        return page < totalPages();
    }

    public boolean hasPrevious() {
        return page > 1;
    }
}
