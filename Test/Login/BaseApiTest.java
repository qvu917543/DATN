package com.example.hr_ai_system.E2E.Login;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.BeforeAll;
public abstract class BaseApiTest {
    protected static final String BASE_URL = System.getProperty("base.url", "http://localhost:8080");

    @BeforeAll
    static void setupBase() {
        RestAssured.baseURI = BASE_URL;
    }

    protected RequestSpecification jsonReq() {
        return RestAssured.given().contentType(ContentType.JSON).accept(ContentType.JSON);
    }
}
