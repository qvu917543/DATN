package com.example.hr_ai_system.E2E.Login;

import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static com.example.hr_ai_system.E2E.Login.ApiSupport.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * DB:  -Ddb.url -Ddb.user -Ddb.password   | Log: -Dapp.log=/path/app.log
 * Src: -Dproject.src=src/main (mặc định)  | HTTPS: -Dapi.https.base=https://... (chỉ Staging/Prod)
 */
@Tag("api")
class SecurityApiTest {

    private static final String ADMIN_EMAIL = prop("test.admin.email", "admin@gmail.com");
    private static final String ADMIN_PWD = prop("test.admin.password", "123456");
    private static final String CHG_EMAIL = prop("test.chgpwd.email", "chgpwd@gmail.com");
    private static final String CHG_PWD = prop("test.chgpwd.password", "password123");
    private static final String[] LEAKS = {"Exception", "stackTrace", "\tat ", "at com.", "at org.",
            "SELECT ", "java.lang", "JSON parse error", "/home/", "C:\\"};

    private static final String HASH_SQL = "SELECT password_hash FROM users WHERE email = ?";

    private static void changePwd(String access, String oldPwd, String newPwd) {
        request("POST", CHANGE_PWD, bearer(access), Map.of("oldPassword", oldPwd, "newPassword", newPwd))
                .then().statusCode(200);
    }

    private static String readLog() throws Exception {
        String log = prop("app.log", "");
        Assumptions.assumeFalse(log.isBlank(), "Cần -Dapp.log=<đường dẫn app.log>");
        Thread.sleep(1000); // chờ log được flush
        return Files.readString(Paths.get(log), StandardCharsets.UTF_8);
    }

    private static void assertSafeError(Response r) {
        assertTrue(r.statusCode() < 500, "Không được lỗi 5xx, nhận " + r.statusCode() + " body=" + r.asString());
        for (String leak : LEAKS) {
            assertFalse(r.asString().contains(leak), "Response rò rỉ '" + leak + "': " + r.asString());
        }
    }

    // ===== DB =====
    @Test
    void TC_SEC_01_BCryptStrength12() {
        String hash = dbString(HASH_SQL, ADMIN_EMAIL);
        assertTrue(hash != null && (hash.startsWith("$2a$12$") || hash.startsWith("$2b$12$")), "Hash: " + hash);
    }

    @Test
    void TC_SEC_02_NoPlainTextPassword() {
        Object bad = dbValue("SELECT COUNT(*) FROM users WHERE password_hash NOT LIKE '$2a$%' AND password_hash NOT LIKE '$2b$%'");
        assertEquals(0L, ((Number) bad).longValue(), "Có user lưu password không phải BCrypt");
        assertNull(dbValue("SELECT 1 FROM users WHERE password_hash = ?", ADMIN_PWD));
    }

    @Test
    void TC_SEC_03_RefreshTokenStoredAsSha256() {
        assumeDb();
        String refresh = refreshTokenOf(loginOk(ADMIN_EMAIL, ADMIN_PWD));
        assertNotNull(dbValue("SELECT 1 FROM refresh_tokens WHERE token_hash = ?", sha256Hex(refresh)),
                "Không thấy token_hash = SHA-256(refreshToken)");
        assertNull(dbValue("SELECT 1 FROM refresh_tokens WHERE token_hash = ?", refresh), "Refresh token đang lưu plain-text");
    }

    @Test
    void TC_SEC_06_UniqueSaltPerHash() {
        assumeDb();
        String same = "Password123", mid = "Middle12345!";
        changePwd(accessTokenOf(loginOk(CHG_EMAIL, CHG_PWD)), CHG_PWD, same);
        String hash1 = dbString(HASH_SQL, CHG_EMAIL);
        try {
            changePwd(accessTokenOf(loginOk(CHG_EMAIL, same)), same, mid);
            changePwd(accessTokenOf(loginOk(CHG_EMAIL, mid)), mid, same);
            assertNotEquals(hash1, dbString(HASH_SQL, CHG_EMAIL), "Cùng mật khẩu nhưng hash giống nhau => thiếu salt");
        } finally {
            changePwd(accessTokenOf(loginOk(CHG_EMAIL, same)), same, CHG_PWD);
        }
    }

