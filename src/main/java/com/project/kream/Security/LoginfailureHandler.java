package com.project.kream.Security;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

public class LoginfailureHandler implements AuthenticationFailureHandler {
    /**
     * 로그인 화면으로 되돌려 보낸다.
     * 가입 여부가 드러나지 않도록 실패 원인(없는 계정 / 틀린 비밀번호)은 구분해서 알려 주지 않는다.
     */
    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception) throws IOException {
        response.sendRedirect("/login?error");
    }
}
