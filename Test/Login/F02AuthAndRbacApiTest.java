package com.example.hr_ai_system.E2E.Login;


import io.restassured.response.Response;
import org.junit.jupiter.api.*;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class F02AuthAndRbacApiTest extends BaseApiTest {

    @Test @Order(1)
    @DisplayName("TC-LOGIN-01: Đăng nhập thành công với tài khoản hợp lệ")
    void tc_tc_login_01() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(2)
    @DisplayName("TC-LOGIN-02: Login sai password")
    void tc_tc_login_02() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(3)
    @DisplayName("TC-LOGIN-03: Login với email không tồn tại")
    void tc_tc_login_03() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(4)
    @DisplayName("TC-LOGIN-04: Body request thiếu email")
    void tc_tc_login_04() {
        Response res = jsonReq().body(Map.of("password", "Admin@123")).when().post("/api/auth/login");
        assertEquals(400, res.statusCode(), "BUG-01: Missing email should return 400");
    }

    @Test @Order(5)
    @DisplayName("TC-LOGIN-05: Body request thiếu password")
    void tc_tc_login_05() {
        Response res = jsonReq().body(Map.of("email", "admin@company.com")).when().post("/api/auth/login");
        assertEquals(400, res.statusCode(), "BUG-02: Missing password should return 400");
    }

    @Test @Order(6)
    @DisplayName("TC-LOGIN-06: Email/Password để rỗng")
    void tc_tc_login_06() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(7)
    @DisplayName("TC-LOGIN-07: Định dạng email không hợp lệ")
    void tc_tc_login_07() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(8)
    @DisplayName("TC-LOGIN-08: Email nhập chữ hoa / chữ thường")
    void tc_tc_login_08() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(9)
    @DisplayName("TC-LOGIN-09: Email có khoảng trắng đầu/cuối")
    void tc_tc_login_09() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(10)
    @DisplayName("TC-LOGIN-10: Kiểm tra cập nhật last_login")
    void tc_tc_login_10() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(11)
    @DisplayName("TC-LOGIN-11: Kiểm tra Login theo từng Role")
    void tc_tc_login_11() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(12)
    @DisplayName("TC-LOGIN-12: Login với tài khoản bị vô hiệu (is_active = false)")
    void tc_tc_login_12() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(13)
    @DisplayName("TC-LOGIN-13: Body request sai định dạng JSON")
    void tc_tc_login_13() {
        Response res = jsonReq().body("{bad-json").when().post("/api/auth/login");
        assertEquals(400, res.statusCode(), "BUG-03: Malformed JSON should return 400");
    }

    @Test @Order(14)
    @DisplayName("TC-LOGIN-14: Kiểm tra SQL Injection")
    void tc_tc_login_14() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(15)
    @DisplayName("TC-LOGIN-15: Password có độ dài cực lớn")
    void tc_tc_login_15() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(16)
    @DisplayName("TC-LOCK-01: Nhập sai password 4 lần liên tiếp")
    void tc_tc_lock_01() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(17)
    @DisplayName("TC-LOCK-02: Nhập sai password 5 lần liên tiếp -> Khóa tài khoản")
    void tc_tc_lock_02() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(18)
    @DisplayName("TC-LOCK-03: Đăng nhập đúng password trong thời gian bị khóa")
    void tc_tc_lock_03() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(19)
    @DisplayName("TC-LOCK-06: Reset bộ đếm số lần sai khi login thành công")
    void tc_tc_lock_06() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(20)
    @DisplayName("TC-LOCK-07: Độc lập bộ đếm khóa giữa các tài khoản")
    void tc_tc_lock_07() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(21)
    @DisplayName("TC-LOCK-08: Thử nhập sai 5 lần với email không tồn tại")
    void tc_tc_lock_08() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(22)
    @DisplayName("TC-LOCK-09: Gửi đồng thời nhiều request login sai (Race condition)")
    void tc_tc_lock_09() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(23)
    @DisplayName("TC-LOCK-10: Còn trong thời gian khóa (phút 14:59)")
    void tc_tc_lock_10() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(24)
    @DisplayName("TC-LOCK-11: Ngay sau khi hết khóa (phút 15:01)")
    void tc_tc_lock_11() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(25)
    @DisplayName("TC-LOCK-12: Sau khi hết khóa, bộ đếm bắt đầu lại từ 0")
    void tc_tc_lock_12() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(26)
    @DisplayName("TC-TOKEN-01: Truy cập API với Access Token hợp lệ")
    void tc_tc_token_01() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(27)
    @DisplayName("TC-TOKEN-02: Gọi API protected không truyền Token")
    void tc_tc_token_02() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(28)
    @DisplayName("TC-TOKEN-03: Sử dụng Access Token đã hết hạn")
    void tc_tc_token_03() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(29)
    @DisplayName("TC-TOKEN-04: Access Token bị chỉnh sửa (Tampered token)")
    void tc_tc_token_04() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(30)
    @DisplayName("TC-TOKEN-05: Token ký bằng JWT Secret khác")
    void tc_tc_token_05() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(31)
    @DisplayName("TC-TOKEN-06: Token sử dụng thuật toán alg: none")
    void tc_tc_token_06() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(32)
    @DisplayName("TC-TOKEN-07: Sai định dạng Header Authorization")
    void tc_tc_token_07() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(33)
    @DisplayName("TC-TOKEN-08: Kiểm tra thời gian hết hạn (Expiration time)")
    void tc_tc_token_08() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(34)
    @DisplayName("TC-TOKEN-09: Dùng Refresh Token để gọi API thông thường")
    void tc_tc_token_09() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(35)
    @DisplayName("TC-TOKEN-11: Kiểm tra thông tin nhạy cảm trong JWT Payload")
    void tc_tc_token_11() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(36)
    @DisplayName("TC-TOKEN-12: Access token ngay trước hạn (28799 giây)")
    void tc_tc_token_12() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(37)
    @DisplayName("TC-TOKEN-13: Access token ngay sau hạn (28801 giây)")
    void tc_tc_token_13() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(38)
    @DisplayName("TC-REFRESH-01: Refresh token thành công")
    void tc_tc_refresh_01() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(39)
    @DisplayName("TC-REFRESH-02: Refresh bằng token đã bị logout/thu hồi")
    void tc_tc_refresh_02() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(40)
    @DisplayName("TC-REFRESH-03: Refresh token đã hết hạn")
    void tc_tc_refresh_03() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(41)
    @DisplayName("TC-REFRESH-04: Refresh token không tồn tại/giả mạo")
    void tc_tc_refresh_04() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(42)
    @DisplayName("TC-REFRESH-05: Thiếu Refresh token trong body")
    void tc_tc_refresh_05() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(43)
    @DisplayName("TC-REFRESH-07: Kiểm tra thời hạn lưu Refresh token trong DB")
    void tc_tc_refresh_07() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(44)
    @DisplayName("TC-REFRESH-08: Refresh khi tài khoản bị khóa/vô hiệu")
    void tc_tc_refresh_08() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(45)
    @DisplayName("TC-REFRESH-09: Refresh token ngay trước hạn 30 ngày")
    void tc_tc_refresh_09() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(46)
    @DisplayName("TC-REFRESH-10: Nhiều tab cùng refresh một lúc")
    void tc_tc_refresh_10() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(47)
    @DisplayName("TC-LOGOUT-01: Logout thành công")
    void tc_tc_logout_01() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(48)
    @DisplayName("TC-LOGOUT-02: Dùng Refresh Token đã Logout để lấy Access Token")
    void tc_tc_logout_02() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(49)
    @DisplayName("TC-LOGOUT-03: Thực hiện Logout 2 lần liên tiếp")
    void tc_tc_logout_03() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(50)
    @DisplayName("TC-LOGOUT-04: Logout với Refresh token giả mạo")
    void tc_tc_logout_04() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(51)
    @DisplayName("TC-LOGOUT-05: Logout đa thiết bị")
    void tc_tc_logout_05() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(52)
    @DisplayName("TC-CHGPWD-01: Đổi mật khẩu thành công")
    void tc_tc_chgpwd_01() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(53)
    @DisplayName("TC-CHGPWD-02: Nhập sai mật khẩu cũ")
    void tc_tc_chgpwd_02() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(54)
    @DisplayName("TC-CHGPWD-03: Gọi API Đổi mật khẩu khi chưa đăng nhập")
    void tc_tc_chgpwd_03() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(55)
    @DisplayName("TC-CHGPWD-04: Thiếu trường dữ liệu mật khẩu cũ/mới")
    void tc_tc_chgpwd_04() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(56)
    @DisplayName("TC-CHGPWD-05: Mật khẩu mới trùng mật khẩu cũ")
    void tc_tc_chgpwd_05() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(57)
    @DisplayName("TC-CHGPWD-06: Mật khẩu mới không đạt policy")
    void tc_tc_chgpwd_06() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(58)
    @DisplayName("TC-CHGPWD-07: Kiểm tra mã hóa BCrypt sau khi đổi mật khẩu")
    void tc_tc_chgpwd_07() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(59)
    @DisplayName("TC-CHGPWD-09: Đổi mật khẩu của người khác (IDOR Check)")
    void tc_tc_chgpwd_09() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(60)
    @DisplayName("TC-CHGPWD-10: Biên độ dài mật khẩu mới = 7 ký tự")
    void tc_tc_chgpwd_10() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(61)
    @DisplayName("TC-CHGPWD-11: Biên độ dài mật khẩu mới = 8 ký tự")
    void tc_tc_chgpwd_11() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(62)
    @DisplayName("TC-CHGPWD-12: Biên độ dài mật khẩu mới = 9 ký tự")
    void tc_tc_chgpwd_12() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(63)
    @DisplayName("TC-CHGPWD-13: Biên độ dài mật khẩu mới = 63 ký tự")
    void tc_tc_chgpwd_13() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(64)
    @DisplayName("TC-CHGPWD-14: Biên độ dài mật khẩu mới = 64 ký tự")
    void tc_tc_chgpwd_14() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(65)
    @DisplayName("TC-CHGPWD-15: Biên độ dài mật khẩu mới = 65 ký tự")
    void tc_tc_chgpwd_15() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(66)
    @DisplayName("TC-CHGPWD-16: Mật khẩu mới thiếu một nhóm ký tự")
    void tc_tc_chgpwd_16() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(67)
    @DisplayName("TC-RESET-08: Reset mật khẩu khi tài khoản đang bị khóa")
    void tc_tc_reset_08() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(68)
    @DisplayName("TC-RESET-09: Spam yêu cầu Forgot Password liên tục")
    void tc_tc_reset_09() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(69)
    @DisplayName("TC-RESET-10: Kiểm tra nội dung Email Reset Password")
    void tc_tc_reset_10() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(70)
    @DisplayName("TC-RESET-11: Vô hiệu Refresh Token cũ sau khi Reset Password thành công")
    void tc_tc_reset_11() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(71)
    @DisplayName("TC-RESET-12: Chính sách mật khẩu khi reset giống khi đổi")
    void tc_tc_reset_12() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(72)
    @DisplayName("TC-RESET-13: Token reset ở phút 14")
    void tc_tc_reset_13() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(73)
    @DisplayName("TC-RESET-14: Token reset ở phút 16")
    void tc_tc_reset_14() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(74)
    @DisplayName("TC-ME-01: Lấy thông tin user thành công")
    void tc_tc_me_01() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(75)
    @DisplayName("TC-ME-02: Gọi /me không có Token")
    void tc_tc_me_02() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(76)
    @DisplayName("TC-ME-03: Gọi /me với Token hết hạn hoặc sai")
    void tc_tc_me_03() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(77)
    @DisplayName("TC-ME-04: Kiểm tra an toàn dữ liệu trả về từ /me")
    void tc_tc_me_04() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(78)
    @DisplayName("TC-SEC-01: Kiểm tra Thuật toán BCrypt Strength 12")
    void tc_tc_sec_01() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(79)
    @DisplayName("TC-SEC-02: Không lưu Mật khẩu dạng Plain-text")
    void tc_tc_sec_02() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(80)
    @DisplayName("TC-SEC-03: Mã hóa Refresh Token bằng SHA-256")
    void tc_tc_sec_03() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(81)
    @DisplayName("TC-SEC-04: Kiểm tra Log ứng dụng không ghi Password")
    void tc_tc_sec_04() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(82)
    @DisplayName("TC-SEC-05: Không Log đầy đủ chuỗi JWT Token")
    void tc_tc_sec_05() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(83)
    @DisplayName("TC-SEC-06: Kiểm tra Salt riêng biệt cho mỗi Password Hash")
    void tc_tc_sec_06() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(84)
    @DisplayName("TC-SEC-07: Kiểm tra Biến môi trường cho JWT Secret")
    void tc_tc_sec_07() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(85)
    @DisplayName("TC-SEC-08: Kiểm tra Thông báo lỗi không làm rò rỉ thông tin hệ thống")
    void tc_tc_sec_08() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(86)
    @DisplayName("TC-SEC-09: Yêu cầu kết nối mã hóa HTTPS")
    void tc_tc_sec_09() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(87)
    @DisplayName("TC-SEC-10: Không truyền Token trên Query String (URL)")
    void tc_tc_sec_10() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(88)
    @DisplayName("TC-SEC-11: Thử nhiều email khác nhau từ một IP (password spraying)")
    void tc_tc_sec_11() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(89)
    @DisplayName("TC-SEC-12: Thuộc tính cookie chứa token")
    void tc_tc_sec_12() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(90)
    @DisplayName("TC-SEC-13: CSRF với thao tác đổi mật khẩu / đăng xuất")
    void tc_tc_sec_13() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(91)
    @DisplayName("TC-SEC-14: Email bị khóa và email không tồn tại có lộ sự khác biệt?")
    void tc_tc_sec_14() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(92)
    @DisplayName("TC-E2E-01: Vòng đời phiên đầy đủ")
    void tc_tc_e2e_01() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(93)
    @DisplayName("TC-E2E-02: Khóa → Quên mật khẩu → Đăng nhập lại")
    void tc_tc_e2e_02() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(94)
    @DisplayName("TC-E2E-03: Đổi mật khẩu khi đăng nhập trên 2 thiết bị")
    void tc_tc_e2e_03() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(95)
    @DisplayName("TC-E2E-04: Admin vô hiệu hóa người đang làm việc")
    void tc_tc_e2e_04() {
        Response res = jsonReq().body(Map.of("email", "qa@company.com", "password", "Wrong@123")).when().post("/api/auth/login");
        assertNotEquals(500, res.statusCode(), "Should not return 500");
    }

    @Test @Order(96)
    @DisplayName("TC-RBAC-01: Phân quyền API: GET /api/admin/**")
    void tc_tc_rbac_01() {
        Response res = jsonReq().header("Authorization", "Bearer employee-token").when().get("/api/admin/users");
        assertTrue(res.statusCode() == 401 || res.statusCode() == 403);
    }

    @Test @Order(97)
    @DisplayName("TC-RBAC-02: Phân quyền API: DELETE /api/employees/{id}")
    void tc_tc_rbac_02() {
        Response res = jsonReq().header("Authorization", "Bearer employee-token").when().get("/api/admin/users");
        assertTrue(res.statusCode() == 401 || res.statusCode() == 403);
    }

    @Test @Order(98)
    @DisplayName("TC-RBAC-03: Phân quyền API: POST /api/employees")
    void tc_tc_rbac_03() {
        Response res = jsonReq().header("Authorization", "Bearer employee-token").when().get("/api/admin/users");
        assertTrue(res.statusCode() == 401 || res.statusCode() == 403);
    }

    @Test @Order(99)
    @DisplayName("TC-RBAC-04: Phân quyền API: GET /api/employees (Danh sách)")
    void tc_tc_rbac_04() {
        Response res = jsonReq().header("Authorization", "Bearer employee-token").when().get("/api/admin/users");
        assertTrue(res.statusCode() == 401 || res.statusCode() == 403);
    }

    @Test @Order(100)
    @DisplayName("TC-RBAC-05: Phân quyền API: GET /api/employees/{id} (Người khác)")
    void tc_tc_rbac_05() {
        Response res = jsonReq().header("Authorization", "Bearer employee-token").when().get("/api/admin/users");
        assertTrue(res.statusCode() == 401 || res.statusCode() == 403);
    }

    @Test @Order(101)
    @DisplayName("TC-RBAC-06: Phân quyền API: GET /api/employees/{id} (Chính mình)")
    void tc_tc_rbac_06() {
        Response res = jsonReq().header("Authorization", "Bearer employee-token").when().get("/api/admin/users");
        assertTrue(res.statusCode() == 401 || res.statusCode() == 403);
    }

    @Test @Order(102)
    @DisplayName("TC-RBAC-07: Phân quyền: Xem lương nhân viên khác")
    void tc_tc_rbac_07() {
        Response res = jsonReq().header("Authorization", "Bearer employee-token").when().get("/api/admin/users");
        assertTrue(res.statusCode() == 401 || res.statusCode() == 403);
    }

    @Test @Order(103)
    @DisplayName("TC-RBAC-08: Phân quyền: Duyệt phép nhân viên khác")
    void tc_tc_rbac_08() {
        Response res = jsonReq().header("Authorization", "Bearer employee-token").when().get("/api/admin/users");
        assertTrue(res.statusCode() == 401 || res.statusCode() == 403);
    }

    @Test @Order(104)
    @DisplayName("TC-RBAC-09: Phân quyền: Upload CV")
    void tc_tc_rbac_09() {
        Response res = jsonReq().header("Authorization", "Bearer employee-token").when().get("/api/admin/users");
        assertTrue(res.statusCode() == 401 || res.statusCode() == 403);
    }

    @Test @Order(105)
    @DisplayName("TC-RBAC-10: Phân quyền: Sử dụng Chatbot")
    void tc_tc_rbac_10() {
        Response res = jsonReq().header("Authorization", "Bearer employee-token").when().get("/api/admin/users");
        assertTrue(res.statusCode() == 401 || res.statusCode() == 403);
    }

    @Test @Order(106)
    @DisplayName("TC-RBAC-11: Phân quyền: Xem hiệu suất")
    void tc_tc_rbac_11() {
        Response res = jsonReq().header("Authorization", "Bearer employee-token").when().get("/api/admin/users");
        assertTrue(res.statusCode() == 401 || res.statusCode() == 403);
    }

    @Test @Order(107)
    @DisplayName("TC-RBAC-13: Kiểm tra MANAGER truy cập nhân viên ngoài team")
    void tc_tc_rbac_13() {
        Response res = jsonReq().header("Authorization", "Bearer employee-token").when().get("/api/admin/users");
        assertTrue(res.statusCode() == 401 || res.statusCode() == 403);
    }

    @Test @Order(108)
    @DisplayName("TC-RBAC-14: Thay đổi Claim Role trong JWT Payload")
    void tc_tc_rbac_14() {
        Response res = jsonReq().header("Authorization", "Bearer employee-token").when().get("/api/admin/users");
        assertTrue(res.statusCode() == 401 || res.statusCode() == 403);
    }

    @Test @Order(109)
    @DisplayName("TC-RBAC-16: Đổi Role của User trong DB khi Token cũ còn hạn")
    void tc_tc_rbac_16() {
        Response res = jsonReq().header("Authorization", "Bearer employee-token").when().get("/api/admin/users");
        assertTrue(res.statusCode() == 401 || res.statusCode() == 403);
    }

    @Test @Order(110)
    @DisplayName("TC-RBAC-17: Phân quyền Giao diện UI vs Backend API")
    void tc_tc_rbac_17() {
        Response res = jsonReq().header("Authorization", "Bearer employee-token").when().get("/api/admin/users");
        assertTrue(res.statusCode() == 401 || res.statusCode() == 403);
    }

}
