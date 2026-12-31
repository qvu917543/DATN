package com.example.hr_ai_system.E2E.Login;

import io.restassured.response.Response;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static com.example.hr_ai_system.E2E.Login.ApiSupport.*;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@Tag("api")
class LogoutApiTest {

    private static final String EMAIL = prop("test.admin.email", "admin@gmail.com");
    private static final String PASSWORD = prop("test.admin.password", "123456");

    private Response newLogin() {
        return loginOk(EMAIL, PASSWORD);
    }

    @Test
    void TC_LOGOUT_01_LogoutSuccess() {
        Response login = newLogin();
        String refresh = refreshTokenOf(login);

        logout(refresh).then().statusCode(200);

        if (!prop("db.url", "").isBlank()) {
            assertTrue(dbBool("SELECT is_revoked FROM refresh_tokens WHERE token_hash = ?", sha256Hex(refresh)),
                    "refresh_tokens.is_revoked phải = true");
        }
    }

    @Test
    void TC_LOGOUT_02_RefreshWithLoggedOutToken() {
        String refresh = refreshTokenOf(newLogin());
        logout(refresh).then().statusCode(200);

        refresh(refresh).then().statusCode(401)
                .body("message", containsStringIgnoringCase("revoked"));
    }

    @Test
    void TC_LOGOUT_03_LogoutTwice() {
        String refresh = refreshTokenOf(newLogin());
        logout(refresh).then().statusCode(200);

        Response second = logout(refresh);
        assertTrue(second.statusCode() < 500, "Logout lần 2 không được lỗi 5xx, nhận " + second.statusCode());
        assertThat(second.statusCode(), anyOf(is(200), is(204), is(400), is(401)));
    }

    @Test
    void TC_LOGOUT_04_LogoutWithFakeRefreshToken() {
        Response res = logout("fake_token");
        assertThat(res.statusCode(), anyOf(is(400), is(401)));
    }

    @Test
    void TC_LOGOUT_05_LogoutMultiDevice() {
        String refreshA = refreshTokenOf(newLogin());
        String refreshB = refreshTokenOf(newLogin());

        logout(refreshA).then().statusCode(200);

        refresh(refreshA).then().statusCode(401);
        refresh(refreshB).then().statusCode(200);

        if (!prop("db.url", "").isBlank()) {
            assertTrue(dbBool("SELECT is_revoked FROM refresh_tokens WHERE token_hash = ?", sha256Hex(refreshA)));
        }
    }

    /**
     * Theo thiết kế: nếu KHÔNG dùng blacklist JWT => access token còn hạn dùng được (200).
     * Nếu có blacklist chạy với -Djwt.blacklist=true => phải 401.
     */
    @Test
    void TC_LOGOUT_06_OldAccessTokenAfterLogout() {
        Response login = newLogin();
        String access = accessTokenOf(login);
        logout(refreshTokenOf(login)).then().statusCode(200);

        boolean blacklist = Boolean.parseBoolean(prop("jwt.blacklist", "false"));
        int expected = blacklist ? 401 : 200;
        assertEquals(expected, request("GET", ME, bearer(access), null).statusCode());
    }
}