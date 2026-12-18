package com.project.kream.Security;

import com.project.kream.Model.Entity.Address;
import com.project.kream.Model.Entity.Cart;
import com.project.kream.Model.Entity.Customer;
import com.project.kream.Model.Entity.Product;
import com.project.kream.Model.enumclass.CustomerRank;
import com.project.kream.Model.enumclass.CustomerRole;
import com.project.kream.Model.enumclass.CustomerType;
import com.project.kream.Repository.AddressRepository;
import com.project.kream.Repository.CartRepository;
import com.project.kream.Repository.CustomerRepository;
import com.project.kream.Repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 누가 어떤 API·페이지에 접근할 수 있는지 검증한다.
 * (비로그인 / 일반 회원 본인 / 다른 회원 / 관리자)
 */
@SpringBootTest
@AutoConfigureMockMvc
class ApiAccessControlTest {
    private static final String PASSWORD = "Passw0rd!";

    @Autowired MockMvc mvc;
    @Autowired CustomerRepository customerRepository;
    @Autowired AddressRepository addressRepository;
    @Autowired CartRepository cartRepository;
    @Autowired com.project.kream.Repository.ProImgRepository proImgRepository;
    @Autowired com.project.kream.Repository.FollowRepository followRepository;
    @Autowired com.project.kream.Repository.StyleCustomerRepository styleCustomerRepository;
    @Autowired ProductRepository productRepository;
    @Autowired PasswordEncoder passwordEncoder;
    @org.springframework.boot.test.mock.mockito.MockBean org.springframework.mail.javamail.JavaMailSender mailSender;

    Customer me;
    Customer other;
    Customer admin;

    @BeforeEach
    void setUp() {
        cartRepository.deleteAll();
        followRepository.deleteAll();
        addressRepository.deleteAll();
        styleCustomerRepository.deleteAll();
        customerRepository.deleteAll();
        me = saveCustomer("me@kream.test", "01011112222", CustomerRole.USER);
        other = saveCustomer("other@kream.test", "01033334444", CustomerRole.USER);
        admin = saveCustomer("admin@kream.test", "01055556666", CustomerRole.ADMIN);
    }

    // ---------- 비로그인 ----------

