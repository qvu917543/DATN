package com.example.hr_ai_system.E2E.Login;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

@Tag("api")
class RefreshTokenApiTest {

    private static final String BASE_URL =
            System.getProperty("api.base", "http://localhost:7900");
    private static final String LOGIN_ENDPOINT = "/api/auth/login";
    private static final String REFRESH_ENDPOINT = "/api/auth/refresh";

    private Response login() {
        return given().baseUri(BASE_URL).contentType(ContentType.JSON)
                .body(Map.of("email", "admin@gmail.com", "password", "123456"))
                .when().post(LOGIN_ENDPOINT);
    }

    private Response refresh(Map<String, Object> body) {
        return given().baseUri(BASE_URL).contentType(ContentType.JSON)
                .body(body)
                .when().post(REFRESH_ENDPOINT);
    }

    @Test
    void TC_REFRESH_01_ValidRefreshToken_IssuesNewTokens() {
        String refreshToken = login().then().statusCode(200).extract().path("data.refreshToken");

        Response res = refresh(Map.of("refreshToken", refreshToken));
        res.then().log().ifValidationFails()
                .statusCode(200)
                .body("success", equalTo(true))
                .body("data.accessToken", not(blankOrNullString()));

        String newRefresh = res.path("data.refreshToken");
        if (newRefresh != null) {
            assertNotEquals(refreshToken, newRefresh);
        }
    }

    @Test
    void TC_REFRESH_02_MissingRefreshToken() {
        refresh(Map.of()).then().log().ifValidationFails().statusCode(anyOf(is(400), is(401)));
    }

    @Test
    void TC_REFRESH_03_InvalidOrTamperedRefreshToken() {
        refresh(Map.of("refreshToken", "invalid.refresh.token"))
                .then().log().ifValidationFails()
                .statusCode(401)
                .body(not(containsString("accessToken")));
    }

    @Test
    void TC_REFRESH_04_AccessTokenRejectedOnRefreshEndpoint() {
        String accessToken = login().then().statusCode(200).extract().path("data.accessToken");
        refresh(Map.of("refreshToken", accessToken))
                .then().log().ifValidationFails()
                .statusCode(401);
    }

    @Test
    @Disabled("Cần refresh token đã thu hồi/logout hoặc hết hạn (TTL DB/Redis).")
    void TC_REFRESH_05_RevokedOrExpiredRefreshTokenRejected() {}

    @Test
    @Disabled("Áp dụng nếu hệ thống bật refresh token rotation + reuse detection.")
    void TC_REFRESH_06_ReuseRotatedRefreshTokenRejected() {}
}