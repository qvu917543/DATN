package com.example.hr_ai_system.E2E.Login;

import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static com.example.hr_ai_system.E2E.Login.ApiSupport.*;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertFalse;

@Tag("api")
class MeApiTest {

    private static final String EMAIL = prop("test.admin.email", "admin@gmail.com");
    private static String accessToken;

    @BeforeAll
    static void loginOnce() {
        accessToken = accessTokenOf(loginOk(EMAIL, prop("test.admin.password", "123456")));
    }

    @Test
    void TC_ME_01_GetCurrentUserSuccess() {
        request("GET", ME, bearer(accessToken), null)
                .then().statusCode(200)
                .body("success", equalTo(true))
                .body("data.email", equalTo(EMAIL))
                .body("data.id", notNullValue())
                .body("data.role", notNullValue());
        // Nếu API trả thêm employeeId thì bổ sung: .body("data.employeeId", notNullValue())
    }

    @Test
    void TC_ME_02_NoToken() {
        request("GET", ME, null, null).then().statusCode(401);
    }

    @Test
    void TC_ME_03_ExpiredOrTamperedToken() {
        char last = accessToken.charAt(accessToken.length() - 1);
        String tampered = accessToken.substring(0, accessToken.length() - 1) + (last == 'a' ? 'b' : 'a');
        request("GET", ME, bearer(tampered), null).then().statusCode(401);
        request("GET", ME, bearer("not.a.jwt"), null).then().statusCode(401);

        String expired = prop("test.expired.token", "");
        if (!expired.isBlank()) {
            request("GET", ME, bearer(expired), null).then().statusCode(401);
        }
    }

    @Test
    void TC_ME_04_NoSensitiveFieldsReturned() {
        Response res = request("GET", ME, bearer(accessToken), null);
        res.then().statusCode(200);
        String body = res.asString().toLowerCase();
        assertFalse(body.contains("password"), "Response chứa field password/password_hash: " + body);
        assertFalse(body.contains("passwordhash") || body.contains("password_hash"));
    }
}