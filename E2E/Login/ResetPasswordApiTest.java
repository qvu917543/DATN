package com.example.hr_ai_system.E2E.Login;

import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.example.hr_ai_system.E2E.Login.ApiSupport.*;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Cần Mailhog: -Dmail.api=http://localhost:8025
 * User test: -Dtest.reset.email=hr@company.com -Dtest.reset.password=<mật khẩu hiện tại>
 * Tuỳ chọn: -Dtest.reset.expired=<token hết hạn>  -Dtest.locked.email=locked@company.com
 *           -Dapp.base=http://localhost:3000 (domain của link trong email)
 */
@Tag("api")
class ResetPasswordApiTest {

    private static final String MAIL_API = prop("mail.api", "http://localhost:8025");
    private static final String EMAIL = prop("test.reset.email", "hr@company.com");
    private static final String ORIGINAL_PWD = prop("test.reset.password", "123456");
    private static final String NEW_PWD = "ResetPass123!";
    private static final String TOKEN_FIELD = "token"; // đổi thành "resetToken" nếu API dùng tên này
    private static final Pattern TOKEN_PATTERN = Pattern.compile("token=([A-Za-z0-9._~%\\-]+)");

    // ===== Helpers =====
    private static void assumeMailhog() {
        boolean up;
        try {
            up = RestAssured.given().baseUri(MAIL_API).when().get("/api/v2/messages").statusCode() == 200;
        } catch (Exception e) {
            up = false;
        }
        Assumptions.assumeTrue(up, "Mailhog không chạy tại " + MAIL_API);
    }

    private static void clearMailbox() {
        RestAssured.given().baseUri(MAIL_API).when().delete("/api/v1/messages");
    }

    private static Response forgot(String email) {
        return spec(null).body(Map.of("email", email)).when().post(FORGOT_PWD);
    }

    private static Response reset(String token, String newPassword) {
        return spec(null).body(Map.of(TOKEN_FIELD, token, "newPassword", newPassword)).when().post(RESET_PWD);
    }

    /** Lấy nội dung email mới nhất gửi cho `email` (đã decode quoted-printable). */
    private static String latestMailBody(String email) throws InterruptedException {
        for (int i = 0; i < 20; i++) {
            Response r = RestAssured.given().baseUri(MAIL_API)
                    .queryParam("kind", "to").queryParam("query", email).queryParam("limit", 1)
                    .when().get("/api/v2/search");
            if (r.statusCode() == 200 && r.jsonPath().getInt("count") > 0) {
                return r.jsonPath().getString("items[0].Content.Body")
                        .replace("=\r\n", "").replace("=\n", "").replace("=3D", "=");
            }
            Thread.sleep(500);
        }
        fail("Không nhận được email gửi tới " + email);
        return null;
    }

    private static String requestToken(String email) throws InterruptedException {
        clearMailbox();
        forgot(email).then().statusCode(200);
        String body = latestMailBody(email);
        Matcher m = TOKEN_PATTERN.matcher(body);
        assertTrue(m.find(), "Email không chứa link reset kèm token. Body: " + body);
        return m.group(1);
    }

    /** Reset về mật khẩu gốc để các test sau không bị ảnh hưởng. */
    private static void restoreOriginalPassword() throws InterruptedException {
        if (login(EMAIL, ORIGINAL_PWD).statusCode() == 200) return;
        reset(requestToken(EMAIL), ORIGINAL_PWD).then().statusCode(200);
    }

    // ===== Tests =====
    @Test
    void TC_RESET_01_ForgotPasswordSuccess() throws Exception {
        assumeMailhog();
        clearMailbox();
        forgot(EMAIL).then().statusCode(200);
        String body = latestMailBody(EMAIL);
        assertTrue(TOKEN_PATTERN.matcher(body).find(), "Email phải chứa link reset kèm token");
    }

