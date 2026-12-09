package com.inspirecamp7.myspringbootproject4.security.annotation;

import org.springframework.security.core.annotation.AuthenticationPrincipal;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.PARAMETER)          // 메서드 파라미터에만 붙일 수 있다
@Retention(RetentionPolicy.RUNTIME)     // 실행 시점까지 남아 있어야 스프링이 읽는다
@AuthenticationPrincipal(expression = "#this == 'anonymousUser' ? null : userInfo")
public @interface CurrentUser {
}