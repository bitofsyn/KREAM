package com.project.kream.Model;

import com.project.kream.Model.Entity.Customer;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Pagination {
    private int totalPages;
    private Long totalElements;
    private int currentPage;
    private int currentElements;
    private int startPage;
    private int endPage;

    /** 화면 하단에 한 번에 보여 줄 페이지 번호 개수 */
    private static final int PAGE_BLOCK_SIZE = 5;

    /** 현재 페이지가 속한 페이지 번호 묶음(1~5, 6~10 ...)의 시작·끝을 계산해 담는다 */
    public static Pagination of(Page<?> page) {
        int startPage = (page.getNumber() / PAGE_BLOCK_SIZE) * PAGE_BLOCK_SIZE + 1;
        int endPage = Math.min(startPage + PAGE_BLOCK_SIZE - 1, page.getTotalPages());
        return new Pagination(page, startPage, endPage);
    }

    public Pagination(Page<?> list, int startPage, int endPage) {
        this.totalPages = list.getTotalPages();
        this.totalElements = list.getTotalElements();
        this.currentPage = list.getNumber();
        this.currentElements = list.getNumberOfElements();
        this.startPage = startPage;
        this.endPage = endPage;
    }

    public Pagination(Page<?> list) {
        this.totalPages = list.getTotalPages();
        this.totalElements = list.getTotalElements();
        this.currentPage = list.getNumber();
        this.currentElements = list.getNumberOfElements();
    }
}
