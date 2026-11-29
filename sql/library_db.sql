/* =====================================================================
   ASSIGNMENT LẬP TRÌNH JAVA 2 - QUẢN LÝ TÀI LIỆU THƯ VIỆN (GIAI ĐOẠN 2)
   - Tạo database library_db
   - Bảng DOCUMENT (1) --- (N) DOCUMENT_COPY
   - Dữ liệu mẫu
   ===================================================================== */

IF DB_ID('library_db') IS NOT NULL
BEGIN
    ALTER DATABASE library_db SET SINGLE_USER WITH ROLLBACK IMMEDIATE;
    DROP DATABASE library_db;
END
GO

CREATE DATABASE library_db;
GO

USE library_db;
GO

/* ---------- Bảng tài liệu ----------
   COLLATE Vietnamese_CI_AS: so sánh / sắp xếp đúng thứ tự tiếng Việt, không phân biệt hoa thường */
CREATE TABLE DOCUMENT (
    id       VARCHAR(20)   NOT NULL PRIMARY KEY,
    title    NVARCHAR(200) COLLATE Vietnamese_CI_AS NOT NULL,
    author   NVARCHAR(100) COLLATE Vietnamese_CI_AS NOT NULL,
    category NVARCHAR(100) COLLATE Vietnamese_CI_AS NOT NULL
);
GO

/* ---------- Bảng bản sao ----------
   document_id là khóa ngoại trỏ về DOCUMENT(id)  => quan hệ 1 - N
   status chỉ nhận 3 giá trị tương ứng enum CopyStatus trong Java */
CREATE TABLE DOCUMENT_COPY (
    id          VARCHAR(30) NOT NULL PRIMARY KEY,
    document_id VARCHAR(20) NOT NULL,
    status      VARCHAR(20) NOT NULL DEFAULT 'GOOD',
    CONSTRAINT FK_COPY_DOCUMENT FOREIGN KEY (document_id) REFERENCES DOCUMENT(id),
    CONSTRAINT CK_COPY_STATUS CHECK (status IN ('GOOD', 'DAMAGED', 'LOST'))
);
GO

CREATE INDEX IX_COPY_DOCUMENT ON DOCUMENT_COPY(document_id);
GO

/* ---------- Dữ liệu mẫu ---------- */
INSERT INTO DOCUMENT (id, title, author, category) VALUES
('TL001', N'Lập trình Java cơ bản',              N'Phạm Văn Ất',        N'Công nghệ thông tin'),
('TL002', N'Cấu trúc dữ liệu và giải thuật',     N'Lê Minh Hoàng',      N'Công nghệ thông tin'),
('TL003', N'Clean Code',                         N'Robert C. Martin',   N'Công nghệ thông tin'),
('TL004', N'Head First Design Patterns',         N'Eric Freeman',       N'Công nghệ thông tin'),
('TL005', N'Đắc nhân tâm',                       N'Dale Carnegie',      N'Kỹ năng sống'),
('TL006', N'Nhà giả kim',                        N'Paulo Coelho',       N'Văn học'),
('TL007', N'Dế Mèn phiêu lưu ký',                N'Tô Hoài',            N'Văn học'),
('TL008', N'Số đỏ',                              N'Vũ Trọng Phụng',     N'Văn học'),
('TL009', N'Kinh tế học vĩ mô',                  N'N. Gregory Mankiw',  N'Kinh tế'),
('TL010', N'Nguyên lý kế toán',                  N'Nguyễn Văn Công',    N'Kinh tế'),
('TL011', N'Tư duy nhanh và chậm',               N'Daniel Kahneman',    N'Kỹ năng sống'),
('TL012', N'Cơ sở dữ liệu SQL Server',           N'Phạm Văn Ất',        N'Công nghệ thông tin');
GO

INSERT INTO DOCUMENT_COPY (id, document_id, status) VALUES
('TL001-C01', 'TL001', 'GOOD'),    ('TL001-C02', 'TL001', 'GOOD'),    ('TL001-C03', 'TL001', 'DAMAGED'),
('TL002-C01', 'TL002', 'GOOD'),    ('TL002-C02', 'TL002', 'LOST'),
('TL003-C01', 'TL003', 'GOOD'),    ('TL003-C02', 'TL003', 'GOOD'),    ('TL003-C03', 'TL003', 'GOOD'),
('TL004-C01', 'TL004', 'DAMAGED'),
('TL005-C01', 'TL005', 'GOOD'),    ('TL005-C02', 'TL005', 'GOOD'),
('TL006-C01', 'TL006', 'GOOD'),    ('TL006-C02', 'TL006', 'DAMAGED'), ('TL006-C03', 'TL006', 'LOST'),
('TL007-C01', 'TL007', 'GOOD'),
('TL008-C01', 'TL008', 'LOST'),
('TL009-C01', 'TL009', 'GOOD'),    ('TL009-C02', 'TL009', 'GOOD'),
('TL010-C01', 'TL010', 'DAMAGED'), ('TL010-C02', 'TL010', 'GOOD'),
('TL011-C01', 'TL011', 'GOOD');
-- TL012 cố ý chưa có bản sao nào
GO

/* ---------- Kiểm tra: JOIN đếm bản sao theo trạng thái ---------- */
SELECT d.id, d.title,
       COUNT(c.id)                                         AS total_copies,
       SUM(CASE WHEN c.status = 'GOOD'    THEN 1 ELSE 0 END) AS good,
       SUM(CASE WHEN c.status = 'DAMAGED' THEN 1 ELSE 0 END) AS damaged,
       SUM(CASE WHEN c.status = 'LOST'    THEN 1 ELSE 0 END) AS lost
FROM DOCUMENT d
LEFT JOIN DOCUMENT_COPY c ON c.document_id = d.id
GROUP BY d.id, d.title
ORDER BY d.id;
GO
