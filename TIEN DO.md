# Báo cáo tiến độ kiểm thử & phát triển — Hệ thống GMS HRM

* **Ngày cập nhật:** 31/12/2026
* **Người thực hiện:** QA / Tester (kiểm thử API, UI & E2E)
* **Môi trường kiểm thử:** Backend `http://localhost:8080` | Frontend `http://localhost:5173` (IntelliJ IDEA + JUnit 5 + RestAssured + Playwright, JDK 22)

---

## 1. Phạm vi chức năng thực tế trên hệ thống (đối chiếu UI)

Dựa trên giao diện **Hệ thống GMS HRM**, tổng phạm vi kiểm thử gồm **12 phân hệ nghiệp vụ** cộng **1 phân hệ nền tảng (F02 - Đăng nhập & RBAC)**:

| STT | Phân hệ chức năng | Employee | Admin | Trạng thái kiểm thử hiện tại | Sản phẩm / File hiện có | Tiến độ |
| :-: | :--- | :---: | :---: | :--- | :--- | :---: |
| 0 | **Đăng nhập & Xác thực (F02)** | Có | Có | Đang chạy auto / Có lỗi | `KBKT_Dang_nhap_RBAC`, `F02AuthAndRbacApiTest` (110 API test) | **70%** |
| 1 | **Trợ lý HR AI** | Có | Có | Chưa kiểm thử (Chưa cấu hình RAG API) | — | **0%** |
| 2 | **Danh sách nhân viên** | Không | Có | Chưa viết KBKT | — | **0%** |
| 3 | **Phòng ban** | Có | Có | Chưa viết KBKT | — | **0%** |
| 4 | **Cấu hình công ty** | Có | Có | Chưa viết KBKT | — | **0%** |
| 5 | **Dự án** | Có | Có | Chưa viết KBKT | — | **0%** |
| 6 | **Chấm công** | Có | Có | Chưa viết KBKT | — | **0%** |
| 7 | **Đơn nghỉ phép** | Có | Có | Đã có KBKT (chưa chạy auto) | `KBKT_Nghi_phep-v2.xlsx` | **40%** |
| 8 | **Làm thêm giờ (OT)** | Có | Có | Đã có KBKT (chưa chạy auto) | `KBKT_He_thong_quan_ly_OT-v3.xlsx` | **40%** |
| 9 | **Ngày lễ** | Có | Có | Đã có KBKT (chưa chạy auto) | `KBKT_He_thong_quan_ly_Ngay_le-v2.xlsx` | **40%** |
| 10 | **Thông báo** | Có | Có | Chưa viết KBKT | — | **0%** |
| 11 | **Quản lý thiết bị** | Không | Có | Chưa viết KBKT | — | **0%** |
| 12 | **Phân quyền (RBAC)** | Không | Có | Đang kiểm thử API (15 case fail) | Tích hợp trong `KBKT_Dang_nhap_RBAC` & `F02AuthAndRbacApiTest` | **50%** |

### Tóm tắt % hoàn thành toàn hệ thống (tính trên 13 hạng mục)
* **Đã có kịch bản KBKT:** 5 / 13 hạng mục (**38,5%** — gồm Đăng nhập, Phân quyền, Đơn nghỉ phép, Làm thêm giờ, Ngày lễ).
* **Đang chạy kiểm thử tự động:** 2 / 13 hạng mục (**15,4%** — Đăng nhập & Phân quyền RBAC).
* **Tiến độ QA trung bình toàn hệ thống:** `(70 + 50 + 40 + 40 + 40) / 13` ≈ **18,5%** .

---

## 2. Kết quả chạy tự động gần nhất (`F02AuthAndRbacApiTest`)

* **Tổng số test API đã chạy:** 110
* **Đạt (Pass):** 92 (**83,6%**)
* **Không đạt (Fail):** 18 (**16,4%**)

### Nhóm lỗi / vấn đề ưu tiên cần xử lý
1. **Endpoint/Mapping 404 (`BUG-01`, `BUG-02`, `BUG-03`):** `tc_tc_login_04`, `tc_tc_login_05`, `tc_tc_login_13` kỳ vọng HTTP `400` nhưng nhận `404`.
   * *Hướng xử lý:* Kiểm tra lại `base.url`, context-path và mapping `/api/auth/login` trong backend trước khi chốt lỗi validation.
2. **Phân quyền RBAC (`tc_tc_rbac_01` → `tc_tc_rbac_17`, trừ `12`/`15`):** 15 case fail ở `assertTrue(statusCode == 401 || statusCode == 403)`.
   * *Hướng xử lý:* In thêm `res.statusCode()` và `res.asString()` để xác định do route chưa tồn tại, token mẫu sai định dạng hay thiếu chặn phân quyền.
3. **Trợ lý HR AI:** Giao diện hiện hiển thị *"Chưa cấu hình RAG API"* → chưa thể bắt đầu kiểm thử chức năng này.

---

## 3. Kế hoạch giai đoạn tiếp theo
1. **Ngắn hạn (Tuần này):**
   * Phối hợp dev kiểm tra và khắc phục 18 case fail của `F02AuthAndRbacApiTest`.
   * Hoàn tất chạy **Playwright (UI)** cho luồng Đăng nhập & ẩn/hiện menu đúng theo 2 role (`Admin`: 12 menu, `Employee`: 9 menu).
2. **Trung hạn:**
   * Viết kịch bản KBKT cho 3 phân hệ Admin/Employee ưu tiên kế tiếp: **Danh sách nhân viên**, **Chấm công**, **Phòng ban**.
   * Triển khai script tự động cho **Đơn nghỉ phép**, **Làm thêm giờ (OT)** và **Ngày lễ** từ các file Excel đã chuẩn hóa.
3. **Dài hạn:**
   * Bổ sung KBKT cho **Dự án**, **Cấu hình công ty**, **Thông báo**, **Quản lý thiết bị** và kiểm thử **Trợ lý HR AI** sau khi cấu hình xong RAG API.

---