    @Test
    void TC_RESET_02_ForgotPasswordUnknownEmail() {
        Response known = forgot(EMAIL);
        Response unknown = forgot("notfound@company.com");
        assertTrue(unknown.statusCode() < 500, "Không được lỗi 5xx");
        assertEquals(known.statusCode(), unknown.statusCode(), "Status phải giống nhau để không lộ email tồn tại");
        assertEquals((Object) known.path("message"), unknown.path("message"), "Message phải giống nhau");
    }

    @Test
    void TC_RESET_03_ResetPasswordSuccess() throws Exception {
        assumeMailhog();
        try {
            String token = requestToken(EMAIL);
            reset(token, NEW_PWD).then().statusCode(200);
            assertEquals(200, login(EMAIL, NEW_PWD).statusCode());
        } finally {
            restoreOriginalPassword();
        }
    }

    @Test
    void TC_RESET_04_ReuseResetToken() throws Exception {
        assumeMailhog();
        try {
            String token = requestToken(EMAIL);
            reset(token, NEW_PWD).then().statusCode(200);
            assertThat(reset(token, "AnotherPass123!").statusCode(), anyOf(is(400), is(401)));
        } finally {
            restoreOriginalPassword();
        }
    }

    @Test
    void TC_RESET_05_ExpiredResetToken() {
        String expired = prop("test.reset.expired", "");
        Assumptions.assumeFalse(expired.isBlank(), "Cần -Dtest.reset.expired=<token_het_han>");
        assertThat(reset(expired, NEW_PWD).statusCode(), anyOf(is(400), is(401)));
    }

    @Test
    void TC_RESET_06_InvalidResetToken() {
        assertThat(reset("fake_token", NEW_PWD).statusCode(), anyOf(is(400), is(401)));
    }

    @Test
    void TC_RESET_07_WeakNewPassword() throws Exception {
        assumeMailhog();
        String token = requestToken(EMAIL);
        reset(token, "123").then().statusCode(400);
    }

    @Test
    void TC_RESET_08_ResetWhileAccountLocked() throws Exception {
        assumeMailhog();
        String locked = prop("test.locked.email", "");
        Assumptions.assumeFalse(locked.isBlank(), "Cần -Dtest.locked.email=<tài khoản đang bị khóa tạm thời>");
        String token = requestToken(locked);
        Response res = reset(token, NEW_PWD);
        assertTrue(res.statusCode() < 500, "Không được lỗi 5xx");
        // Hành vi theo thiết kế: mở khóa (login 200) hoặc vẫn khóa (401/403/423) - kiểm tra không lỗi hệ thống
        assertThat(login(locked, NEW_PWD).statusCode(), anyOf(is(200), is(401), is(403), is(423)));
    }

    @Test
    void TC_RESET_09_SpamForgotPassword() {
        for (int i = 1; i <= 10; i++) {
            Response res = forgot(EMAIL);
            assertTrue(res.statusCode() < 500, "Lần " + i + " bị lỗi 5xx: " + res.statusCode());
            assertThat(res.statusCode(), anyOf(is(200), is(429)));
        }
    }

    @Test
    void TC_RESET_10_ResetEmailContent() throws Exception {
        assumeMailhog();
        clearMailbox();
        forgot(EMAIL).then().statusCode(200);
        String body = latestMailBody(EMAIL);
        String appBase = prop("app.base", "http://localhost:3000");
        assertTrue(body.contains(appBase), "Link reset phải khớp domain hệ thống: " + appBase);
        assertFalse(body.toLowerCase().matches("(?s).*(mật khẩu|password)\\s*[:：]\\s*\\S+.*"),
                "Email không được chứa mật khẩu plain-text");
        assertFalse(body.contains(ORIGINAL_PWD) && ORIGINAL_PWD.length() > 4, "Email chứa mật khẩu hiện tại");
    }

    @Test
    void TC_RESET_11_OldRefreshTokenRevokedAfterReset() throws Exception {
        assumeMailhog();
        String oldRefresh = refreshTokenOf(loginOk(EMAIL, ORIGINAL_PWD));
        try {
            reset(requestToken(EMAIL), NEW_PWD).then().statusCode(200);
            refresh(oldRefresh).then().statusCode(401);
        } finally {
            restoreOriginalPassword();
        }
    }
}