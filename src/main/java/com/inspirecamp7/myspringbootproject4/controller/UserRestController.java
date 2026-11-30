package com.inspirecamp7.myspringbootproject4.controller;

import com.inspirecamp7.myspringbootproject4.entity.UserEntity;
import com.inspirecamp7.myspringbootproject4.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserRestController {
    private final UserRepository userRepository;

    //Constructor Injection
//    public UserRestController(UserRepository userRepository) {
//        System.out.println("UserRepository 구현클래스명 = " + userRepository.getClass().getName());
//        this.userRepository = userRepository;
//    }

    // 유저 등록
    @PostMapping
    public UserEntity create(@RequestBody UserEntity user) {
        return userRepository.save(user);
    }

    // 유저 목록 조회
    @GetMapping
    public List<UserEntity> getUsers() {
//        List<UserEntity> userEntityList = userRepository.findAll();
//        return userEntityList;
        return userRepository.findAll();
    }

}