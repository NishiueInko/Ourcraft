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

Bản báo cáo đã viết theo hướng **tóm tắt 10 trang A4**, ưu tiên quyết định thiết kế thay vì liệt kê toàn bộ mã nguồn.

| Phần | Nội dung | Số trang |
|---|---|---:|
| Bìa | Thông tin trường, học phần, đề tài, giảng viên, nhóm, 4 thành viên | 1 |
| Mục lục + tóm tắt | Mục lục tự sinh số trang, kèm đoạn tóm tắt sản phẩm | 1 |
| Chương 1 | Bối cảnh, mục tiêu, phạm vi, công nghệ, phân công và đánh giá | 2 |
| Chương 2 | Kiến trúc, 4 tính chất OOP, cây kế thừa, design patterns | 3 |
| Chương 3 | Chức năng, thống kê, nhóm kiểm thử, đánh giá tổng quan | 2 |
| Chương 4 | Bài học, hạn chế, hướng phát triển | 1 |
| Tài liệu tham khảo + Phụ lục A | 6 nguồn, 6 ảnh chụp sản phẩm | 1 |
| **Tổng** | | **10** |

So với bản 15 trang, bản này đã lược bớt và bổ sung:

- Bỏ bảng phân bố gói riêng, gộp số liệu 2/4/135/44 vào một đoạn văn.
- Bỏ bảng ví dụ đa hình riêng, giữ một đoạn + đoạn code ngắn.
- Gộp bốn mục con 2.2.1–2.2.4 thành bốn đoạn có nhãn đậm, không dùng heading riêng.
- Thu nhỏ ba sơ đồ (14,2 / 14,0 / 13,2 cm), bảng 9,7pt, thân bài 12,5pt, lề trái 3 cm và các lề còn lại 2,2 cm.
- Đưa mục lục và tóm tắt lên cùng trang; chỉ Chương 1 và Chương 4 bắt đầu trang mới, các chương còn lại chảy liên tục để tránh trang trắng.
- Các phần save/load, multiplayer, crafting chỉ nằm ở “Hạn chế” và “Hướng phát triển”.
- Bổ sung Bảng 3.3 (nhóm kiểm thử tiêu biểu), mục 3.4 (đánh giá tổng quan) và Phụ lục A (6 ảnh chụp sản phẩm) để trang 8–10 không bị trống.

Lưu ý: bản 10 trang dùng 12,5pt thay vì 13pt và lề trái 3 cm thay vì 3,5 cm để đạt độ dài. Nếu giảng viên chấm hình thức rất chặt, có thể tăng lại 13pt/3,5 cm; khi đó báo cáo sẽ dài khoảng 11–12 trang.

## 3. File đã tạo

```
report/
├── report.html              # Nguồn HTML, CSS nhúng, sửa trực tiếp được
├── BaoCao_OurCraft_OOP.pdf  # Bản in A4, 10 trang, đã kiểm tra bố cục
├── assets/                  # 3 sơ đồ SVG mới, vẽ lại cho dễ đọc
│   ├── kien-truc.svg
│   ├── cay-block.svg
│   ├── game-*.jpg            # 6 ảnh chụp menu/gameplay/túi đồ
│   └── cay-entity.svg
├── make_diagrams.py         # Script sinh lại 3 sơ đồ SVG
├── export_pdf.sh            # Script xuất lại PDF
└── PLAN.md                  # File này
```

## 4. Việc nhóm cần làm trước khi nộp (khoảng 20–30 phút)

1. **Điền thông tin còn trống trên bìa:** tên giảng viên hướng dẫn, nhóm, lớp. Mở `report.html`, tìm dòng `Giảng viên hướng dẫn` và `Nhóm:`.
2. **Đối chiếu phân công:** bảng 1.2 đang gán vai trò theo thứ tự 4 thành viên trong file `BAO_CAO_OURCRAFT.docx`. Nếu nhóm đổi người phụ trách, sửa cột “Phần việc chính” và “Vai trò chính” trên bìa.
3. **Kiểm tra điểm đánh giá:** báo cáo đang ghi 10/10 cho cả 4 thành viên, khớp với bản tóm tắt cũ. Nếu giảng viên yêu cầu điểm khác, sửa bảng 1.2.
4. **Ảnh chụp sản phẩm:** 6 ảnh đã nằm trong `assets/game-*.jpg` và được chèn ở Phụ lục A. Nếu muốn thay ảnh, chỉ cần ghi đè đúng tên file rồi xuất lại PDF.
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
