package com.project.kream.Config;

import com.project.kream.Model.Header;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import javax.persistence.EntityNotFoundException;
import java.util.NoSuchElementException;

/**
 * REST API 예외를 한곳에서 상태 코드로 바꾼다.
 * (인증·인가 예외는 여기서 잡지 않고 Spring Security 가 401/403 으로 처리한다)
 */
@Slf4j
@RestControllerAdvice(annotations = org.springframework.web.bind.annotation.RestController.class)
public class GlobalExceptionHandler {

    /** 잘못된 요청 값 */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Header<Void>> badRequest(IllegalArgumentException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Header.ERROR(e.getMessage()));
    }

    /** 대상 데이터 없음 */
    @ExceptionHandler({EntityNotFoundException.class, NoSuchElementException.class})
    public ResponseEntity<Header<Void>> notFound(RuntimeException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Header.ERROR("데이터가 없습니다."));
    }
}
