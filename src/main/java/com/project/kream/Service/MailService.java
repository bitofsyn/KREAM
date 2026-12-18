package com.project.kream.Service;

import java.security.SecureRandom;
import com.project.kream.Model.Entity.Customer;
import com.project.kream.Model.Entity.Mail;
import com.project.kream.Repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
@RequiredArgsConstructor
public class MailService {

    private static final String TEMP_PASSWORD_CHARS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ!@#$%^&*";
    private static final int TEMP_PASSWORD_LENGTH = 10;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final JavaMailSender mailSender;
    private final CustomerRepository customerRepository;
    private static final String FROM_ADDRESS = "kream@kream.com";
    private final PasswordEncoder passwordEncoder;

    public void sendMail(Mail mail) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(mail.getAddress());
        message.setFrom(MailService.FROM_ADDRESS);
        message.setSubject(mail.getTitle());
        message.setText(mail.getMessage());

        mailSender.send(message);
    }

    /** 임시 비밀번호를 발급해 저장하고 메일로 안내한다. 메일 발송이 실패하면 비밀번호 변경도 롤백된다. */
    @Transactional
    public void sendTempPassword(Customer customer){
        String password = getTempPassword();
        customer.setUserpw(passwordEncoder.encode(password));
        customerRepository.save(customer);

        Mail mail = new Mail();
        mail.setAddress(customer.getEmail());
        mail.setTitle("[KREAM] 임시비밀번호 발송 안내 이메일 입니다.");
        mail.setMessage("안녕하세요.\n임시비밀번호 안내 관련 이메일 입니다.\n\n" + "[ " + customer.getEmail() + " ] 님의 임시 비밀번호는\n"
                + password + " 입니다." + "\n");
        sendMail(mail);
    }

    public String getTempPassword(){
        // 예측할 수 없도록 암호학적으로 안전한 난수를 쓴다
        StringBuilder password = new StringBuilder(TEMP_PASSWORD_LENGTH);
        for (int i = 0; i < TEMP_PASSWORD_LENGTH; i++) {
            password.append(TEMP_PASSWORD_CHARS.charAt(RANDOM.nextInt(TEMP_PASSWORD_CHARS.length())));
        }
        return password.toString();
    }
}
