package com.project.kream.Security;

import com.project.kream.Repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 실제 서버를 띄워, 브라우저(axios)가 하는 것처럼 쿠키로 받은 CSRF 토큰을 헤더로 돌려보내는 흐름을 검증한다.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CsrfCookieFlowTest {
    @Autowired TestRestTemplate rest;
    @Autowired CustomerRepository customerRepository;

    @Test
    void 토큰은_스크립트가_읽을_수_있는_XSRF_TOKEN_쿠키로_내려간다() {
        String cookie = csrfCookie();

        assertThat(cookie).startsWith("XSRF-TOKEN=");
        assertThat(cookie).doesNotContainIgnoringCase("HttpOnly");
    }

    @Test
    void 쿠키의_토큰을_X_XSRF_TOKEN_헤더로_돌려보내면_변경_요청이_통과한다() {
        String token = csrfCookie().split(";")[0].substring("XSRF-TOKEN=".length());

        ResponseEntity<String> response = register("flow-ok@kream.test", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(customerRepository.findByEmail("flow-ok@kream.test")).isPresent();
    }

    @Test
    void 헤더_없이_보낸_변경_요청은_거부된다() {
        ResponseEntity<String> response = register("flow-denied@kream.test", null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(customerRepository.findByEmail("flow-denied@kream.test")).isEmpty();
    }

    private String csrfCookie() {
        List<String> cookies = rest.getForEntity("/login", String.class).getHeaders().get(HttpHeaders.SET_COOKIE);
        assertThat(cookies).isNotNull();
        return cookies.stream().filter(cookie -> cookie.startsWith("XSRF-TOKEN=")).findFirst().orElseThrow();
    }

    private ResponseEntity<String> register(String email, String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            headers.add(HttpHeaders.COOKIE, "XSRF-TOKEN=" + token);
            headers.add("X-XSRF-TOKEN", token);
        }
        String body = "{\"data\":{\"email\":\"" + email + "\",\"userpw\":\"Passw0rd!\",\"hp\":\"01012341234\"}}";
        return rest.exchange("/api/customer_register", HttpMethod.POST, new HttpEntity<>(body, headers), String.class);
    }
}
