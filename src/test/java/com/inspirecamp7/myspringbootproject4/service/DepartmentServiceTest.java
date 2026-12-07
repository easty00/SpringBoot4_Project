package com.inspirecamp7.myspringbootproject4.service;

import com.inspirecamp7.myspringbootproject4.controller.dto.DepartmentDTO;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForClassTypes.tuple;

/**
 * DepartmentService 통합 테스트
 * - test 프로파일(application-test.properties)의 H2 인메모리 DB 를 사용한다.
 * - @Transactional 로 각 테스트가 끝나면 롤백되므로 테스트끼리 데이터가 섞이지 않는다.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DepartmentServiceTest {

    @Autowired
    DepartmentService departmentService;

    @Autowired
    DepartmentRepository departmentRepository;

    @Autowired
    StudentRepository studentRepository;

    @Autowired
    StudentDetailRepository studentDetailRepository;

    @Autowired
    EntityManager em;

    Department cs;
    Department ee;

    @BeforeEach
    void setUp() {
        // DataInitRunner 가 넣어 둔 초기 데이터를 지운다 ( 테스트 종료 시 롤백되어 원래대로 복구된다 )
        // FK 순서 : student_details -> students -> departments
        studentDetailRepository.deleteAllInBatch();
        studentRepository.deleteAllInBatch();
        departmentRepository.deleteAllInBatch();

        cs = departmentRepository.save(Department.builder().name("Computer Science").code("CS").build());
        ee = departmentRepository.save(Department.builder().name("Electrical Engineering").code("EE").build());

        saveStudent("Alice", "CS001", cs, "010-1111-1111", "alice@test.com");
        saveStudent("Bob", "CS002", cs, "010-2222-2222", "bob@test.com");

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
                .phoneNumber(phone)
                .email(email)
                .student(student)
                .build();
        student.setStudentDetail(detail);
        return studentRepository.save(student);
    }

    // 영속성 컨텍스트를 비워서 이후 조회가 실제 DB 에서 일어나도록 한다
    private void flushAndClear() {
        em.flush();
        em.clear();
    }

    private DepartmentDTO.Request request(String name, String code) {
        return DepartmentDTO.Request.builder().name(name).code(code).build();
    }

    // =====================================================================
    @Nested
    @DisplayName("학과 목록 조회 getAllDepartments()")
    class GetAll {

        @Test
        @DisplayName("모든 학과를 id 순으로, 학생 수와 함께 조회한다")
        void getAllDepartments() {
            List<DepartmentDTO.SimpleResponse> result = departmentService.getAllDepartments();

            assertThat(result).hasSize(2);
            assertThat(result)
                    .extracting(DepartmentDTO.SimpleResponse::getCode,
                            DepartmentDTO.SimpleResponse::getStudentCount)
                    .containsExactly(
                            tuple("CS", 2L),
                            tuple("EE", 0L)); // 학생 없는 학과도 0 으로 조회
        }

        @Test
        @DisplayName("학과가 하나도 없으면 빈 목록을 반환한다")
        void getAllDepartments_empty() {
            studentDetailRepository.deleteAllInBatch();
            studentRepository.deleteAllInBatch();
            departmentRepository.deleteAllInBatch();

            assertThat(departmentService.getAllDepartments()).isEmpty();
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("학과 단건 조회")
    class GetOne {

        @Test
        @DisplayName("id 로 조회하면 소속 학생 목록까지 함께 반환한다")
        void getDepartmentById() {
            DepartmentDTO.Response response = departmentService.getDepartmentById(cs.getId());

            assertThat(response.getId()).isEqualTo(cs.getId());
            assertThat(response.getName()).isEqualTo("Computer Science");
            assertThat(response.getCode()).isEqualTo("CS");
            assertThat(response.getStudentCount()).isEqualTo(2L);
            assertThat(response.getStudents())
                    .extracting("studentNumber")
                    .containsExactlyInAnyOrder("CS001", "CS002");
        }

        @Test
        @DisplayName("학생이 없는 학과는 studentCount 0, 빈 학생 목록을 반환한다")
        void getDepartmentById_noStudents() {
            DepartmentDTO.Response response = departmentService.getDepartmentById(ee.getId());

            assertThat(response.getStudentCount()).isZero();
            assertThat(response.getStudents()).isEmpty();
        }

        @Test
        @DisplayName("존재하지 않는 id 로 조회하면 404 BusinessException")
        void getDepartmentById_notFound() {
            assertThatThrownBy(() -> departmentService.getDepartmentById(9999L))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Department not found with id: 9999")
                    .extracting("httpStatus").isEqualTo(HttpStatus.NOT_FOUND);
        }

        @Test
        @DisplayName("학과 코드로 조회한다")
        void getDepartmentByCode() {
            DepartmentDTO.Response response = departmentService.getDepartmentByCode("CS");

            assertThat(response.getId()).isEqualTo(cs.getId());
            assertThat(response.getStudents()).hasSize(2);
        }

        @Test
        @DisplayName("존재하지 않는 코드로 조회하면 404 BusinessException")
        void getDepartmentByCode_notFound() {
            assertThatThrownBy(() -> departmentService.getDepartmentByCode("XX"))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Department not found with code: XX")
                    .extracting("httpStatus").isEqualTo(HttpStatus.NOT_FOUND);
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("학과 등록 createDepartment()")
    class Create {

        @Test
        @DisplayName("새 학과를 등록하면 DB 에 저장된다")
        void createDepartment() {
            DepartmentDTO.Response response =
                    departmentService.createDepartment(request("Mechanical Engineering", "ME"));

            assertThat(response.getId()).isNotNull();
            assertThat(response.getName()).isEqualTo("Mechanical Engineering");
            assertThat(response.getCode()).isEqualTo("ME");
            assertThat(response.getStudentCount()).isZero();
            assertThat(response.getStudents()).isEmpty();

            flushAndClear();
            Department saved = departmentRepository.findByCode("ME").orElseThrow();
            assertThat(saved.getId()).isEqualTo(response.getId());
            assertThat(departmentRepository.count()).isEqualTo(3);
        }

        @Test
        @DisplayName("이미 사용 중인 코드면 409 DEPARTMENT_CODE_DUPLICATE")
        void createDepartment_duplicateCode() {
            assertThatThrownBy(() -> departmentService.createDepartment(request("New Name", "CS")))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Department already exists with code: CS")
                    .extracting("httpStatus").isEqualTo(HttpStatus.CONFLICT);

            assertThat(departmentRepository.count()).isEqualTo(2);
        }

        @Test
        @DisplayName("이미 사용 중인 이름이면 409 DEPARTMENT_NAME_DUPLICATE")
        void createDepartment_duplicateName() {
            assertThatThrownBy(() -> departmentService.createDepartment(request("Computer Science", "NEW")))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Department already exists with name: Computer Science")
                    .extracting("httpStatus").isEqualTo(HttpStatus.CONFLICT);
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("학과 수정 updateDepartment()")
    class Update {

        @Test
        @DisplayName("이름과 코드를 수정한다")
        void updateDepartment() {
            DepartmentDTO.Response response =
                    departmentService.updateDepartment(ee.getId(), request("Electronics", "EL"));

            assertThat(response.getName()).isEqualTo("Electronics");
            assertThat(response.getCode()).isEqualTo("EL");

            flushAndClear();
            Department updated = departmentRepository.findById(ee.getId()).orElseThrow();
            assertThat(updated.getName()).isEqualTo("Electronics");
            assertThat(updated.getCode()).isEqualTo("EL");
        }

        @Test
        @DisplayName("자기 자신의 이름/코드를 그대로 보내면 중복으로 보지 않는다")
        void updateDepartment_sameValues() {
            DepartmentDTO.Response response =
                    departmentService.updateDepartment(cs.getId(), request("Computer Science", "CS"));

            assertThat(response.getCode()).isEqualTo("CS");
            assertThat(response.getStudentCount()).isEqualTo(2L);
        }

        @Test
        @DisplayName("존재하지 않는 학과를 수정하면 404 BusinessException")
        void updateDepartment_notFound() {
            assertThatThrownBy(() -> departmentService.updateDepartment(9999L, request("X", "X")))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Department not found with id: 9999")
                    .extracting("httpStatus").isEqualTo(HttpStatus.NOT_FOUND);
        }

        @Test
        @DisplayName("다른 학과가 쓰는 코드로 바꾸면 409 DEPARTMENT_CODE_DUPLICATE")
        void updateDepartment_duplicateCode() {
            assertThatThrownBy(() -> departmentService.updateDepartment(ee.getId(),
                    request("Electrical Engineering", "CS")))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Department already exists with code: CS");
        }

        @Test
        @DisplayName("다른 학과가 쓰는 이름으로 바꾸면 409 DEPARTMENT_NAME_DUPLICATE")
        void updateDepartment_duplicateName() {
            assertThatThrownBy(() -> departmentService.updateDepartment(ee.getId(),
                    request("Computer Science", "EE")))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Department already exists with name: Computer Science");
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("학과 삭제 deleteDepartment()")
    class Delete {

        @Test
        @DisplayName("학생이 없는 학과는 삭제된다")
        void deleteDepartment() {
            departmentService.deleteDepartment(ee.getId());
            flushAndClear();

            assertThat(departmentRepository.existsById(ee.getId())).isFalse();
        }

        @Test
        @DisplayName("존재하지 않는 학과를 삭제하면 404 BusinessException")
        void deleteDepartment_notFound() {
            assertThatThrownBy(() -> departmentService.deleteDepartment(9999L))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Department not found with id: 9999")
                    .extracting("httpStatus").isEqualTo(HttpStatus.NOT_FOUND);
        }

        @Test
        @DisplayName("학생이 있는 학과를 삭제하면 409 DEPARTMENT_HAS_STUDENTS, 학과는 그대로 남는다")
        void deleteDepartment_hasStudents() {
            assertThatThrownBy(() -> departmentService.deleteDepartment(cs.getId()))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Cannot delete department with id: " + cs.getId() + ". It has 2 students")
                    .extracting("httpStatus").isEqualTo(HttpStatus.CONFLICT);

            assertThat(departmentRepository.existsById(cs.getId())).isTrue();
        }
    }
}