# Kế hoạch báo cáo BTL OOP — OurCraft

## 1. Mẫu báo cáo HUST tham khảo

Các mẫu BTL OOP của HUST/SoICT thường thống nhất ở ba điểm:

- **Quy cách:** giấy A4; Times New Roman 13pt; giãn dòng 1,15; căn đều hai bên; lề trái 3,5 cm, phải 2,5 cm, trên/dưới 2,5 cm; có mục lục, đánh số trang và danh mục tài liệu tham khảo.
- **Độ dài:** phần nội dung chính khoảng 15–25 trang (một số môn quy định 15–25 trang, không tính bìa và phụ lục).
- **Bố cục:** bìa → mục lục → giới thiệu đề tài → phân tích/thiết kế → hiện thực/kết quả → kiểm thử/đánh giá → kết luận và hướng phát triển → tài liệu tham khảo. Báo cáo OOP thường được yêu cầu thêm sơ đồ lớp/UML và bảng phân công thành viên.

Nguồn tham khảo chính:

- Quy định học phần IT4060, SoICT HUST: 15–25 trang, Times New Roman 13pt, giãn dòng 1,15, lề trái 3,5 cm, phải 2,5 cm, trên/dưới 2,5 cm, bắt buộc mục lục và tài liệu tham khảo — <https://users.soict.hust.edu.vn/tungbt/it4060>
- Bài thực hành Lập trình hướng đối tượng IT3600, SoICT HUST — <https://users.soict.hust.edu.vn/trungtt/uploads/tutorials/OOP%20Tutorials.pdf>
- Tổng hợp tài liệu OOP HUST (có mục bài tập lớn) — <https://tailieuhust.com/lap-trinh-huong-doi-tuong-hust/>

## 2. Cấu trúc áp dụng cho OurCraft

Bản báo cáo đã viết theo hướng **tóm tắt**, ưu tiên quyết định thiết kế thay vì liệt kê toàn bộ mã nguồn.

| Phần | Nội dung | Số trang dự kiến |
|---|---|---:|
| Bìa | Thông tin trường, học phần, đề tài, giảng viên, nhóm, 4 thành viên | 1 |
| Mục lục | Tự động sinh số trang từ HTML | 1 |
| Chương 1 | Bối cảnh, mục tiêu, phạm vi, công nghệ, phân công và đánh giá thành viên | 3 |
| Chương 2 | Kiến trúc 3 tầng, 4 tính chất OOP, cây kế thừa, design patterns | 6 |
| Chương 3 | Chức năng đạt được, thống kê mã nguồn, kiểm thử và đánh giá | 2 |
| Chương 4 | Bài học, hạn chế, hướng phát triển | 1 |
| Tài liệu tham khảo | 6 mục, có nguồn học thuật và tài liệu framework | 1 |
| **Tổng** | | **15** |

Điểm đã lược bớt so với một báo cáo đầy đủ:

- Không dán danh sách 185 tệp hay toàn bộ cây lớp; chỉ giữ 3 hình và 2 bảng tóm tắt.
- Không trình bày lại lý thuyết OOP; mỗi tính chất gắn trực tiếp với một module của OurCraft.
- Không đưa code dài; chỉ giữ một đoạn ngắn minh họa đa hình trong `World.updateEntities()`.
- Các phần save/load, multiplayer, crafting được đưa vào “Hạn chế” và “Hướng phát triển” thay vì mô tả như đã có.

## 3. File đã tạo

```
report/
├── report.html              # Nguồn HTML, CSS nhúng, sửa trực tiếp được
├── BaoCao_OurCraft_OOP.pdf  # Bản in 15 trang, đã kiểm tra bố cục
├── assets/                  # 3 sơ đồ SVG mới, vẽ lại cho dễ đọc
│   ├── kien-truc.svg
│   ├── cay-block.svg
│   └── cay-entity.svg
├── make_diagrams.py         # Script sinh lại 3 sơ đồ SVG
├── export_pdf.sh            # Script xuất lại PDF
└── PLAN.md                  # File này
```

