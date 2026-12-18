package com.project.kream.Service;

import com.project.kream.Model.Entity.Cart;
import com.project.kream.Model.Header;
import com.project.kream.Model.request.CartApiRequest;
import com.project.kream.Model.response.CartApiResponse;
import com.project.kream.Repository.CartRepository;
import com.project.kream.Repository.CustomerRepository;
import com.project.kream.Repository.ProductRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@AllArgsConstructor
public class CartService extends BaseService<CartApiRequest, CartApiResponse, Cart>{
    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final CartRepository cartRepository;

    public Long create(Header<CartApiRequest> request) {
        CartApiRequest cartApiRequest = request.getData();
        Cart cart = cartRepository.save(cartApiRequest.toEntity(productRepository.getById(cartApiRequest.getProductId()),customerRepository.getById(cartApiRequest.getCustomerId()) ));
        return cart.getId();
    }

    /** 로그인한 회원이 해당 상품·사이즈로 담아 둔 찜만 지운다 */
    public Header<CartApiResponse> delete(Long productId, String sizeType, Long customerId){
        cartRepository.deleteAll(cartRepository.findAllByProductIdAndSizeTypeAndCustomerId(productId, sizeType, customerId));
        return Header.OK();
    }

    public int myDelete(Long cartId){
        Optional<Cart> cartOptional = cartRepository.findById(cartId);
        if(cartOptional.isPresent()){
            cartRepository.delete(cartOptional.get());
            return 1;
        }
        return 0;
    }
}
