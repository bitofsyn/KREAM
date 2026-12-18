package com.project.kream.Controller.RestController;

import org.springframework.security.access.prepost.PreAuthorize;
import com.project.kream.Controller.CrudController;
import com.project.kream.Model.Entity.CardInfo;
import com.project.kream.Model.Header;
import com.project.kream.Model.request.CardInfoApiRequest;
import com.project.kream.Model.response.CardInfoApiResponse;
import com.project.kream.Service.CardInfoService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class CardInfoRestController extends CrudController<CardInfoApiRequest, CardInfoApiResponse, CardInfo> {
    private final CardInfoService cardInfoService;

    // 카드 등록
    @PreAuthorize("@guard.self(#request.data?.customerId)")
    @PostMapping("/api/cardInfo_register")
    public Long create(@RequestBody Header<CardInfoApiRequest> request) {
        return cardInfoService.create(request);
    }
    // 카드 플래그 수정
    @PreAuthorize("@guard.ownsCard(#request.data?.id)")
    @PutMapping("/api/cardInfo_flag_update")
    public Long flagUpdate(@RequestBody Header<CardInfoApiRequest> request) {
        return cardInfoService.flagUpdate(request);
    }
    // 카드 리스트(회원아이디로 조회)
    @PreAuthorize("@guard.self(#id)")
    @GetMapping("/api/cardInfo_list/{id}")
    public Header<List<CardInfoApiResponse>> List(@PathVariable Long id){
        return cardInfoService.List(id);
    }

    // 카드 삭제
    @PreAuthorize("@guard.ownsCard(#id)")
    @DeleteMapping("/api/cardInfo_delete/{id}")
    public int delete(@PathVariable Long id){
        return cardInfoService.delete(id);
    }


}
