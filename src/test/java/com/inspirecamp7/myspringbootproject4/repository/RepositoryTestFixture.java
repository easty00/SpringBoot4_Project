package com.inspirecamp7.myspringbootproject4.repository;

import com.inspirecamp7.myspringbootproject4.entity.Department;
import com.inspirecamp7.myspringbootproject4.entity.Student;
import com.inspirecamp7.myspringbootproject4.entity.StudentDetail;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Repository 테스트 공통 데이터
 *
 *   학과 | 학생 ( 학번 )                                  | 학생 수
 *   ---- | --------------------------------------------- | -------
 *   CS   | Alice(CS001), Bob(CS002), Alicia(CS003, 상세정보 없음) | 3
 *   EE   | Charlie(EE001), ALI Kim(EE002)                | 2
 *   ME   | -                                             | 0
 *
 *   이름에 "ali" 가 들어간 학생 ( 대소문자 무시 ) : Alice, Alicia, ALI Kim → 3명
 */
abstract class RepositoryTestFixture {

    @Autowired
    protected DepartmentRepository departmentRepository;

    @Autowired
    protected StudentRepository studentRepository;

    @Autowired
    protected EntityManager em;

    protected Department cs, ee, me;
    protected Student alice, bob, alicia, charlie, aliKim;

    @BeforeEach
    void setUpFixture() {
        cs = departmentRepository.save(Department.builder().name("Computer Science").code("CS").build());
        ee = departmentRepository.save(Department.builder().name("Electrical Engineering").code("EE").build());
        me = departmentRepository.save(Department.builder().name("Mechanical Engineering").code("ME").build());

        alice   = saveStudent("Alice",   "CS001", cs, "010-0000-0001", "alice@test.com");
        bob     = saveStudent("Bob",     "CS002", cs, "010-0000-0002", "bob@test.com");
        alicia  = saveStudent("Alicia",  "CS003", cs, null, null);           // 상세정보 없음
        charlie = saveStudent("Charlie", "EE001", ee, "010-0000-0004", "charlie@test.com");
        aliKim  = saveStudent("ALI Kim", "EE002", ee, "010-0000-0005", "alikim@test.com");

        flushAndClear();
    }

    /** phone 이 null 이면 상세정보 없이 저장한다 */
    protected Student saveStudent(String name, String number, Department dept, String phone, String email) {
        Student student = Student.builder()
                .name(name)
                .studentNumber(number)
                .department(dept)
                .build();
        if (phone != null) {
            StudentDetail detail = StudentDetail.builder()
                    .phoneNumber(phone)
                    .email(email)
                    .student(student)
                    .build();
            student.setStudentDetail(detail);
        }
        return studentRepository.save(student);
    }

    /**
     * INSERT 를 DB 에 반영(flush)하고 영속성 컨텍스트(1차 캐시)를 비운다(clear).
     * 이렇게 해야 이후 조회 메서드가 캐시가 아닌 실제 SQL 로 DB 에서 데이터를 읽는다.
     */
    protected void flushAndClear() {
        em.flush();
        em.clear();
    }
}