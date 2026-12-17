package com.example.todo;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.not;

@QuarkusTest
class TodoResourceTest {

    @Test
    void fullPageContainsLayoutAndSection() {
        given().when().get("/")
                .then().statusCode(200)
                .body(containsString("<html"))
                .body(containsString("id=\"todo-section\""));
    }

    @Test
    void htmxRequestReturnsOnlyFragment() {
        given().header("HX-Request", "true")
                .when().get("/")
                .then().statusCode(200)
                .body(containsString("id=\"todo-section\""))
                .body(not(containsString("<html")));
    }

    @Test
    void historyRestoreReturnsFullPage() {
        given().header("HX-Request", "true").header("HX-History-Restore-Request", "true")
                .when().get("/")
                .then().statusCode(200)
                .body(containsString("<html"));
    }

    @Test
    void createAndEscape() {
        given().header("HX-Request", "true")
                .formParam("title", "<b>test-item</b>")
                .when().post("/todos")
                .then().statusCode(200)
                .body(containsString("&lt;b&gt;test-item&lt;/b&gt;"))
                .body(not(containsString("<b>test-item</b>")));
    }
}
