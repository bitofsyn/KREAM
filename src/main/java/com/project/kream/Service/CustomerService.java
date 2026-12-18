package com.project.kream.Service;

import com.project.kream.Model.Entity.*;
import com.project.kream.Model.Header;
import com.project.kream.Model.Pagination;
import com.project.kream.Model.enumclass.CustomerRank;
import com.project.kream.Model.enumclass.CustomerRole;
import com.project.kream.Model.enumclass.CustomerType;
import com.project.kream.Model.request.CustomerApiRequest;
import com.project.kream.Model.response.*;
import com.project.kream.Repository.CustomerRepository;
import com.project.kream.Repository.PurchaseRepository;
import com.project.kream.Repository.SalesRepository;
import com.project.kream.Repository.Specification.CustomerSpecification;
import com.project.kream.Repository.WithdrawalRepository;
import lombok.RequiredArgsConstructor;
import lombok.With;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Transactional
@Service
@RequiredArgsConstructor
public class CustomerService extends BaseService<CustomerApiRequest, CustomerApiResponse, Customer> {
    private final CustomerRepository customerRepository;
    private final SalesRepository salesRepository;
    private final MailService mailService;
    private final PasswordEncoder passwordEncoder;
    private final CustomerSpecification customerSpecification;
    private final StyleCustomerService styleCustomerService;
    private final WithdrawalRepository withdrawalRepository;
    private final PurchaseRepository purchaseRepository;
    private final WithdrawalService withdrawalService;

    public Header<Long> create(Header<CustomerApiRequest> request) {
        CustomerApiRequest customerApiRequest = request.getData();
        requireUnusedEmail(customerApiRequest.getEmail(), null);
        Customer customer1 = baseRepository.save(customerApiRequest.toEntity(passwordEncoder.encode(customerApiRequest.getUserpw())));

        String email = customer1.getEmail();

        styleCustomerService.create(customer1.getId(), email.substring(0,email.indexOf("@")));
        return Header.OK(customer1.getId());
    }

