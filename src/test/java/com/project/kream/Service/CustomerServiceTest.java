package com.project.kream.Service;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class CustomerServiceTest {

    @ParameterizedTest
    @CsvSource({
            "kream@kream.com,  k****m@kream.com",
            "ab@kream.com,     a*b@kream.com",
            "a@kream.com,      a@kream.com",
    })
    void 이메일_아이디는_첫_글자와_끝_글자만_남기고_가린다(String email, String masked) {
        assertThat(CustomerService.maskEmail(email)).isEqualTo(masked);
    }
}
