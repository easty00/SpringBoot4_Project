package com.inspirecamp7.myspringbootproject4.service;

import com.inspirecamp7.myspringbootproject4.controller.dto.StudentDTO;
import com.inspirecamp7.myspringbootproject4.entity.Department;
import com.inspirecamp7.myspringbootproject4.entity.Student;
import com.inspirecamp7.myspringbootproject4.entity.StudentDetail;
import com.inspirecamp7.myspringbootproject4.exception.BusinessException;
import com.inspirecamp7.myspringbootproject4.repository.DepartmentRepository;
import com.inspirecamp7.myspringbootproject4.repository.StudentDetailRepository;
import com.inspirecamp7.myspringbootproject4.repository.StudentRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * StudentService 통합 테스트
 * - test 프로파일(application-test.properties)의 H2 인메모리 DB 를 사용한다.
 * - @Transactional 로 각 테스트가 끝나면 롤백되므로 테스트끼리 데이터가 섞이지 않는다.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class StudentServiceTest {

    @Autowired
    StudentService studentService;

    @Autowired
    StudentRepository studentRepository;

    @Autowired
    StudentDetailRepository studentDetailRepository;

    @Autowired
    DepartmentRepository departmentRepository;

    @Autowired
    EntityManager em;

    Department cs;
    Department ee;
    Student alice;      // 상세정보 있음 (CS)
    Student bob;        // 상세정보 있음 (CS)
    Student charlie;    // 상세정보 없음 (EE)

    @BeforeEach
    void setUp() {
        // DataInitRunner 가 넣어 둔 초기 데이터를 지운다 ( 테스트 종료 시 롤백되어 원래대로 복구된다 )
        // FK 순서 : student_details -> students -> departments
        studentDetailRepository.deleteAllInBatch();
        studentRepository.deleteAllInBatch();
        departmentRepository.deleteAllInBatch();

        cs = departmentRepository.save(Department.builder().name("Computer Science").code("CS").build());
        ee = departmentRepository.save(Department.builder().name("Electrical Engineering").code("EE").build());

        alice = saveStudent("Alice", "CS001", cs, "010-1111-1111", "alice@test.com");
        bob = saveStudent("Bob", "CS002", cs, "010-2222-2222", "bob@test.com");
        charlie = studentRepository.save(Student.builder()
                .name("Charlie").studentNumber("EE001").department(ee).build());

        flushAndClear();
    }

    // ===== Helper =====
    private Student saveStudent(String name, String number, Department dept, String phone, String email) {
        Student student = Student.builder()
                .name(name)
                .studentNumber(number)
                .department(dept)
                .build();
        StudentDetail detail = StudentDetail.builder()
                .address("Seoul")
                .phoneNumber(phone)
                .email(email)
                .dateOfBirth(LocalDate.of(2000, 1, 1))
                .student(student)
                .build();
        student.setStudentDetail(detail);
        return studentRepository.save(student);
    }

    private void flushAndClear() {
        em.flush();
        em.clear();
    }

    private StudentDTO.StudentDetailDTO detail(String phone, String email) {
        return StudentDTO.StudentDetailDTO.builder()
                .address("Busan")
                .phoneNumber(phone)
                .email(email)
                .dateOfBirth(LocalDate.of(2001, 5, 5))
                .build();
    }

    private StudentDTO.Request request(String name, String number, Long deptId, StudentDTO.StudentDetailDTO detail) {
        return StudentDTO.Request.builder()
                .name(name)
                .studentNumber(number)
                .departmentId(deptId)
                .detailRequest(detail)
                .build();
    }

    // =====================================================================
    @Nested
    @DisplayName("학생 조회")
    class Read {

        @Test
        @DisplayName("전체 학생을 학과/상세정보와 함께 조회한다 ( 상세정보 없는 학생 포함 )")
        void getAllStudents() {
            List<StudentDTO.Response> result = studentService.getAllStudents();

            assertThat(result).hasSize(3);
            assertThat(result).extracting(StudentDTO.Response::getStudentNumber)
                    .containsExactlyInAnyOrder("CS001", "CS002", "EE001");

            StudentDTO.Response c = result.stream()
                    .filter(r -> r.getStudentNumber().equals("EE001")).findFirst().orElseThrow();
            assertThat(c.getDetail()).isNull();
            assertThat(c.getDepartment().getCode()).isEqualTo("EE");
        }

        @Test
        @DisplayName("id 로 조회하면 학과와 상세정보가 응답에 담긴다")
        void getStudentById() {
            StudentDTO.Response response = studentService.getStudentById(alice.getId());

            assertThat(response.getName()).isEqualTo("Alice");
            assertThat(response.getStudentNumber()).isEqualTo("CS001");
            assertThat(response.getDepartment().getId()).isEqualTo(cs.getId());
            assertThat(response.getDepartment().getStudentCount()).isNull(); // 학생 응답 안의 학과는 학생 수를 담지 않는다
            assertThat(response.getDetail().getEmail()).isEqualTo("alice@test.com");
            assertThat(response.getDetail().getPhoneNumber()).isEqualTo("010-1111-1111");
        }

        @Test
        @DisplayName("존재하지 않는 id 로 조회하면 404 BusinessException")
        void getStudentById_notFound() {
            assertThatThrownBy(() -> studentService.getStudentById(9999L))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Student not found with id: 9999")
                    .extracting("httpStatus").isEqualTo(HttpStatus.NOT_FOUND);
        }

        @Test
        @DisplayName("학번으로 조회한다")
        void getStudentByStudentNumber() {
            StudentDTO.Response response = studentService.getStudentByStudentNumber("CS002");

            assertThat(response.getId()).isEqualTo(bob.getId());
            assertThat(response.getName()).isEqualTo("Bob");
        }

        @Test
        @DisplayName("존재하지 않는 학번으로 조회하면 404 BusinessException")
        void getStudentByStudentNumber_notFound() {
            assertThatThrownBy(() -> studentService.getStudentByStudentNumber("NONE"))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Student not found with student number: NONE");
        }

        @Test
        @DisplayName("학과 id 로 소속 학생 목록을 조회한다")
        void getStudentsByDepartmentId() {
            List<StudentDTO.Response> result = studentService.getStudentsByDepartmentId(cs.getId());

            assertThat(result).extracting(StudentDTO.Response::getStudentNumber)
                    .containsExactlyInAnyOrder("CS001", "CS002");
        }

        @Test
        @DisplayName("학생이 없는 학과는 빈 목록을 반환한다")
        void getStudentsByDepartmentId_empty() {
            Department empty = departmentRepository.save(
                    Department.builder().name("Empty").code("EM").build());

            assertThat(studentService.getStudentsByDepartmentId(empty.getId())).isEmpty();
        }

        @Test
        @DisplayName("존재하지 않는 학과 id 로 조회하면 404 BusinessException")
        void getStudentsByDepartmentId_notFound() {
            assertThatThrownBy(() -> studentService.getStudentsByDepartmentId(9999L))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Department not found with id: 9999");
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("학생 등록 createStudent()")
    class Create {

        @Test
        @DisplayName("상세정보와 함께 등록하면 Student, StudentDetail 이 모두 저장된다")
        void createStudent_withDetail() {
            StudentDTO.Response response = studentService.createStudent(
                    request("Diana", "EE002", ee.getId(), detail("010-4444-4444", "diana@test.com")), null);

            assertThat(response.getId()).isNotNull();
            assertThat(response.getDepartment().getCode()).isEqualTo("EE");
            assertThat(response.getDetail().getEmail()).isEqualTo("diana@test.com");

            flushAndClear();
            Student saved = studentRepository.findByIdWithAllDetails(response.getId()).orElseThrow();
            assertThat(saved.getDepartment().getId()).isEqualTo(ee.getId());
            assertThat(saved.getStudentDetail()).isNotNull();
            assertThat(saved.getStudentDetail().getPhoneNumber()).isEqualTo("010-4444-4444");
            assertThat(saved.getStudentDetail().getStudent().getId()).isEqualTo(saved.getId()); // FK 연결 확인
        }

        @Test
        @DisplayName("상세정보 없이 등록하면 StudentDetail 은 저장되지 않는다")
        void createStudent_withoutDetail() {
            long detailCountBefore = studentDetailRepository.count();

            StudentDTO.Response response = studentService.createStudent(
                    request("Edward", "EE003", ee.getId(), null), null);

            assertThat(response.getDetail()).isNull();
            flushAndClear();
            assertThat(studentDetailRepository.count()).isEqualTo(detailCountBefore);
            assertThat(studentRepository.existsByStudentNumber("EE003")).isTrue();
        }

        @Test
        @DisplayName("존재하지 않는 학과로 등록하면 404 BusinessException")
        void createStudent_departmentNotFound() {
            assertThatThrownBy(() -> studentService.createStudent(
                    request("X", "X001", 9999L, null), null))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Department not found with id: 9999")
                    .extracting("httpStatus").isEqualTo(HttpStatus.NOT_FOUND);
        }

        @Test
        @DisplayName("학번이 중복되면 409 STUDENT_NUMBER_DUPLICATE")
        void createStudent_duplicateStudentNumber() {
            assertThatThrownBy(() -> studentService.createStudent(
                    request("X", "CS001", cs.getId(), null), null))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Student already exists with student number: CS001")
                    .extracting("httpStatus").isEqualTo(HttpStatus.CONFLICT);
        }

        @Test
        @DisplayName("이메일이 중복되면 409 EMAIL_DUPLICATE")
        void createStudent_duplicateEmail() {
            assertThatThrownBy(() -> studentService.createStudent(
                    request("X", "CS009", cs.getId(), detail("010-9999-9999", "alice@test.com")), null))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Student detail already exists with email: alice@test.com");
        }

        @Test
        @DisplayName("전화번호가 중복되면 409 PHONE_NUMBER_DUPLICATE")
        void createStudent_duplicatePhone() {
            assertThatThrownBy(() -> studentService.createStudent(
                    request("X", "CS009", cs.getId(), detail("010-1111-1111", "new@test.com")), null))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Student detail already exists with phone number: 010-1111-1111");
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("학생 수정 updateStudent()")
    class Update {

        @Test
        @DisplayName("기본정보, 학과, 상세정보를 모두 수정한다")
        void updateStudent_all() {
            StudentDTO.Response response = studentService.updateStudent(alice.getId(),
                    request("Alice Kim", "EE100", ee.getId(), detail("010-7777-7777", "alice.kim@test.com")));

            assertThat(response.getName()).isEqualTo("Alice Kim");
            assertThat(response.getStudentNumber()).isEqualTo("EE100");
            assertThat(response.getDepartment().getCode()).isEqualTo("EE");
            assertThat(response.getDetail().getEmail()).isEqualTo("alice.kim@test.com");

            flushAndClear();
            Student updated = studentRepository.findByIdWithAllDetails(alice.getId()).orElseThrow();
            assertThat(updated.getDepartment().getId()).isEqualTo(ee.getId());
            assertThat(updated.getStudentDetail().getPhoneNumber()).isEqualTo("010-7777-7777");
            assertThat(updated.getStudentDetail().getAddress()).isEqualTo("Busan");
        }

        @Test
        @DisplayName("자기 자신의 학번/이메일/전화번호를 그대로 보내면 중복으로 보지 않는다")
        void updateStudent_sameValues() {
            StudentDTO.Response response = studentService.updateStudent(alice.getId(),
                    request("Alice", "CS001", cs.getId(), detail("010-1111-1111", "alice@test.com")));

            assertThat(response.getStudentNumber()).isEqualTo("CS001");
            assertThat(response.getDetail().getAddress()).isEqualTo("Busan");
        }

        @Test
        @DisplayName("상세정보가 없던 학생에게 상세정보를 추가하면 새 StudentDetail 이 저장된다")
        void updateStudent_addDetail() {
            long detailCountBefore = studentDetailRepository.count();

            studentService.updateStudent(charlie.getId(),
                    request("Charlie", "EE001", ee.getId(), detail("010-3333-3333", "charlie@test.com")));
            flushAndClear();

            assertThat(studentDetailRepository.count()).isEqualTo(detailCountBefore + 1);
            StudentDetail saved = studentDetailRepository.findByStudentId(charlie.getId()).orElseThrow();
            assertThat(saved.getEmail()).isEqualTo("charlie@test.com");
        }

        @Test
        @DisplayName("detailRequest 가 null 이면 기존 상세정보는 그대로 유지된다")
        void updateStudent_withoutDetailKeepsExisting() {
            studentService.updateStudent(bob.getId(), request("Bobby", "CS002", cs.getId(), null));
            flushAndClear();

            Student updated = studentRepository.findByIdWithAllDetails(bob.getId()).orElseThrow();
            assertThat(updated.getName()).isEqualTo("Bobby");
            assertThat(updated.getStudentDetail().getEmail()).isEqualTo("bob@test.com");
        }

        @Test
        @DisplayName("존재하지 않는 학생을 수정하면 404 BusinessException")
        void updateStudent_notFound() {
            assertThatThrownBy(() -> studentService.updateStudent(9999L,
                    request("X", "X", cs.getId(), null)))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Student not found with id: 9999");
        }

        @Test
        @DisplayName("존재하지 않는 학과로 변경하면 404 BusinessException")
        void updateStudent_departmentNotFound() {
            assertThatThrownBy(() -> studentService.updateStudent(alice.getId(),
                    request("Alice", "CS001", 9999L, null)))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Department not found with id: 9999");
        }

        @Test
        @DisplayName("다른 학생의 학번으로 변경하면 409 STUDENT_NUMBER_DUPLICATE")
        void updateStudent_duplicateStudentNumber() {
            assertThatThrownBy(() -> studentService.updateStudent(alice.getId(),
                    request("Alice", "CS002", cs.getId(), null)))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Student already exists with student number: CS002");
        }

        @Test
        @DisplayName("다른 학생의 이메일로 변경하면 409 EMAIL_DUPLICATE")
        void updateStudent_duplicateEmail() {
            assertThatThrownBy(() -> studentService.updateStudent(alice.getId(),
                    request("Alice", "CS001", cs.getId(), detail("010-1111-1111", "bob@test.com"))))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Student detail already exists with email: bob@test.com");
        }

        @Test
        @DisplayName("다른 학생의 전화번호로 변경하면 409 PHONE_NUMBER_DUPLICATE")
        void updateStudent_duplicatePhone() {
            assertThatThrownBy(() -> studentService.updateStudent(alice.getId(),
                    request("Alice", "CS001", cs.getId(), detail("010-2222-2222", "alice@test.com"))))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Student detail already exists with phone number: 010-2222-2222");
        }

        @Test
        @DisplayName("상세정보가 없던 학생이 중복 이메일로 추가하려 하면 409 ( null 상세정보 처리 확인 )")
        void updateStudent_addDetailWithDuplicateEmail() {
            assertThatThrownBy(() -> studentService.updateStudent(charlie.getId(),
                    request("Charlie", "EE001", ee.getId(), detail("010-3333-3333", "alice@test.com"))))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Student detail already exists with email: alice@test.com");
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("학생 삭제 deleteStudent()")
    class Delete {

        @Test
        @DisplayName("학생을 삭제하면 cascade 로 상세정보도 함께 삭제된다")
        void deleteStudent() {
            Long detailId = studentDetailRepository.findByStudentId(alice.getId()).orElseThrow().getId();

            studentService.deleteStudent(alice.getId());
            flushAndClear();

            assertThat(studentRepository.existsById(alice.getId())).isFalse();
            assertThat(studentDetailRepository.existsById(detailId)).isFalse();
            assertThat(departmentRepository.existsById(cs.getId())).isTrue(); // 학과는 영향 없음
        }

        @Test
        @DisplayName("존재하지 않는 학생을 삭제하면 404 BusinessException")
        void deleteStudent_notFound() {
            assertThatThrownBy(() -> studentService.deleteStudent(9999L))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Student not found with id: 9999")
                    .extracting("httpStatus").isEqualTo(HttpStatus.NOT_FOUND);
        }
    }
}