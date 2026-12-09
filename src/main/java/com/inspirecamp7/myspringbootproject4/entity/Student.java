package com.inspirecamp7.myspringbootproject4.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.inspirecamp7.myspringbootproject4.security.models.UserInfo;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "students")
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "student_id")
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(unique = true, nullable = false)
    private String studentNumber;

    @OneToOne(fetch = FetchType.LAZY,
            mappedBy = "student",
            cascade = CascadeType.ALL)
    private StudentDetail studentDetail;

    //N:1 Student와 Department 관계에서 N쪽에 해당하는 Student가 FK를 가진다. (Owner임)
    //FK에 해당하는 필드 선언.(이전 1:1 관계에서의 StudentDetail이 했던것)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_info_id")
    private UserInfo userInfo;
}