    @Test
    void 비로그인_사용자는_회원_API를_호출하면_401을_받는다() throws Exception {
        mvc.perform(get("/api/customer_detail/{id}", me.getId())).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/Address_list/{id}", me.getId())).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/customer_list/일반")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/customer_delete/{id}", me.getId()).with(csrf())).andExpect(status().isUnauthorized());
    }

    @Test
    void 비로그인_사용자도_공개_조회_API는_호출할_수_있다() throws Exception {
        mvc.perform(get("/api/board_noticeList")).andExpect(status().isOk());
        mvc.perform(get("/api/prosize_list")).andExpect(status().isOk());
    }

    @Test
    void 비로그인_사용자가_관리자_페이지에_가면_로그인_페이지로_보낸다() throws Exception {
        mvc.perform(get("/pages")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/pages/member/all")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/my")).andExpect(status().is3xxRedirection());
    }

    @Test
    void 임의_회원의_비밀번호를_초기화하던_메일_API는_없어졌다() throws Exception {
        String before = customerRepository.findById(me.getId()).orElseThrow().getUserpw();

        mvc.perform(get("/api/sendMail/{email}", me.getEmail())).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/sendMail/{email}", me.getEmail()).with(as(other))).andExpect(status().isNotFound());

        assertThat(customerRepository.findById(me.getId()).orElseThrow().getUserpw()).isEqualTo(before);
    }

    // ---------- CSRF ----------

    @Test
    void CSRF_토큰이_없는_변경_요청은_로그인한_회원이라도_403이다() throws Exception {
        Address mine = saveAddress(me);

        mvc.perform(delete("/api/Address_delete/{id}", mine.getId()).with(as(me))).andExpect(status().isForbidden());
        mvc.perform(patch("/api/customer_update").with(as(me)).contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody(me, "\"hp\":\"01000000000\"")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/customer_register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\":{\"email\":\"csrf@kream.test\",\"userpw\":\"" + PASSWORD + "\"}}"))
                .andExpect(status().isForbidden());

        assertThat(addressRepository.existsById(mine.getId())).isTrue();
        assertThat(customerRepository.findById(me.getId()).orElseThrow().getHp()).isEqualTo("01011112222");
        assertThat(customerRepository.findByEmail("csrf@kream.test")).isEmpty();
    }

    @Test
    void 잘못된_CSRF_토큰도_거부한다() throws Exception {
        Address mine = saveAddress(me);

        mvc.perform(delete("/api/Address_delete/{id}", mine.getId()).with(as(me)).with(csrf().useInvalidToken()))
                .andExpect(status().isForbidden());

        assertThat(addressRepository.existsById(mine.getId())).isTrue();
    }

    @Test
    void 로그인_폼에는_CSRF_토큰이_들어_있고_토큰_없이는_로그인할_수_없다() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"_csrf\"")));
        mvc.perform(post("/login_proc").param("email", me.getEmail()).param("userpw", PASSWORD))
                .andExpect(status().isForbidden())
                .andExpect(unauthenticated());
    }

    @Test
    void 로그아웃은_링크로_동작한다() throws Exception {
        mvc.perform(get("/logout").with(as(me)))
                .andExpect(redirectedUrl("/login"))
                .andExpect(unauthenticated());
    }

    // ---------- 일반 회원 ----------

    @Test
    void 관리자_페이지와_관리자_API는_일반_회원에게_403이다() throws Exception {
        mvc.perform(get("/pages").with(as(me))).andExpect(status().isForbidden());
        mvc.perform(get("/api/customer_list/일반").with(as(me))).andExpect(status().isForbidden());
        mvc.perform(get("/api/customer_info/{id}", other.getId()).with(as(me))).andExpect(status().isForbidden());
        mvc.perform(get("/api/dash_board").with(as(me))).andExpect(status().isForbidden());
        mvc.perform(delete("/api/pro_delete/1").with(as(me)).with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    void 회원은_본인_정보만_조회할_수_있고_비밀번호_해시는_응답에_없다() throws Exception {
        mvc.perform(get("/api/customer_detail/{id}", me.getId()).with(as(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value(me.getEmail()))
                .andExpect(jsonPath("$.data.userpw").doesNotExist());

        mvc.perform(get("/api/customer_detail/{id}", other.getId()).with(as(me))).andExpect(status().isForbidden());
        mvc.perform(get("/api/customer_mypage/{id}", other.getId()).with(as(me))).andExpect(status().isForbidden());
        mvc.perform(get("/api/cardInfo_list/{id}", other.getId()).with(as(me))).andExpect(status().isForbidden());
        mvc.perform(get("/api/account_detail/{id}", other.getId()).with(as(me))).andExpect(status().isForbidden());
    }

    @Test
    void 세션_API는_경로의_이메일과_무관하게_본인_id만_돌려준다() throws Exception {
        mvc.perform(get("/api/customer_session/{email}", other.getEmail()).with(as(me)))
                .andExpect(status().isOk())
                .andExpect(content().string(String.valueOf(me.getId())));
    }

    @Test
    void 다른_회원을_탈퇴시킬_수_없다() throws Exception {
        mvc.perform(delete("/api/customer_delete/{id}", other.getId()).with(csrf()).with(as(me))).andExpect(status().isForbidden());

        assertThat(customerRepository.existsById(other.getId())).isTrue();
    }

    @Test
    void 다른_회원의_주소는_조회_수정_삭제할_수_없다() throws Exception {
        Address othersAddress = saveAddress(other);

        mvc.perform(get("/api/Address_list/{id}", other.getId()).with(as(me))).andExpect(status().isForbidden());
        mvc.perform(get("/api/Address_detail/{id}", othersAddress.getId()).with(as(me))).andExpect(status().isForbidden());
        mvc.perform(put("/api/Address_update").with(as(me)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\":{\"id\":" + othersAddress.getId() + ",\"name\":\"탈취\"}}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/Address_delete/{id}", othersAddress.getId()).with(csrf()).with(as(me))).andExpect(status().isForbidden());

        assertThat(addressRepository.findById(othersAddress.getId()).orElseThrow().getName()).isEqualTo("홍길동");
    }

    @Test
    void 다른_회원_이름으로_주소를_등록할_수_없다() throws Exception {
        mvc.perform(post("/api/Address_register").with(as(me)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\":{\"customerId\":" + other.getId() + ",\"name\":\"침입\"}}"))
                .andExpect(status().isForbidden());

        assertThat(addressRepository.findAllByCustomerId(other.getId())).isEmpty();
    }

    @Test
    void 본인_주소는_조회하고_삭제할_수_있다() throws Exception {
        Address mine = saveAddress(me);

        mvc.perform(get("/api/Address_list/{id}", me.getId()).with(as(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("홍길동"));
        mvc.perform(delete("/api/Address_delete/{id}", mine.getId()).with(csrf()).with(as(me))).andExpect(status().isOk());

        assertThat(addressRepository.existsById(mine.getId())).isFalse();
    }

    @Test
    void 상품과_사이즈로_찜을_지울_때_다른_회원의_찜은_남는다() throws Exception {
        Product product = productRepository.save(Product.builder().name("Jordan 1").build());
        cartRepository.save(Cart.builder().product(product).customer(me).sizeType("270").build());
        Cart othersCart = cartRepository.save(Cart.builder().product(product).customer(other).sizeType("270").build());

        mvc.perform(delete("/api/cart_delete/{productId}/{size}", product.getId(), "270").with(as(me)).with(csrf()))
                .andExpect(status().isOk());

        assertThat(cartRepository.findAll()).extracting(Cart::getId).containsExactly(othersCart.getId());
    }

    @Test
    void 다른_회원_id로_좋아요나_팔로우를_할_수_없다() throws Exception {
        mvc.perform(post("/api/styleLike_like/{customerId}/{styleId}", other.getId(), 1).with(as(me)).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/api/replyLike_like/{customerId}/{replyId}", other.getId(), 1).with(as(me)).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/api/follow_link/{followingId}/{followerId}", me.getId(), other.getId()).with(as(me)).with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    void 팔로우는_POST로_누를_때마다_켜지고_꺼진다() throws Exception {
        mvc.perform(post("/api/follow_link/{followingId}/{followerId}", other.getId(), me.getId()).with(as(me)).with(csrf()))
                .andExpect(status().isOk()).andExpect(content().string("true"));
        assertThat(followRepository.existsByFollowingIdAndFollowerId(other.getId(), me.getId())).isTrue();

        mvc.perform(post("/api/follow_link/{followingId}/{followerId}", other.getId(), me.getId()).with(as(me)).with(csrf()))
                .andExpect(status().isOk()).andExpect(content().string("false"));
        assertThat(followRepository.existsByFollowingIdAndFollowerId(other.getId(), me.getId())).isFalse();
    }

    @Test
    void 좋아요와_팔로우는_GET이나_토큰_없는_요청으로는_바뀌지_않는다() throws Exception {
        mvc.perform(get("/api/follow_link/{followingId}/{followerId}", other.getId(), me.getId()).with(as(me))).andExpect(status().isMethodNotAllowed());
        mvc.perform(get("/api/styleLike_like/{customerId}/{styleId}", me.getId(), 1).with(as(me))).andExpect(status().isMethodNotAllowed());
        mvc.perform(get("/api/replyLike_like/{customerId}/{replyId}", me.getId(), 1).with(as(me))).andExpect(status().isMethodNotAllowed());
        mvc.perform(post("/api/follow_link/{followingId}/{followerId}", other.getId(), me.getId()).with(as(me))).andExpect(status().isForbidden());

        assertThat(followRepository.existsByFollowingIdAndFollowerId(other.getId(), me.getId())).isFalse();
    }

    @Test
    void 본인_주소를_수정하면_저장된다() throws Exception {
        Address mine = saveAddress(me);

        mvc.perform(put("/api/Address_update").with(as(me)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\":{\"id\":" + mine.getId() + ",\"name\":\"김철수\",\"hp\":\"01012345678\",\"zipcode\":\"54321\",\"detail1\":\"부산\",\"detail2\":\"202호\"}}"))
                .andExpect(status().isOk());

        assertThat(addressRepository.findById(mine.getId()).orElseThrow().getName()).isEqualTo("김철수");
    }

    // ---------- 로그인 ----------

    @Test
    void 올바른_이메일과_비밀번호로_로그인하면_메인으로_이동한다() throws Exception {
        mvc.perform(formLogin("/login_proc").userParameter("email").passwordParam("userpw").user(me.getEmail()).password(PASSWORD))
                .andExpect(authenticated().withUsername(me.getEmail()))
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void 비밀번호가_틀리면_로그인되지_않고_로그인_화면에_안내를_보여준다() throws Exception {
        mvc.perform(formLogin("/login_proc").userParameter("email").passwordParam("userpw").user(me.getEmail()).password("wrong"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));
        mvc.perform(get("/login?error"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("이메일 또는 비밀번호가 일치하지 않습니다.")));
    }

    // ---------- 구매·판매 확정 화면 ----------

    @Test
    void 구매_확정_화면이_호출하는_주소로_상품과_내_배송지를_조회한다() throws Exception {
        Product product = saveProductWithImage();
        saveAddress(me);

        mvc.perform(get("/api/pro_buyfinal/{productId}/{customerId}/{size}/{price}/{date}", product.getId(), me.getId(), "270", 150000, 30).with(as(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Jordan 1"))
                .andExpect(jsonPath("$.data.originFileName").value("jordan.png"))
                .andExpect(jsonPath("$.data.price").value(150000))
                .andExpect(jsonPath("$.data.productAddressApiResponseList[0].name").value("홍길동"));
    }

    @Test
    void 판매_확정_화면이_호출하는_주소로_상품과_내_배송지를_조회한다() throws Exception {
        Product product = saveProductWithImage();
        saveAddress(me);

        mvc.perform(get("/api/pro_sellfinal/{productId}/{customerId}/{size}/{price}", product.getId(), me.getId(), "270", 150000).with(as(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Jordan 1"))
                .andExpect(jsonPath("$.data.modelNumber").value("555088-134"))
                .andExpect(jsonPath("$.data.originFileName").value("jordan.png"))
                .andExpect(jsonPath("$.data.price").value(150000))
                .andExpect(jsonPath("$.data.productAddressApiResponseList[0].name").value("홍길동"));
    }

    @Test
    void 구매_판매_확정_정보는_다른_회원_id로_조회할_수_없다() throws Exception {
        Product product = saveProductWithImage();

        mvc.perform(get("/api/pro_buyfinal/{productId}/{customerId}/{size}/{price}/{date}", product.getId(), other.getId(), "270", 150000, 30).with(as(me)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/pro_sellfinal/{productId}/{customerId}/{size}/{price}", product.getId(), other.getId(), "270", 150000).with(as(me)))
                .andExpect(status().isForbidden());
    }

    @Test
    void 찜_팝업과_관리자_상품_상세는_상품_이름과_이미지_파일명을_돌려준다() throws Exception {
        Product product = saveProductWithImage();

        mvc.perform(get("/api/pro_userlist_cart/{productId}/{customerId}", product.getId(), me.getId()).with(as(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(product.getId()))
                .andExpect(jsonPath("$.data.name").value("Jordan 1"))
                .andExpect(jsonPath("$.data.korName").value("조던 1"))
                .andExpect(jsonPath("$.data.origFileName").value("jordan.png"));
        mvc.perform(get("/api/pro_ad_detail/{id}", product.getId()).with(as(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.proimgPathApiResponseList[0].origFileName").value("jordan.png"));
    }

    // ---------- 회원 정보 수정 ----------

    @Test
    void 회원이_요청에_포인트와_등급을_실어도_바뀌지_않는다() throws Exception {
        mvc.perform(patch("/api/customer_update").with(as(me)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody(me, "\"point\":999999,\"rank\":\"DIAMOND\",\"hp\":\"01099990000\"")))
                .andExpect(status().isOk());

        Customer saved = customerRepository.findById(me.getId()).orElseThrow();
        assertThat(saved.getPoint()).isEqualTo(100L);
        assertThat(saved.getRank()).isEqualTo(CustomerRank.BRONZE);
        assertThat(saved.getHp()).isEqualTo("01099990000");
    }

    @Test
    void 다른_회원의_정보는_수정할_수_없다() throws Exception {
        mvc.perform(patch("/api/customer_update").with(as(me)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody(other, "\"hp\":\"01000000000\"")))
                .andExpect(status().isForbidden());

        assertThat(customerRepository.findById(other.getId()).orElseThrow().getHp()).isEqualTo("01033334444");
    }

    @Test
    void 현재_비밀번호가_틀리면_비밀번호를_바꿀_수_없다() throws Exception {
        mvc.perform(patch("/api/customer_update").with(as(me)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody(me, "\"userpw\":\"wrong\",\"newuserpw\":\"NewPassw0rd!\"")))
                .andExpect(status().isBadRequest());

        assertThat(passwordEncoder.matches(PASSWORD, customerRepository.findById(me.getId()).orElseThrow().getUserpw())).isTrue();
    }

    @Test
    void 현재_비밀번호가_맞으면_새_비밀번호가_암호화되어_저장된다() throws Exception {
        mvc.perform(patch("/api/customer_update").with(as(me)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody(me, "\"userpw\":\"" + PASSWORD + "\",\"newuserpw\":\"NewPassw0rd!\"")))
                .andExpect(status().isOk());

        String stored = customerRepository.findById(me.getId()).orElseThrow().getUserpw();
        assertThat(stored).isNotEqualTo("NewPassw0rd!");
        assertThat(passwordEncoder.matches("NewPassw0rd!", stored)).isTrue();
    }

    @Test
    void 비밀번호_확인은_본문으로_받고_본인_것만_확인한다() throws Exception {
        mvc.perform(post("/api/customer_pwcheck").with(as(me)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\":{\"id\":" + me.getId() + ",\"userpw\":\"" + PASSWORD + "\"}}"))
                .andExpect(status().isOk()).andExpect(content().string("true"));
        mvc.perform(post("/api/customer_pwcheck").with(as(me)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\":{\"id\":" + me.getId() + ",\"userpw\":\"wrong\"}}"))
                .andExpect(status().isOk()).andExpect(content().string("false"));
        mvc.perform(post("/api/customer_pwcheck").with(as(me)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\":{\"id\":" + other.getId() + ",\"userpw\":\"" + PASSWORD + "\"}}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void 다른_회원이_쓰는_이메일로는_바꿀_수_없다() throws Exception {
        mvc.perform(patch("/api/customer_update").with(as(me)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\":{\"id\":" + me.getId() + ",\"email\":\"" + other.getEmail() + "\"}}"))
                .andExpect(status().isBadRequest());

        assertThat(customerRepository.findById(me.getId()).orElseThrow().getEmail()).isEqualTo("me@kream.test");
    }

    @Test
    void 회원가입은_누구나_할_수_있지만_포인트와_권한은_요청_값을_따르지_않는다() throws Exception {
        mvc.perform(post("/api/customer_register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\":{\"email\":\"new@kream.test\",\"userpw\":\"" + PASSWORD + "\",\"hp\":\"01077778888\",\"point\":999999,\"role\":\"ADMIN\"}}"))
                .andExpect(status().isOk());

        Customer saved = customerRepository.findByEmail("new@kream.test").orElseThrow();
        assertThat(saved.getPoint()).isZero();
        assertThat(saved.getRole()).isEqualTo(CustomerRole.USER);
        assertThat(saved.getUserpw()).isNotEqualTo(PASSWORD);

        mvc.perform(post("/api/customer_register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\":{\"email\":\"new@kream.test\",\"userpw\":\"" + PASSWORD + "\"}}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 요청_본문에_data가_없어도_500이_아니라_403으로_거부한다() throws Exception {
        mvc.perform(post("/api/Address_register").with(as(me)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    // ---------- 관리자 ----------

    @Test
    void 관리자는_관리자_API와_회원_정보에_접근할_수_있다() throws Exception {
        mvc.perform(get("/pages").with(as(admin))).andExpect(status().isOk());
        mvc.perform(get("/api/customer_list/일반").with(as(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].userpw").doesNotExist());
        mvc.perform(get("/api/customer_detail/{id}", me.getId()).with(as(admin))).andExpect(status().isOk());
    }

    @Test
    void 관리자는_회원의_포인트와_등급을_바꿀_수_있다() throws Exception {
        mvc.perform(patch("/api/customer_update").with(as(admin)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody(me, "\"point\":5000,\"rank\":\"GOLD\",\"hp\":\"01011112222\"")))
                .andExpect(status().isOk());

        Customer saved = customerRepository.findById(me.getId()).orElseThrow();
        assertThat(saved.getPoint()).isEqualTo(5000L);
        assertThat(saved.getRank()).isEqualTo(CustomerRank.GOLD);
    }

    // ---------- 공개 계정 찾기 ----------

    @Test
    void 이메일_찾기는_가려진_이메일만_돌려준다() throws Exception {
        mvc.perform(get("/api/customer_searchEmail/{hp}", me.getHp()))
                .andExpect(status().isOk())
                .andExpect(content().string("m*e@kream.test"));
        mvc.perform(get("/api/customer_searchEmail/{hp}", "01000000000")).andExpect(status().isBadRequest());
    }

    @Test
    void 비밀번호_찾기는_일치하는_회원이_없어도_같은_응답을_준다() throws Exception {
        mvc.perform(post("/api/customer_searchpw").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\":{\"email\":\"nobody@kream.test\",\"hp\":\"01000000000\"}}"))
                .andExpect(status().isOk());
    }

    @Test
    void 비밀번호_찾기는_이메일과_전화번호가_맞으면_임시_비밀번호로_바꾸고_메일을_보낸다() throws Exception {
        String before = customerRepository.findById(me.getId()).orElseThrow().getUserpw();

        mvc.perform(post("/api/customer_searchpw").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\":{\"email\":\"" + me.getEmail() + "\",\"hp\":\"" + me.getHp() + "\"}}"))
                .andExpect(status().isOk());

        org.mockito.Mockito.verify(mailSender).send(org.mockito.ArgumentMatchers.any(org.springframework.mail.SimpleMailMessage.class));
        assertThat(customerRepository.findById(me.getId()).orElseThrow().getUserpw()).isNotEqualTo(before);
    }

    @Test
    void 비밀번호_찾기는_GET이나_토큰_없는_요청으로는_동작하지_않는다() throws Exception {
        String before = customerRepository.findById(me.getId()).orElseThrow().getUserpw();
        String body = "{\"data\":{\"email\":\"" + me.getEmail() + "\",\"hp\":\"" + me.getHp() + "\"}}";

        mvc.perform(get("/api/customer_searchpw/{email}/{hp}", me.getEmail(), me.getHp())).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/customer_searchpw").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());

        org.mockito.Mockito.verifyNoInteractions(mailSender);
        assertThat(customerRepository.findById(me.getId()).orElseThrow().getUserpw()).isEqualTo(before);
    }

    // ---------- helper ----------

    private RequestPostProcessor as(Customer customer) {
        return user(new CustomerContext(customer));
    }

    private String updateBody(Customer target, String fields) {
        return "{\"data\":{\"id\":" + target.getId() + ",\"email\":\"" + target.getEmail() + "\"," + fields + "}}";
    }

    private Customer saveCustomer(String email, String hp, CustomerRole role) {
        return customerRepository.save(Customer.builder()
                .email(email)
                .userid(email.substring(0, email.indexOf('@')))
                .userpw(passwordEncoder.encode(PASSWORD))
                .hp(hp)
                .point(100L)
                .rank(CustomerRank.BRONZE)
                .type(CustomerType.일반)
                .role(role)
                .build());
    }

    private Product saveProductWithImage() {
        Product product = productRepository.save(Product.builder().name("Jordan 1").korName("조던 1").modelNumber("555088-134").build());
        proImgRepository.save(com.project.kream.Model.Entity.ProImg.builder()
                .origFileName("jordan.png").filePath("/tmp/jordan.png").fileSize(1L).product(product).build());
        return product;
    }

    private Address saveAddress(Customer owner) {
        return addressRepository.save(Address.builder()
                .name("홍길동").hp(owner.getHp()).zipcode("12345").detail1("서울").detail2("101호")
                .customer(owner)
                .build());
    }
}
