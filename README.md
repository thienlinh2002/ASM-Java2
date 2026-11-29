# Assignment Java 2 – Quản lý tài liệu thư viện

Project khởi đầu cho Assignment môn **Lập trình Java 2 (MOB1024)**.

- **Giai đoạn 1 (lưu bằng file): đã có code hoàn chỉnh.** Đọc kỹ để hiểu kiến trúc, rồi dùng làm mẫu.
- **Giai đoạn 2 (SQL Server + JDBC): chỉ có khung.** Bạn tự hoàn thiện các chỗ đánh dấu `// TODO GĐ2`.

## 1. Mở và chạy project

1. Clone repo về máy rồi mở bằng Eclipse: **File › Import › General › Existing Projects into Workspace**, chọn thư mục vừa clone. Cần JDK 17 trở lên.
2. Driver SQL Server `lib/mssql-jdbc-12.6.3.jre11.jar` đã được khai báo sẵn trong Build Path.
3. Chạy `src/library/Main.java` rồi chọn **1. File** để dùng thử Giai đoạn 1. Dữ liệu được lưu ở `data/library.dat`.
4. Chuẩn bị cho Giai đoạn 2:
   - Chạy `sql/library_db.sql` trong SSMS để tạo database `library_db`, 2 bảng và dữ liệu mẫu.
   - Sửa `USER` / `PASSWORD` trong `src/library/repository/jdbc/DBConnect.java` cho đúng SQL Server trên máy bạn.
   - Chạy lại `Main` và chọn **2. SQL Server**.

> Nếu đường dẫn thư mục có dấu tiếng Việt mà JDBC báo `No suitable driver found`, hãy chuyển project ra thư mục không dấu, ví dụ `D:\Java2\Assignment`.

## 2. Kiến trúc

```
ui/ConsoleApp, Input             menu, nhập/xuất – không biết dữ liệu nằm ở file hay CSDL
        │
service/LibraryService           kiểm tra dữ liệu, trùng mã (Exception), nghiệp vụ
service/Statistics               thống kê bằng Stream API
        │  chỉ làm việc với INTERFACE
repository/DocumentRepository    "hợp đồng" chung cho cả 2 giai đoạn
   ├── file/FileDocumentRepository   Giai đoạn 1: Map + List, ObjectStream   ✔ có sẵn
   └── jdbc/JdbcDocumentRepository   Giai đoạn 2: JDBC, JOIN, Transaction    ✎ bạn làm
```

Vì Service và giao diện chỉ dùng interface `DocumentRepository`, nên đổi cách lưu chỉ cần đổi chỗ `new` trong `Main`. Đây là ý “hai giai đoạn liên kết mượt” của đề.

## 3. Những gì đã có sẵn

| Thành phần | File |
|---|---|
| Model, quan hệ 1–N bằng `List`, `Serializable` | `model/Document`, `model/DocumentCopy` |
| Trạng thái bằng Enum | `model/CopyStatus` (`GOOD`, `DAMAGED`, `LOST`) |
| Kiểu dữ liệu cho phần nâng cao | `model/SearchCriteria`, `SortOption`, `Page`, `BulkStatusCondition` |
| Exception | `DuplicateIdException`, `NotFoundException` (checked), `DataAccessException` (unchecked) |
| Lưu/đọc file bằng I/O Streams, quản lý bằng `Map` | `repository/file/FileDocumentRepository` |
| Kiểm tra dữ liệu, kiểm tra trùng mã | `service/LibraryService` |
| Menu 1–5: xem (phân trang), thêm, sửa, xóa tài liệu, quản lý bản sao | `ui/ConsoleApp` |
| Script tạo CSDL, kết nối JDBC | `sql/library_db.sql`, `repository/jdbc/DBConnect` |

## 4. Việc cần làm – Giai đoạn 2

Mở **Window › Show View › Tasks** trong Eclipse để thấy hết các `TODO GĐ2`. Chức năng nào chưa làm, khi chạy chỉ báo “Chức năng chưa làm”, chương trình không bị dừng.

Nên làm theo thứ tự dưới đây. Làm xong bước nào thì chạy chế độ **2. SQL Server** để thử ngay bước đó.

| # | Việc cần làm | Ở đâu | Yêu cầu kỹ thuật |
|---|---|---|---|
| 1 | CRUD tài liệu: `findAll`, `findById`, `existsDocument`, `insertDocument`, `updateDocument`, `deleteDocument` | `JdbcDocumentRepository` | PreparedStatement, **LEFT JOIN** để lấy kèm bản sao, xóa trong **Transaction** |
| 2 | CRUD bản sao: `existsCopy`, `findCopyById`, `insertCopy`, `updateCopyStatus`, `deleteCopy` | `JdbcDocumentRepository` | PreparedStatement |
| 3 | Tìm kiếm nhiều tiêu chí + sắp xếp + phân trang: `search` | `JdbcDocumentRepository` | WHERE động, `ORDER BY`, `OFFSET … FETCH NEXT …` |
| 4 | Thêm nhiều bản sao cùng lúc: `insertCopies` và `LibraryService.addCopies` | repository + service | **Transaction** + Batch |
| 5 | Đổi trạng thái nhiều bản sao: `updateCopyStatusByIds`, `updateCopyStatusByCondition` (cả ở repository và service) | repository + service | **Transaction**, `UPDATE … JOIN` |
| 6 | Thống kê: `Statistics.of`, `percentByStatus` | `service/Statistics` | **Stream API + Lambda** |
| 7 | Menu 6 (tìm kiếm nâng cao), 7 (cập nhật hàng loạt), 8 (thống kê) | `ui/ConsoleApp` | |
| 8 | Liên kết 2 giai đoạn: menu 9 chuyển dữ liệu từ file sang CSDL (`LibraryService.importFrom`) | service + `ConsoleApp` | |

Gợi ý:
- Mỗi method TODO đều có comment gợi ý các bước làm.
- `FileDocumentRepository` làm đúng các chức năng đó, chỉ khác là làm trên bộ nhớ. Đọc nó để hiểu method cần trả về gì.
- Không ghép chuỗi người dùng nhập vào câu SQL. Mọi giá trị đều phải truyền qua dấu `?` của PreparedStatement.

## 5. Tự kiểm tra trước khi nộp

- [ ] Chạy chế độ File: thêm, sửa, xóa tài liệu và bản sao; nhập trùng mã thì báo lỗi; thoát ra mở lại dữ liệu vẫn còn.
- [ ] Chạy chế độ SQL Server: làm lại các thao tác trên, mở SSMS kiểm tra dữ liệu trong 2 bảng.
- [ ] Tìm kiếm kết hợp nhiều tiêu chí, đổi kiểu sắp xếp, chuyển qua lại giữa các trang.
- [ ] Thêm 5 bản sao cùng lúc. Đổi trạng thái theo danh sách có 1 mã sai thì **không bản nào** bị đổi (rollback).
- [ ] Thống kê hiện đúng số liệu.
- [ ] Menu 9 chuyển được dữ liệu file sang CSDL, chạy lần 2 không bị nhân đôi dữ liệu.
- [ ] Không còn `TODO GĐ2` nào trong Tasks.
