package com.project.kream.Model.response;

import com.project.kream.Model.Entity.Account;
import com.project.kream.Model.Entity.Product;
import lombok.*;

import java.util.List;

@Getter
public class ProductSellFinalResponse {
    private Long id;
    private String name;
    private String korName;
    private String originFileName;
    private String size;
    private String modelNumber;
    private String accountName;
    private Long accountId;
    private Long price;
    private String bank;
    private String accountNumber;
    private List<ProductAddressApiResponse> productAddressApiResponseList;

    public ProductSellFinalResponse(Product product, Account account, String size, Long price, List<ProductAddressApiResponse> productAddressApiResponseList) {
        this.id = product.getId();
        this.name = product.getName();
        this.korName = product.getKorName();
        this.originFileName = product.getProImgList().get(0).getOrigFileName();
        this.size = size;
        this.modelNumber = product.getModelNumber();
        this.accountName = account.getName();
        this.accountId = account.getId();
        this.price = price;
        this.bank = account.getBank();
        this.accountNumber = account.getAccountNumber();
        this.productAddressApiResponseList = productAddressApiResponseList;
    }
}
