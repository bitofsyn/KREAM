package com.project.kream.Controller.RestController;

import org.springframework.security.access.prepost.PreAuthorize;
import com.project.kream.Controller.CrudController;
import com.project.kream.Model.Entity.Address;
import com.project.kream.Model.Header;
import com.project.kream.Model.request.AddressApiRequest;
import com.project.kream.Model.response.AddressApiResponse;
import com.project.kream.Service.AddressService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class AddressRestController extends CrudController<AddressApiRequest, AddressApiResponse, Address> {
    private final AddressService addressService;

    // 주소 등록
    @PreAuthorize("@guard.self(#request.data?.customerId)")
    @PostMapping("/api/Address_register")
    public Header<Long> create(@RequestBody Header<AddressApiRequest> request) {
        return addressService.create(request);
    }

    // 기본 배송지 수정
    @PreAuthorize("@guard.ownsAddress(#request.data?.id)")
    @PutMapping("/api/Address_flag_update")
    public Long flagUpdate(@RequestBody Header<AddressApiRequest> request) {
        return addressService.flagUpdate(request);
    }

    // 주소 수정
    @PreAuthorize("@guard.ownsAddress(#request.data?.id)")
    @PutMapping("/api/Address_update")
    public Long update(@RequestBody Header<AddressApiRequest> request) {
        return addressService.update(request);
    }

    // 주소 리스트
    @PreAuthorize("@guard.self(#id)")
    @GetMapping("/api/Address_list/{id}")
    public Header<List<AddressApiResponse>> List(@PathVariable Long id){
        return addressService.List(id);
    }

    // 주소 삭제
    @PreAuthorize("@guard.ownsAddress(#id)")
    @DeleteMapping("/api/Address_delete/{id}")
    public int delete(@PathVariable Long id){
        return addressService.delete(id);
    }

    // 주소 상세
    @PreAuthorize("@guard.ownsAddress(#id)")
    @GetMapping("/api/Address_detail/{id}")
    public Header<AddressApiResponse> read(@PathVariable Long id){
        return addressService.read(id);
    }
}
