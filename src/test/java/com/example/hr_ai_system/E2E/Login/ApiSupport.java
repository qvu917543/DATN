package com.example.hr_ai_system.E2E.Login;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Assumptions;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.*;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.fail;

/** Tiện ích dùng chung cho các class test API Auth/RBAC/Security. */
public final class ApiSupport {

    private ApiSupport() {}

    public static final String BASE_URL = System.getProperty("api.base", "http://localhost:7900");

    // ===== Endpoints =====
    public static final String LOGIN = "/api/auth/login";
    public static final String LOGOUT = "/api/auth/logout";
    public static final String REFRESH = "/api/auth/refresh";
    public static final String CHANGE_PWD = "/api/auth/change-password";
    public static final String FORGOT_PWD = "/api/auth/forgot-password";
    public static final String RESET_PWD = "/api/auth/reset-password";
    public static final String ME = "/api/auth/me";

    public static String prop(String key, String def) {
        return System.getProperty(key, def);
    }

    // ===== HTTP helpers =====
    public static RequestSpecification spec(String authHeader) {
        RequestSpecification req = given().baseUri(BASE_URL).contentType(ContentType.JSON);
        if (authHeader != null) req.header("Authorization", authHeader);
        return req;
    }

    public static String bearer(String token) {
        return token == null ? null : "Bearer " + token;
    }

    public static Response request(String method, String path, String authHeader, Object body) {
        RequestSpecification req = spec(authHeader);
        if (body != null) req.body(body);
        return req.when().request(method, path);
    }

    public static Response login(String email, String password) {
        return spec(null).body(Map.of("email", email, "password", password)).when().post(LOGIN);
    }

    public static Response loginOk(String email, String password) {
        Response res = login(email, password);
        if (res.statusCode() != 200) {
            fail("Login " + email + " thất bại, status=" + res.statusCode() + " body=" + res.asString());
        }
        return res;
    }

    public static String accessTokenOf(Response loginRes) {
        return loginRes.path("data.accessToken");
    }

    public static String refreshTokenOf(Response loginRes) {
        return loginRes.path("data.refreshToken");
    }

    public static Response logout(String refreshToken) {
        return spec(null).body(Map.of("refreshToken", refreshToken)).when().post(LOGOUT);
    }

    public static Response refresh(String refreshToken) {
        return spec(null).body(Map.of("refreshToken", refreshToken)).when().post(REFRESH);
    }

    // ===== Role accounts =====
    private static final Map<String, String> TOKEN_CACHE = new HashMap<>();

    /** role: ADMIN | HR | MANAGER | EMPLOYEE. Cấu hình: -Dtest.hr.email=... -Dtest.hr.password=... */
    public static String tokenOf(String role) {
        return TOKEN_CACHE.computeIfAbsent(role, r -> {
            String key = r.toLowerCase();
            String email = prop("test." + key + ".email", key + "@gmail.com");
            String pwd = prop("test." + key + ".password", "123456");
            Response res = login(email, pwd);
            Assumptions.assumeTrue(res.statusCode() == 200,
                    "Không đăng nhập được tài khoản " + r + " (" + email + "). Truyền -Dtest." + key + ".email / .password");
            return accessTokenOf(res);
        });
    }

    /** role "NONE" => không gửi Authorization header. */
    public static String headerOf(String role) {
        return "NONE".equals(role) ? null : bearer(tokenOf(role));
    }

    /**
     * Kiểm tra status theo role. spec ví dụ: "ADMIN=200|204,HR=403,MANAGER=403,EMPLOYEE=403,NONE=401"
     */
    public static void expectRoles(Function<String, Response> call, String spec) {
        StringBuilder errors = new StringBuilder();
        for (String item : spec.split(",")) {
            String[] kv = item.trim().split("=");
            String role = kv[0];
            Response res = call.apply(headerOf(role));
            boolean ok = false;
            for (String code : kv[1].split("\\|")) {
                if (res.statusCode() == Integer.parseInt(code)) ok = true;
            }
            if (!ok) {
                errors.append(String.format("%n  [%s] mong đợi %s nhưng nhận %d", role, kv[1], res.statusCode()));
            }
        }
        if (errors.length() > 0) fail("Sai phân quyền:" + errors);
    }

    // ===== JWT helpers =====
    public static String b64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String decodePart(String jwt, int idx) {
        return new String(Base64.getUrlDecoder().decode(jwt.split("\\.")[idx]), StandardCharsets.UTF_8);
    }

    public static String signJwt(String headerJson, String payloadJson, String secret) throws Exception {
        String data = b64Url(headerJson.getBytes(StandardCharsets.UTF_8)) + "."
                + b64Url(payloadJson.getBytes(StandardCharsets.UTF_8));
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return data + "." + b64Url(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }

    public static String sha256Hex(String input) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    // ===== DB helpers (-Ddb.url -Ddb.user -Ddb.password) =====
    public static void assumeDb() {
        Assumptions.assumeFalse(prop("db.url", "").isBlank(),
                "Cần -Ddb.url=jdbc:... -Ddb.user=... -Ddb.password=...");
    }

    /** Trả về cột đầu tiên của dòng đầu tiên, null nếu không có dòng. */
    public static Object dbValue(String sql, Object... args) {
        assumeDb();
        try (Connection c = DriverManager.getConnection(prop("db.url", ""), prop("db.user", ""), prop("db.password", ""));
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getObject(1) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Lỗi truy vấn DB: " + e.getMessage(), e);
        }
    }

    /** Dùng cho mọi kiểu boolean của DB (bit/tinyint/boolean). */
    public static boolean dbBool(String sql, Object... args) {
        Object v = dbValue(sql, args);
        if (v == null) fail("Không tìm thấy record trong DB cho: " + sql);
        if (v instanceof Boolean) return (Boolean) v;
        return ((Number) v).intValue() != 0;
    }

    public static String dbString(String sql, Object... args) {
        Object v = dbValue(sql, args);
        return v == null ? null : v.toString();
    }
}