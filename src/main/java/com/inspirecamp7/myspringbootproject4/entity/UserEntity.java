package com.inspirecamp7.myspringbootproject4.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.DynamicUpdate;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter @Setter
@DynamicUpdate
public class UserEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable= false)
    @NotEmpty(message="Name(이름)은 필수 입력 항목입니다")    // 이런 문구 직접 여기에 쓰는건 별로 바람직하지 않음.수업이니까 허용
    private String name;

    @Column(unique = true, nullable= false)
    @NotBlank(message = "Email 주소는 필수 입력 항목입니다.")
    @Email
    private String email;

    @Column(nullable = false, updatable = false)
    @CreationTimestamp
    private LocalDateTime creatAt;

}
