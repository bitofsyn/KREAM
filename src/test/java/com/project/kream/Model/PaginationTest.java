package com.project.kream.Model;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;

class PaginationTest {

    @ParameterizedTest(name = "{0}번째 페이지(0부터), 전체 {1}건 -> {2}~{3}")
    @CsvSource({
            "0,   95, 1,  5",   // 첫 묶음
            "4,   95, 1,  5",   // 첫 묶음의 마지막 페이지
            "5,   95, 6, 10",   // 둘째 묶음의 첫 페이지
            "7,   75, 6,  8",   // 마지막 묶음은 전체 페이지 수에서 끊긴다
            "0,    0, 1,  0",   // 데이터가 없으면 끝 페이지는 0
    })
    void 현재_페이지가_속한_5개_묶음의_시작과_끝을_계산한다(int page, long total, int start, int end) {
        Pagination pagination = Pagination.of(new PageImpl<>(Collections.emptyList(), PageRequest.of(page, 10), total));

        assertThat(pagination.getStartPage()).isEqualTo(start);
        assertThat(pagination.getEndPage()).isEqualTo(end);
        assertThat(pagination.getCurrentPage()).isEqualTo(page);
        assertThat(pagination.getTotalElements()).isEqualTo(total);
    }
}