## 4. Việc nhóm cần làm trước khi nộp (khoảng 20–30 phút)

1. **Điền thông tin còn trống trên bìa:** tên giảng viên hướng dẫn, nhóm, lớp. Mở `report.html`, tìm dòng `Giảng viên hướng dẫn` và `Nhóm:`.
2. **Đối chiếu phân công:** bảng 1.2 đang gán vai trò theo thứ tự 4 thành viên trong file `BAO_CAO_OURCRAFT.docx`. Nếu nhóm đổi người phụ trách, sửa cột “Phần việc chính” và “Vai trò chính” trên bìa.
3. **Kiểm tra điểm đánh giá:** báo cáo đang ghi 10/10 cho cả 4 thành viên, khớp với bản tóm tắt cũ. Nếu giảng viên yêu cầu điểm khác, sửa bảng 1.2.
4. **Bổ sung ảnh chụp màn hình nếu có:** hiện báo cáo chỉ dùng sơ đồ vì trong repo chưa có ảnh gameplay. Nếu nhóm có ảnh, chèn thêm 1–2 ảnh vào mục 3.1 (giữ nguyên khổ, thêm `figcaption`).
5. **Kiểm tra yêu cầu riêng của giảng viên:** có thể cần thêm Use Case, sơ đồ lớp chi tiết hoặc phụ lục mã nguồn. Bản này đã có sơ đồ kiến trúc, cây kế thừa và bảng design patterns; nếu cần UML đầy đủ, bổ sung ở phụ lục để không làm tăng phần thân.
6. **Xuất lại PDF** sau khi sửa (xem mục 5) và mở kiểm tra 3 chỗ: bìa, mục lục, trang cuối.

## 5. Cách sửa và xuất PDF

Sửa trực tiếp `report.html` bằng bất kỳ editor nào. Nếu cần sửa sơ đồ, chỉnh `make_diagrams.py` rồi chạy:

```bash
cd /home/dungte12/Projects/Ourcraft/report
python3 make_diagrams.py
./export_pdf.sh
```

Ba sơ đồ mới dùng SVG nên chữ sắc nét khi in và có thể mở trực tiếp bằng trình duyệt để phóng to kiểm tra.

Nếu máy chưa có WeasyPrint:

```bash
python3 -m venv .venv
.venv/bin/pip install weasyprint
./export_pdf.sh
```

`export_pdf.sh` ưu tiên `.venv/bin/weasyprint`, sau đó `weasyprint` trong PATH. Có thể mở `report.html` bằng trình duyệt để xem nhanh, nhưng **không in bằng Chrome** nếu muốn giữ số trang tự động trong mục lục; Chrome không hỗ trợ đầy đủ CSS paged media như WeasyPrint.

## 6. Ba điểm nên nhấn khi bảo vệ

1. **Kiến trúc một chiều:** `client → world → core`; tầng world không phụ thuộc OpenGL nên kiểm thử được trên CPU.
2. **Flyweight + đa hình:** 33 block và 56 item là singleton bất biến, dữ liệu ô chỉ là byte ID; `World` gọi `entity.update()` trên `List<Entity>`.
3. **Tách đúng is-a và can-do:** `Block` không kế thừa `Entity`; Ngựa/Lừa ngang hàng dưới `EquineMob`; chỉ loài tương tác được mới implements `Interactable`.

## 7. Ghi chú về số liệu

Các số liệu trong báo cáo được lấy từ `README.md`, `OOP.md` và đếm trực tiếp trên mã nguồn:

- 185 tệp Java chính (2 + 4 + 135 + 44), 20 bộ kiểm thử.
- 33 block, 56 item độc lập + 32 `BlockItem`, 23 mob, 5 biome, 3 trạng thái thời tiết.
- Thế giới 4000 × 256 × 2048, chunk 250 × 16 × 128.
- 5 bản nhạc nền, hơn 340 hiệu ứng âm thanh.

Nếu nhóm cập nhật mã nguồn sau thời điểm này, chạy lại các lệnh đếm trong `README.md` hoặc sửa trực tiếp các con số trong Chương 3.
