package com.vinsguru;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

import io.restassured.RestAssured;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import org.testng.annotations.AfterMethod;


public class TimeoutPatternTest {
    @BeforeClass
    static void setup() {
        RestAssured.baseURI = "http://localhost";
        RestAssured.port = 8080;
    }

    @AfterMethod
    void resetDelay() {
        given().post("/ratings/internal/test/delay/0");
    }

    @Test
    void shouldReturnFullProductWhenRatingRespondsWithinTimeout() throws InterruptedException {

        // set rating delay safely below timeout (e.g., 400ms < 2000ms)
        given().post("http://localhost:7070/ratings/internal/test/delay/400");

        // wait briefly to ensure service applied delay
        Thread.sleep(100);

        given()
                .when()
                .get("/product/1")
                .then()
                .statusCode(200)
                .body("productId", equalTo(1))
                .body("productRating.reviews.size()", greaterThan(0));
    }

    @Test
    void shouldFallbackWhenRatingExceedsTimeLimiter() {

        // rating delays 3 seconds (> 2s limit)
        given()
                .post("http://localhost:7070/ratings/internal/test/delay/3000");

        given()
                .when()
                .get("/product/1")
                .then()
                .statusCode(200)
                .body("productId", equalTo(1))
                .body("productRating.avgRating", equalTo(0f))
                .body("productRating.reviews.size()", equalTo(0));
    }

    @Test
    void shouldFallbackWhenRatingServiceFails() {

        // make prodId return 500
        given()
                .when()
                .get("/product/2")
                .then()
                .statusCode(200)
                .body("productRating.reviews.size()", equalTo(0));
    }

}