    // ===== Log =====
    @Test
    void TC_SEC_04_LogDoesNotContainPassword() throws Exception {
        String marker = "Pw-Marker-" + System.nanoTime();
        login(ADMIN_EMAIL, marker);
        login(ADMIN_EMAIL, ADMIN_PWD);
        String log = readLog();
        assertFalse(log.contains(marker), "Log chứa mật khẩu plain-text");
        assertFalse(log.contains("\"password\":\"" + ADMIN_PWD + "\""), "Log chứa body login");
    }

    @Test
    void TC_SEC_05_LogDoesNotContainFullJwt() throws Exception {
        String access = accessTokenOf(loginOk(ADMIN_EMAIL, ADMIN_PWD));
        request("GET", ME, bearer(access), null).then().statusCode(200);
        assertFalse(readLog().contains(access), "Log chứa full JWT");
    }

    // ===== Config =====
    @Test
    void TC_SEC_07_JwtSecretFromEnvironment() throws Exception {
        Path src = Paths.get(prop("project.src", "src/main"));
        Assumptions.assumeTrue(Files.exists(src), "Không thấy thư mục source: " + src.toAbsolutePath());
        boolean found = false;
        try (Stream<Path> s = Files.walk(src)) {
            for (Path p : (Iterable<Path>) s.filter(f -> f.getFileName().toString().matches("application.*\\.(properties|ya?ml)"))::iterator) {
                for (String line : Files.readAllLines(p)) {
                    String l = line.trim().toLowerCase();
                    if (l.contains("jwt") && l.contains("secret") && !l.startsWith("#")) {
                        found = true;
                        assertTrue(line.contains("${JWT_SECRET"), "JWT secret bị hardcode trong " + p + ": " + line);
                    }
                }
            }
        }
        assertTrue(found, "Không thấy cấu hình jwt secret");
    }

    // ===== Error responses =====
    @Test void TC_SEC_08a_MalformedJson() { assertSafeError(spec(null).body("{broken json").when().post(LOGIN)); }

    @Test void TC_SEC_08b_SqlInjectionPayload() {
        assertSafeError(spec(null).body(Map.of("email", "' OR 1=1 --", "password", "x")).when().post(LOGIN));
    }

    @Test void TC_SEC_08c_UnknownUrl() { assertSafeError(request("GET", "/api/this-url-does-not-exist", null, null)); }

    @Test void TC_SEC_08d_InvalidPathVariable() {
        assertSafeError(request("GET", "/api/employees/abc-not-a-number", bearer(tokenOf("ADMIN")), null));
    }

    // ===== Transport / token exposure =====
    @Test
    void TC_SEC_09_HttpsRequired() {
        String https = prop("api.https.base", "");
        Assumptions.assumeFalse(https.isBlank(), "Chỉ chạy trên Staging/Prod: -Dapi.https.base=https://...");
        try {
            Response r = RestAssured.given().baseUri(https.replaceFirst("^https://", "http://")).redirects().follow(false)
                    .contentType("application/json").body(Map.of("email", "a@a.com", "password", "x")).when().post(LOGIN);
            assertTrue(List.of(301, 302, 307, 308, 400, 403, 426).contains(r.statusCode()), "Nhận " + r.statusCode());
            if (r.statusCode() >= 300 && r.statusCode() < 400) assertTrue(r.getHeader("Location").startsWith("https://"));
        } catch (Exception closedPort) {
            // Cổng 80 đóng hoàn toàn cũng chấp nhận được
        }
    }

    @Test
    void TC_SEC_10_NoTokenInQueryString() {
        Response login = loginOk(ADMIN_EMAIL, ADMIN_PWD);
        String access = accessTokenOf(login), refresh = refreshTokenOf(login);
        assertEquals(401, spec(null).queryParam("access_token", access).when().get(ME).statusCode());
        assertEquals(401, spec(null).queryParam("token", access).when().get(ME).statusCode());
        String location = RestAssured.given().baseUri(BASE_URL).redirects().follow(false)
                .header("Authorization", bearer(access)).when().get(ME).getHeader("Location");
        if (location != null) assertFalse(location.contains(access) || location.contains(refresh), "Token xuất hiện trên URL");
    }
}