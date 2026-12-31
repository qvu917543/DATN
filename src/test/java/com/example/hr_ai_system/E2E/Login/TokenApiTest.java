package com.example.hr_ai_system.E2E.Login;

import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@Tag("api")
class TokenApiTest {

    private static final String BASE_URL =
            System.getProperty("api.base", "http://localhost:7900");
    private static final String ME_ENDPOINT = "/api/auth/me";

    private static String accessToken;
    private static String refreshToken;

    @BeforeAll
    static void loginOnce() {
        Response res = given().baseUri(BASE_URL).contentType(ContentType.JSON)
                .body(Map.of("email", "admin@gmail.com", "password", "123456"))
                .when().post("/api/auth/login")
                .then().statusCode(200).extract().response();
        accessToken = res.path("data.accessToken");
        refreshToken = res.path("data.refreshToken");
    }

    private Response callMeWithHeader(String authHeader) {
        var req = given().baseUri(BASE_URL);
        if (authHeader != null) req.header("Authorization", authHeader);
        return req.when().get(ME_ENDPOINT);
    }

    private static String b64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String decodePart(String jwt, int idx) {
        return new String(Base64.getUrlDecoder().decode(jwt.split("\\.")[idx]), StandardCharsets.UTF_8);
    }

    private static String signJwt(String headerJson, String payloadJson, String secret) throws Exception {
        String data = b64Url(headerJson.getBytes(StandardCharsets.UTF_8)) + "."
                + b64Url(payloadJson.getBytes(StandardCharsets.UTF_8));
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return data + "." + b64Url(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void TC_TOKEN_01_ValidAccessToken() {
        callMeWithHeader("Bearer " + accessToken).then().statusCode(200).body("success", equalTo(true));
    }

    @Test
    void TC_TOKEN_02_MissingAuthorizationHeader() {
        callMeWithHeader(null).then().statusCode(401);
    }

    @Test
    void TC_TOKEN_03_ExpiredAccessToken() {
        String expired = System.getProperty("test.expired.token", "");
        Assumptions.assumeFalse(expired.isBlank(), "Cần -Dtest.expired.token=<jwt_het_han>");
        callMeWithHeader("Bearer " + expired)
                .then().statusCode(401)
                .body("message", containsStringIgnoringCase("expired"));
    }

    @Test
    void TC_TOKEN_04_TamperedToken() {
        char last = accessToken.charAt(accessToken.length() - 1);
        String tampered = accessToken.substring(0, accessToken.length() - 1) + (last == 'a' ? 'b' : 'a');
        callMeWithHeader("Bearer " + tampered).then().statusCode(401);
    }

    @Test
    void TC_TOKEN_05_WrongSecretJwt() throws Exception {
        String forged = signJwt("{\"alg\":\"HS256\",\"typ\":\"JWT\"}", decodePart(accessToken, 1), "wrong-secret");
        callMeWithHeader("Bearer " + forged).then().statusCode(401);
    }

    @Test
    void TC_TOKEN_06_AlgNoneJwt() {
        String noneJwt = b64Url("{\"alg\":\"none\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8))
                + "." + b64Url(decodePart(accessToken, 1).getBytes(StandardCharsets.UTF_8)) + ".";
        callMeWithHeader("Bearer " + noneJwt).then().statusCode(401);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Basic abc123", "Bearer", "Bearer "})
    void TC_TOKEN_07_InvalidAuthHeaderFormat(String header) {
        assertEquals(401, callMeWithHeader(header).statusCode());
    }

    @Test
    void TC_TOKEN_08_ExpirationIs28800Seconds() {
        JsonPath json = JsonPath.from(decodePart(accessToken, 1));
        assertEquals(28800L, json.getLong("exp") - json.getLong("iat"));
    }

    @Test
    void TC_TOKEN_09_RefreshTokenRejectedOnProtectedApi() {
        callMeWithHeader("Bearer " + refreshToken).then().statusCode(401);
    }

    @Test
    @Disabled("Cần admin/DB chuyển user is_active=false rồi gọi API bằng token cũ.")
    void TC_TOKEN_10_TokenAfterUserDeactivated() {}

    @Test
    void TC_TOKEN_11_NoSensitiveDataInJwtPayload() {
        String payload = decodePart(accessToken, 1).toLowerCase();
        assertFalse(payload.contains("password") || payload.contains("secret") || payload.contains("ssn"));
    }
}