    /** 이메일은 로그인 아이디로 쓰이므로 다른 회원이 이미 쓰고 있으면 거부한다 */
    private void requireUnusedEmail(String email, Long ownerId) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("이메일을 입력해 주세요.");
        }
        boolean usedByAnother = customerRepository.findAllByEmail(email).stream()
                .anyMatch(customer -> !customer.getId().equals(ownerId));
        if (usedByAnother) {
            throw new IllegalArgumentException("이미 사용 중인 이메일입니다.");
        }
    }

    public Header<CustomerApiResponse> read(Long id){
        Customer customer = customerRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("해당 유저가 없음"));
        return Header.OK(new CustomerApiResponse(customer));
    }


    public int delete(Long id){
        Customer customer = customerRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("데이터가 없습니다."));
        withdrawalService.create(customer.getEmail(), customer.getHp());
        customerRepository.delete(customer);
        return 1;
    }

    public Boolean pwCheck(Long id, String userpw){
        Customer customer = customerRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("해당 유저가 없음"));
        return userpw != null && passwordEncoder.matches(userpw, customer.getUserpw());
    }

    /**
     * 회원 정보 수정.
     * 포인트·등급·회원유형은 관리자만 바꿀 수 있고, 비밀번호는 현재 비밀번호가 맞을 때만(관리자는 예외) 바뀐다.
     */
    public Long update(Header<CustomerApiRequest> request, boolean admin) {
        CustomerApiRequest customerApiRequest = request.getData();
        Customer customer = customerRepository.findById(customerApiRequest.getId()).orElseThrow(() -> new IllegalArgumentException("해당유저 없음"));

        requireUnusedEmail(customerApiRequest.getEmail(), customer.getId());

        String userpw = customer.getUserpw();
        String newPassword = customerApiRequest.getNewuserpw();
        if (newPassword != null && !newPassword.isBlank()) {
            if (!admin && !pwCheck(customer.getId(), customerApiRequest.getUserpw())) {
                throw new IllegalArgumentException("현재 비밀번호가 일치하지 않습니다.");
            }
            userpw = passwordEncoder.encode(newPassword);
        }
        Long point = admin && customerApiRequest.getPoint() != null ? customerApiRequest.getPoint() : customer.getPoint();

        customer.update(customerApiRequest.getEmail(), customer.getUserid(), userpw, customerApiRequest.getHp(), customerApiRequest.getShoesize(), customerApiRequest.getAgreement(), customerApiRequest.getPrivacyPolicy(), customerApiRequest.getSmsAllow(), customerApiRequest.getEmailAllow(), customerApiRequest.getImage(), point, customerApiRequest.getMessage());
        if (admin) {
            if (customerApiRequest.getRank() != null) {
                customer.setRank(customerApiRequest.getRank());
            }
            if (customerApiRequest.getType() != null) {
                customer.setType(customerApiRequest.getType());
            }
        }
        return customerApiRequest.getId();
    }

    public Header<List<CustomerListApiResponse>> List(CustomerType type, Pageable pageable){
        Page<Customer> customerList = customerRepository.findAllByType(type, pageable);
        List<CustomerListApiResponse> customerListApiResponseList = customerList.stream()
                .map(CustomerListApiResponse::new)
                .collect(Collectors.toList());


        return Header.OK(customerListApiResponseList, Pagination.of(customerList));
    }

    public void searchPW(String email, String hp){
        // 가입 여부가 응답으로 드러나지 않도록, 일치하는 회원이 없으면 조용히 끝낸다
        Customer customer = customerRepository.findByEmailAndHp(email, hp);
        if (customer != null) {
            mailService.sendTempPassword(customer);
        }
    }

    public String searchEmail(String hp){
        Customer customer = customerRepository.findByHp(hp);
        if (customer == null) {
            throw new IllegalArgumentException("일치하는 회원이 없습니다.");
        }
        return maskEmail(customer.getEmail());
    }

    /** 아이디의 첫 글자와 끝 글자만 남기고 가린다. 예) kream@kream.com -> k****m@kream.com */
    static String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) {
            return email;
        }
        return email.charAt(0) + "*".repeat(at - 1) + email.substring(at - 1);
    }

    // 마이페이지
    public Header<CustomerMypage1ApiResponse> mypage(Long id){
        Customer customer = baseRepository.getById(id);

        List<Purchase> purchaseList = customer.getPurchaseList();
        List<CustomerMypagePurchaseApiResponse> customerMypagePurchaseApiResponseList = purchaseList.stream()
                .map(purchase -> {
                    Product product = purchase.getProduct();
                    return new CustomerMypagePurchaseApiResponse(product, purchase);
                }).collect(Collectors.toList());

        List<Sales> salesList = customer.getSalesList();
        List<CustomerMypageSalesApiResponse> customerMypageSalesApiResponseList = salesList.stream()
                .map(sales -> {
                    Product product = sales.getProduct();
                    return new CustomerMypageSalesApiResponse(product, sales);
                }).collect(Collectors.toList());

        List<Cart> cartList = customer.getCartList();
        List<CustomerMypageCartApiResponse> customerMypageCartApiResponseList = cartList.stream()
                .map(cart -> {
                    Product product = cart.getProduct();
                    return new CustomerMypageCartApiResponse(product, cart, salesRepository.findByProductId(product.getId()));
                }).collect(Collectors.toList());

        return Header.OK(new CustomerMypage1ApiResponse(customer, customerMypagePurchaseApiResponseList, customerMypageSalesApiResponseList, customerMypageCartApiResponseList));
    }

    // 구매내역
    public Header<List<CustomerPurchaseInfoApiResponse>> purchaseInfo(Long id, String regdate1, String regdate2){
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yy-MM-dd");
        LocalDateTime startDatetime = LocalDate.parse(regdate1, formatter).atStartOfDay();
        LocalDateTime endDatetime = LocalDate.parse(regdate2, formatter).atTime(23, 59, 59);

        List<Purchase> purchaseList = purchaseRepository.findAllByCustomerIdAndRegdate(id, startDatetime, endDatetime);

        List<CustomerPurchaseInfoApiResponse> customerPurchaseInfoApiResponseList = purchaseList.stream()
                .map(purchase -> {
                    Product product = purchase.getProduct();
                    return new CustomerPurchaseInfoApiResponse(product, purchase);
                }).collect(Collectors.toList());

        return Header.OK(customerPurchaseInfoApiResponseList);
    }

    // 판매내역
    public Header<List<CustomerSalesInfoApiResponse>> salesInfo(Long id, String regdate1, String regdate2){
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yy-MM-dd");
        LocalDateTime startDatetime = LocalDate.parse(regdate1, formatter).atStartOfDay();
        LocalDateTime endDatetime = LocalDate.parse(regdate2, formatter).atTime(23, 59, 59);

        List<Sales> salesList = salesRepository.findAllByCustomerIdAndRegdate(id, startDatetime, endDatetime);
        List<CustomerSalesInfoApiResponse> customerSalesInfoApiResponseList = salesList.stream()
                .map(sales -> {
                    Product product = sales.getProduct();
                    return new CustomerSalesInfoApiResponse(product, sales);
                }).collect(Collectors.toList());

        return Header.OK(customerSalesInfoApiResponseList);
    }


    // 찜목록
    public Header<List<CustomerCartInfoApiResponse>> cartinfo(Long id){
        Customer customer = baseRepository.getById(id);

        List<Cart> cartList = customer.getCartList();
        List<CustomerCartInfoApiResponse> customerCartInfoApiResponseList = cartList.stream()
                .map(cart -> {
                    Product product = cart.getProduct();
                    return new CustomerCartInfoApiResponse(product, cart, salesRepository.findByProductId(product.getId()));
                }).collect(Collectors.toList());

        return Header.OK(customerCartInfoApiResponseList);
    }


    // 관리자
    public Header<CustomerInfoApiResponse> customerInfo(Long id){
        Customer customer = baseRepository.getById(id);

        List<Address> addressList = customer.getAddressList();
        List<CustomerAddressApiResponse> customerAddressApiResponses = addressList.stream()
                .map(CustomerAddressApiResponse::new).collect(Collectors.toList());

        List<CardInfo> cardInfoList = customer.getCardInfoList();
        List<CustomerCardInfoApiResponse> customerCardInfoApiResponses = cardInfoList.stream()
                .map(CustomerCardInfoApiResponse::new).collect(Collectors.toList());

        Account account = customer.getAccountList().get(0);
        String AccountNumber = "";
        String Bank = "";
        String Name = "";
        if (account==null) {
            AccountNumber = "정보없음";
            Bank = "정보없음";
            Name = "정보없음";
        }else{
            AccountNumber = account.getAccountNumber();
            Bank = account.getBank();
            Name = account.getName();
        }

        return Header.OK(new CustomerInfoApiResponse(customer, Bank, AccountNumber, Name, customerAddressApiResponses, customerCardInfoApiResponses));
    }

    public Header<List<CustomerSearchApiResponse>> dataList(Header<CustomerApiRequest> request, Pageable pageable){
        Page<Customer> customerList = customerSpecification.searchCustomerList(request, pageable);

        List<CustomerSearchApiResponse> customerSearchApiResponseList = customerList.stream()
                .map(CustomerSearchApiResponse::new).collect(Collectors.toList());


        return Header.OK(customerSearchApiResponseList, Pagination.of(customerList));
    }

}
