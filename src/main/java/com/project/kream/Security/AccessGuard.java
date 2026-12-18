package com.project.kream.Security;

import com.project.kream.Model.Entity.Customer;
import com.project.kream.Model.enumclass.CustomerRole;
import com.project.kream.Repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.function.Function;

/**
 * 요청에 실려 온 식별자가 로그인한 회원 본인의 것인지 확인한다.
 * 컨트롤러의 {@code @PreAuthorize("@guard....")} 에서 사용하며, 관리자는 항상 통과한다.
 */
@Component("guard")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccessGuard {
    private final AddressRepository addressRepository;
    private final CardInfoRepository cardInfoRepository;
    private final CartRepository cartRepository;
    private final AccountRepository accountRepository;
    private final PurchaseRepository purchaseRepository;
    private final SalesRepository salesRepository;
    private final StyleRepository styleRepository;
    private final StyleReplyRepository styleReplyRepository;
    private final StyleCustomerRepository styleCustomerRepository;

    /** 로그인한 회원의 id. 로그인하지 않았으면 null */
    public Long currentCustomerId() {
        Customer customer = currentCustomer();
        return customer == null ? null : customer.getId();
    }

    public boolean isAdmin() {
        Customer customer = currentCustomer();
        return customer != null && customer.getRole() == CustomerRole.ADMIN;
    }

    /** 회원 id 가 본인의 것인가 */
    public boolean self(Long customerId) {
        if (isAdmin()) {
            return true;
        }
        Long current = currentCustomerId();
        return current != null && current.equals(customerId);
    }

    public boolean ownsAddress(Long id) {
        return owns(id, addressRepository::findById, address -> address.getCustomer());
    }

    public boolean ownsCard(Long id) {
        return owns(id, cardInfoRepository::findById, card -> card.getCustomer());
    }

    public boolean ownsCart(Long id) {
        return owns(id, cartRepository::findById, cart -> cart.getCustomer());
    }

    public boolean ownsAccount(Long id) {
        return owns(id, accountRepository::findById, account -> account.getCustomer());
    }

    public boolean ownsPurchase(Long id) {
        return owns(id, purchaseRepository::findById, purchase -> purchase.getCustomer());
    }

    public boolean ownsSales(Long id) {
        return owns(id, salesRepository::findById, sales -> sales.getCustomer());
    }

    public boolean ownsStyle(Long id) {
        return owns(id, styleRepository::findById, style -> style.getCustomer());
    }

    public boolean ownsReply(Long id) {
        return owns(id, styleReplyRepository::findById, reply -> reply.getCustomer());
    }

    public boolean ownsStyleCustomer(Long id) {
        return owns(id, styleCustomerRepository::findById, styleCustomer -> styleCustomer.getCustomer());
    }

    private <T> boolean owns(Long id, Function<Long, Optional<T>> finder, Function<T, Customer> owner) {
        if (isAdmin()) {
            return true;
        }
        Long current = currentCustomerId();
        if (current == null || id == null) {
            return false;
        }
        return finder.apply(id)
                .map(owner)
                .map(customer -> current.equals(customer.getId()))
                .orElse(false);
    }

    private Customer currentCustomer() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomerContext)) {
            return null;
        }
        return ((CustomerContext) authentication.getPrincipal()).getCustomer();
    }
}
