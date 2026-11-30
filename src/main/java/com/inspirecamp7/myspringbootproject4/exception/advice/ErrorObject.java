package com.inspirecamp7.myspringbootproject4.exception.advice;

import lombok.Data;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

//Response Error 정보를 JSON 형태로 전달하기 위한 객체. 에러검색대
@Data
public class ErrorObject {

    private Integer statusCode;
    private String message;
    private String timestamp;

    public String getTimestamp() {
        LocalDateTime ldt = LocalDateTime.now();
        return DateTimeFormatter.ofPattern(
                "yyyy-MM-dd HH:mm:ss E a",
                Locale.KOREA).format(ldt);
    }
}
