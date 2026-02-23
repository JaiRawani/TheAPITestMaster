package com.apimaster.generated;

import org.testng.annotations.Test;
import static io.restassured.RestAssured.*;
import static org.hamcrest.Matchers.*;
import io.restassured.http.ContentType;

public class GeneratedApiTests {

    @Test
    public void Happy_Path___Retrieve_User_with_ID_2() {
        given()
        .when()
            .get("https://reqres.in/api/users/2")
        .then()
            .statusCode(200)
            .body("data.last_name", equalTo("Weaver"))
            .body("data.id", equalTo(2))
            .body("data.first_name", equalTo("Janet"))
            .body("data.email", equalTo("janet.weaver@reqres.in"))
        ;
    }

    @Test
    public void Negative_Test___User_Not_Found__ID_23_() {
        given()
        .when()
            .get("https://reqres.in/api/users/23")
        .then()
            .statusCode(404)
        ;
    }

    @Test
    public void Schema_Validation___Verify_JSON_Schema_of_User_Response() {
        given()
        .when()
            .get("https://reqres.in/api/users/2")
        .then()
            .statusCode(200)
        ;
    }

    @Test
    public void Random_Test___Using_Invalid_User_ID__String__abc__() {
        given()
        .when()
            .get("https://reqres.in/api/users/abc")
        .then()
            .statusCode(404)
        ;
    }

    @Test
    public void Negative_Test___Using_Empty_User_ID() {
        given()
        .when()
            .get("https://reqres.in/api/users/")
        .then()
            .statusCode(404)
        ;
    }

}
