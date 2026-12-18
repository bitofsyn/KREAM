package com.project.kream.Security;

import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.builders.WebSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.authentication.DelegatingAuthenticationEntryPoint;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

import java.util.LinkedHashMap;

@EnableWebSecurity
@EnableGlobalMethodSecurity(prePostEnabled = true)
public class WebSecurityConfig extends WebSecurityConfigurerAdapter {

    /** 관리자만 호출할 수 있는 API */
    private static final String[] ADMIN_API = {
            "/api/dash_board",
            "/api/customer_list/**", "/api/customer_info/**", "/api/customer_dataList",
            "/api/board_register", "/api/board_update", "/api/board_delete/**", "/api/board_dataList",
            "/api/customer_Qna_detail/**", "/api/customer_Qna_update", "/api/customer_Qna_delete/**", "/api/customer_Qna_list",
            "/api/product_Qna_detail/**", "/api/product_Qna_update", "/api/product_Qna_delete/**", "/api/product_Qna_list",
            "/api/dev_register", "/api/dev_update", "/api/dev_list", "/api/dev_delete/**", "/api/dev_delivery/**",
            "/api/pro_register", "/api/pro_update", "/api/pro_imgUpload/**", "/api/pro_adminlist",
            "/api/pro_ad_detail/**", "/api/pro_delete/**", "/api/pro_dataList", "/api/pro_post_count",
            "/api/prosize_register", "/api/prosize_update", "/api/prosize_delete/**",
            "/api/purchase_update", "/api/purchase_list", "/api/purchase_nopayList", "/api/purchase_info/**",
            "/api/sales_update", "/api/sales_list", "/api/sales_info/**",
            "/api/with_list", "/api/with_dataList"
    };

    /** 로그인 없이 호출할 수 있는 조회 API */
    private static final String[] PUBLIC_GET_API = {
            "/api/main", "/api/pro_detail/**", "/api/pro_buy_info/**", "/api/pro_sell_info/**",
            "/api/prosize_list", "/api/protag_list", "/api/hashtag_list", "/api/trans_list/**",
            "/api/board_list/**", "/api/board_detail/**", "/api/board_noticeList", "/api/board_faqList",
            "/api/style_hit_list/**", "/api/style_user_list/**", "/api/style_hash_list/**",
            "/api/style_detailList/**", "/api/style_detail_user_List/**", "/api/style_search",
            "/api/style_detail/**", "/api/style_customer_detail/**", "/api/st_reply_pop/**",
            "/api/customer_searchEmail/**"
    };

    /** 로그인 없이 호출할 수 있는 POST API (회원가입, 비밀번호 찾기, 상품 검색) */
    private static final String[] PUBLIC_POST_API = {
            "/api/customer_register", "/api/customer_searchpw",
            "/api/pro_userlist", "/api/pro_usersearchlist/**", "/api/pro_searchlist/**", "/api/pro_style_searchlist/**"
    };

    @Bean
    public PasswordEncoder passwordEncoder() {
        // 비밀번호 암호화
        return new BCryptPasswordEncoder();
    }

    /** 로그인하지 않은 요청 : API 는 401 로 응답하고, 화면은 로그인 페이지로 보낸다 */
    private AuthenticationEntryPoint authenticationEntryPoint() {
        LinkedHashMap<RequestMatcher, AuthenticationEntryPoint> entryPoints = new LinkedHashMap<>();
        entryPoints.put(new AntPathRequestMatcher("/api/**"), new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED));
        DelegatingAuthenticationEntryPoint entryPoint = new DelegatingAuthenticationEntryPoint(entryPoints);
        entryPoint.setDefaultEntryPoint(new LoginUrlAuthenticationEntryPoint("/login"));
        return entryPoint;
    }

    @Override
    public void configure(WebSecurity web) throws Exception {
        // 정적 파일만 필터 체인에서 제외한다. (/api/** 는 인증·인가 대상)
        web.ignoring().antMatchers("/lib/**");
    }

    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http
                // CSRF 토큰을 XSRF-TOKEN 쿠키로 내려준다.
                // axios 는 이 쿠키 값을 X-XSRF-TOKEN 헤더에 자동으로 실어 보내고, 로그인 폼은 th:action 이 hidden 필드를 넣어 준다.
                .csrf()
                    .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .and()
                .authorizeRequests()
                    .antMatchers("/pages", "/pages/**").hasRole("ADMIN")
                    .antMatchers(ADMIN_API).hasRole("ADMIN")
                    .antMatchers("/", "/error", "/login", "/join", "/login/find_email", "/login/find_password"
                            , "/about", "/notice", "/notice_24/**"
                            , "/auth_polic", "/auth_polic/str", "/auth_polic/acc", "/auth_polic/ele", "/auth_polic/life"
                            , "/faq", "/faq/policy", "/faq/common", "/faq/buying", "/faq/selling"
                            , "/search", "/product/**"
                            , "/social/trending", "/social/tags/**", "/social/popular", "/social/following/empty"
                            , "/social/profile/**", "/social/following"
                    ).permitAll()   // 모두 접근 가능
                    .antMatchers(HttpMethod.GET, PUBLIC_GET_API).permitAll()
                    .antMatchers(HttpMethod.POST, PUBLIC_POST_API).permitAll()
                    .anyRequest().authenticated()   // 나머지 요청은 로그인이 필요하다 (본인 확인은 @PreAuthorize)
                .and()
                .exceptionHandling()
                    .authenticationEntryPoint(authenticationEntryPoint())
                .and()
                .formLogin()
                    .loginPage("/login") // 로그인 페이지 링크
                    .loginProcessingUrl("/login_proc")  // 로그인 action url
                    .usernameParameter("email")
                    .passwordParameter("userpw")
                    .successHandler(new LoginSuccessHandler())
                    .failureHandler(new LoginfailureHandler())
                    .permitAll()
                    .and()
                .logout()
                    // 화면의 로그아웃이 링크(GET)라서 GET 요청도 로그아웃으로 받는다
                    .logoutRequestMatcher(new AntPathRequestMatcher("/logout"))
                    .logoutSuccessUrl("/login") // 로그아웃 성공시 리다이렉트 주소
                    .permitAll()
                .invalidateHttpSession(true); // 세션 날리기
    }
}
