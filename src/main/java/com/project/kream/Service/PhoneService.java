package com.project.kream.Service;

import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import net.nurigo.java_sdk.api.Message;
import net.nurigo.java_sdk.exceptions.CoolsmsException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Random;

@Slf4j
@Service
@RequiredArgsConstructor
public class PhoneService {

    @Value("${sms.api-key}")
    private String apiKey;

    @Value("${sms.api-secret}")
    private String apiSecret;

    @Value("${sms.from}")
    private String from;

    public void sendSms(String phoneNum){

        Random rand  = new Random();
        String numStr = "";
        for(int i=0; i<4; i++) {
            String ran = Integer.toString(rand.nextInt(10));
            numStr+=ran;
        }
        certifiedPhoneNumber(phoneNum, numStr);
    }

    public void certifiedPhoneNumber(String phoneNumber, String cerNum) {
        Message coolsms = new Message(apiKey, apiSecret);

        HashMap<String, String> params = new HashMap<String, String>();
        params.put("to", phoneNumber);
        params.put("from", from);
        params.put("type", "SMS");
        params.put("text", "KREAM 사이트를 이용하세요. https://kream.co.kr/");
        params.put("app_version", "test app 1.2");
        try {
            coolsms.send(params);
        } catch (CoolsmsException e) {
            log.warn("SMS 발송 실패 (code={}): {}", e.getCode(), e.getMessage());
        }
    }
}
