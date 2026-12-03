package com.inspirecamp7.myspringbootproject4.controller;

import com.inspirecamp7.myspringbootproject4.entity.UserEntity;
import com.inspirecamp7.myspringbootproject4.exception.BusinessException;
import com.inspirecamp7.myspringbootproject4.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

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
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public List<UserEntity> getUsers() {
//        List<UserEntity> userEntityList = userRepository.findAll();
//        return userEntityList;
        return userRepository.findAll();
    }
    
    //Id(PK)로 User 목록 조회
    @GetMapping ("/{id}") //id가 들어오게 할것임. 동적변수라는 말을 중괄호로 표현
    @PreAuthorize("hasAuthority('ROLE_USER')")
    public UserEntity getUserById(@PathVariable Long id) {
        //Long 인 이유. 우리는 편의상 String이지만 알아서 Long타입으로 숫자로 자동변환해 인식함
        Optional<UserEntity> optionalUser = userRepository.findById(id);
        //옵셔널 유저가 있으면 그걸, 없으면 다른걸 표시함
        // X extends Throwable
        UserEntity user = getUserEntity(optionalUser);
        return user;

        // 이런방법도 있음
        //return userRepository.findById(id)
        //        .orElseThrow(() -> new BusinessException("유저를 찾을 수 없습니다.", HttpStatus.NOT_FOUND));
    }

    private static UserEntity getUserEntity(Optional<UserEntity> optionalUser) {
        return optionalUser.orElseThrow(
                () -> new BusinessException("유저를 찾을 수 없습니다.", HttpStatus.NOT_FOUND));
    }

    @GetMapping("/{email}/")
    public UserEntity getUserByEmail(@PathVariable String email){
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new BusinessException("유저를 찾을 수 없습니다", HttpStatus.NOT_FOUND));
    }

    //수정
    @PatchMapping("/{email}/")
    public UserEntity updateUser(@PathVariable String email,@RequestBody UserEntity userDetail){
        UserEntity userByEmail = getUserEntity(userRepository.findByEmail(email));
        //setter method 호출
        userByEmail.setName(userDetail.getName());
        return userRepository.save(userByEmail);
    }

    //삭제
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Long id) {
        UserEntity user = getUserEntity(userRepository.findById(id));
        userRepository.delete(user);
        //userRepository.deleteById(Id);

        //return ResponseEntity.ok(user);
        return ResponseEntity.ok("Id = " + id + " User가 삭제 되었습니다.");
    }

    //인증없이 접근 가능한 메서드
    @GetMapping("/welcome")
    public String welcome() {
        return "Welcome this endpoint is not secure";
    }

}