package com.example.hr_ai_system.E2E.Login;

import io.restassured.response.Response;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashMap;
import java.util.Map;

import static com.example.hr_ai_system.E2E.Login.ApiSupport.*;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Dùng 1 user riêng để test (KHÔNG dùng admin), cấu hình:
 * -Dtest.chgpwd.email=chgpwd@gmail.com -Dtest.chgpwd.password=password123
 * Mọi test đổi mật khẩu đều khôi phục lại mật khẩu ban đầu.
 */
@Tag("api")
class ChangePasswordApiTest {

    private static final String EMAIL = prop("test.chgpwd.email", "chgpwd@gmail.com");
    private static final String PASSWORD = prop("test.chgpwd.password", "password123");
    private static final String NEW_PASSWORD = "newpassword123";

    private static Response changePassword(String access, Object body) {
        return request("POST", CHANGE_PWD, bearer(access), body);
    }

    private static Map<String, Object> pwdBody(String oldPwd, String newPwd) {
        Map<String, Object> m = new HashMap<>();
        if (oldPwd != null) m.put("oldPassword", oldPwd);
        if (newPwd != null) m.put("newPassword", newPwd);
        return m;
    }

    private static void restore(String currentPassword) {
        String access = accessTokenOf(loginOk(EMAIL, currentPassword));
        changePassword(access, pwdBody(currentPassword, PASSWORD)).then().statusCode(200);
    }

    @Test
    void TC_CHGPWD_01_ChangePasswordSuccess() {
        String access = accessTokenOf(loginOk(EMAIL, PASSWORD));
        try {
            changePassword(access, pwdBody(PASSWORD, NEW_PASSWORD)).then().statusCode(200);
            assertEquals(200, login(EMAIL, NEW_PASSWORD).statusCode());
            assertEquals(401, login(EMAIL, PASSWORD).statusCode());
        } finally {
            restore(NEW_PASSWORD);
        }
    }

    @Test
    void TC_CHGPWD_02_WrongOldPassword() {
        String access = accessTokenOf(loginOk(EMAIL, PASSWORD));
        changePassword(access, pwdBody("wrongoldpass", NEW_PASSWORD))
                .then().statusCode(400)
                .body("message", containsString("Mật khẩu cũ không đúng"));
        assertEquals(200, login(EMAIL, PASSWORD).statusCode(), "Mật khẩu không được bị đổi");
    }

    @Test
    void TC_CHGPWD_03_NotLoggedIn() {
        changePassword(null, pwdBody(PASSWORD, NEW_PASSWORD)).then().statusCode(401);
    }

    @ParameterizedTest
    @ValueSource(strings = {"missingOld", "missingNew", "empty"})
    void TC_CHGPWD_04_MissingFields(String mode) {
        String access = accessTokenOf(loginOk(EMAIL, PASSWORD));
        Map<String, Object> body = switch (mode) {
            case "missingOld" -> pwdBody(null, NEW_PASSWORD);
            case "missingNew" -> pwdBody(PASSWORD, null);
            default -> new HashMap<>();
        };
        changePassword(access, body).then().statusCode(400);
    }

    @Test
    void TC_CHGPWD_05_NewPasswordSameAsOld() {
        String access = accessTokenOf(loginOk(EMAIL, PASSWORD));
        changePassword(access, pwdBody(PASSWORD, PASSWORD)).then().statusCode(400);
    }

    @Test
    void TC_CHGPWD_06_NewPasswordViolatesPolicy() {
        String access = accessTokenOf(loginOk(EMAIL, PASSWORD));
        changePassword(access, pwdBody(PASSWORD, "123")).then().statusCode(400);
        assertEquals(200, login(EMAIL, PASSWORD).statusCode());
    }

    @Test
    void TC_CHGPWD_07_BCryptStrength12AfterChange() {
        assumeDb();
        String access = accessTokenOf(loginOk(EMAIL, PASSWORD));
        String before = dbString("SELECT password_hash FROM users WHERE email = ?", EMAIL);
        try {
            changePassword(access, pwdBody(PASSWORD, NEW_PASSWORD)).then().statusCode(200);
            String after = dbString("SELECT password_hash FROM users WHERE email = ?", EMAIL);
            assertNotEquals(before, after, "password_hash phải được cập nhật");
            assertTrue(after.startsWith("$2a$12$") || after.startsWith("$2b$12$"), "Hash không phải BCrypt strength 12: " + after);
        } finally {
            restore(NEW_PASSWORD);
        }
    }

    @Test
    void TC_CHGPWD_08_OldRefreshTokenAfterChange() {
        Response login = loginOk(EMAIL, PASSWORD);
        String access = accessTokenOf(login);
        String oldRefresh = refreshTokenOf(login);
        try {
            changePassword(access, pwdBody(PASSWORD, NEW_PASSWORD)).then().statusCode(200);
            // Thiết kế bảo mật khuyến nghị: thu hồi toàn bộ refresh token cũ
            refresh(oldRefresh).then().statusCode(401);
        } finally {
            restore(NEW_PASSWORD);
        }
    }

    @Test
    void TC_CHGPWD_09_IdorChangeOtherUsersPassword() {
        String adminEmail = prop("test.admin.email", "admin@gmail.com");
        String adminPwd = prop("test.admin.password", "123456");
        String adminId = String.valueOf(
                (Object) request("GET", ME, bearer(accessTokenOf(loginOk(adminEmail, adminPwd))), null).path("data.id"));

        String access = accessTokenOf(loginOk(EMAIL, PASSWORD));
        Map<String, Object> body = pwdBody(adminPwd, "Hacked12345!");
        body.put("userId", adminId);
        body.put("id", adminId);
        body.put("email", adminEmail);

        Response res = changePassword(access, body);
        assertTrue(res.statusCode() == 400 || res.statusCode() == 403, "Mong đợi 400/403, nhận " + res.statusCode());
        assertEquals(200, login(adminEmail, adminPwd).statusCode(), "Mật khẩu admin không được bị đổi");
    }
}