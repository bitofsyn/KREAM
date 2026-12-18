package com.project.kream.Service;

import com.project.kream.Model.Entity.Customer;
import com.project.kream.Repository.CustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MailServiceTest {
    JavaMailSender mailSender = mock(JavaMailSender.class);
    CustomerRepository customerRepository = mock(CustomerRepository.class);
    PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    MailService mailService;

    @BeforeEach
    void setUp() {
        mailService = new MailService(mailSender, customerRepository, passwordEncoder);
    }

    @Test
    void 임시_비밀번호는_10자이고_허용된_문자로만_만들어진다() {
        for (int i = 0; i < 200; i++) {
            assertThat(mailService.getTempPassword()).matches("[0-9A-Z!@#$%^&*]{10}");
        }
    }

    @Test
    void 임시_비밀번호는_매번_달라진다() {
        Set<String> passwords = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            passwords.add(mailService.getTempPassword());
        }
        assertThat(passwords).hasSize(200);
    }

    @Test
    void 메일로_보낸_임시_비밀번호가_암호화되어_회원에게_저장된다() {
        Customer customer = Customer.builder().email("me@kream.test").userpw("old-hash").build();

        mailService.sendTempPassword(customer);

        ArgumentCaptor<SimpleMailMessage> sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(sent.capture());
        assertThat(sent.getValue().getTo()).containsExactly("me@kream.test");

        String mailedPassword = sent.getValue().getText().replaceAll("(?s).*임시 비밀번호는\\n(\\S+) 입니다.*", "$1");
        assertThat(mailedPassword).hasSize(10);
        assertThat(customer.getUserpw()).isNotEqualTo(mailedPassword);
        assertThat(passwordEncoder.matches(mailedPassword, customer.getUserpw())).isTrue();
        verify(customerRepository).save(customer);
    }

    @Test
    void 메일_발송이_실패하면_예외가_전달된다() {
        doThrow(new MailSendException("smtp down")).when(mailSender).send(any(SimpleMailMessage.class));
        Customer customer = Customer.builder().email("me@kream.test").userpw("old-hash").build();

        assertThatThrownBy(() -> mailService.sendTempPassword(customer)).isInstanceOf(MailSendException.class);
    }
}
