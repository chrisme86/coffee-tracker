package com.cmiethling.coffeetracker.tracker;

import com.jayway.jsonpath.JsonPath;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

// base for integration tests: whole application, real database, requests through MockMvc (no real HTTP port)
// all subclasses share one Spring context and one container (context cache), so it starts only once
// tests don't clean up: each test creates its own persons and products and only looks at those
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
// any active profile replaces the default "local", so the tests run without sample data
@ActiveProfiles("test")
public abstract class ApiIntegrationTest {

    @Autowired
    protected MockMvcTester mvc;

    protected long createPerson(final String name) {
        return createAndReadId("/persons", "{\"name\":\"" + name + "\"}");
    }

    protected long createProduct(final String name, final int priceCents) {
        return createAndReadId("/products", "{\"name\":\"" + name + "\",\"priceCents\":" + priceCents + "}");
    }

    protected MockMvcTester.MockMvcRequestBuilder postJson(final String uri, final String json) {
        return this.mvc.post().uri(uri).contentType(MediaType.APPLICATION_JSON).content(json);
    }

    private long createAndReadId(final String uri, final String json) {
        final var result = postJson(uri, json).exchange();
        assertThat(result).hasStatus(HttpStatus.CREATED);
        return JsonPath.parse(new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8)).read("$.id", Long.class);
    }
}
