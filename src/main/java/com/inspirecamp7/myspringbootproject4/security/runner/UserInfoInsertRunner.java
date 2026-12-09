package com.inspirecamp7.myspringbootproject4.security.runner;

import com.inspirecamp7.myspringbootproject4.security.models.UserInfo;
import com.inspirecamp7.myspringbootproject4.security.models.UserInfoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Order(1)
@Component
@RequiredArgsConstructor
public class UserInfoInsertRunner implements ApplicationRunner {
    private final UserInfoRepository userInfoRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        if (userInfoRepository.count() > 0) return;   // 이미 있으면 건너뛴다

        UserInfo admin = new UserInfo();
        admin.setName("adminboot");
        admin.setEmail("admin@aa.com");
        admin.setPassword(passwordEncoder.encode("pwd1"));   // 반드시 암호화
        admin.setRoles("ROLE_ADMIN,ROLE_USER");
        // userboot / user@aa.com / pwd2 / ROLE_USER 도 같은 방식으로 생성

        UserInfo user = UserInfo.builder()
                .name("userboot")
                .email("user@aa.com")
                .password(passwordEncoder.encode("pwd2"))
                .roles("ROLE_USER")
                .build();

        userInfoRepository.saveAll(List.of(admin, user));
    }
}