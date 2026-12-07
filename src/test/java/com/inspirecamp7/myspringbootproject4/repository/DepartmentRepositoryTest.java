package com.inspirecamp7.myspringbootproject4.repository;

import com.inspirecamp7.myspringbootproject4.entity.Department;
import com.inspirecamp7.myspringbootproject4.entity.Student;
import com.inspirecamp7.myspringbootproject4.entity.StudentDetail;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class DepartmentRepositoryTest {

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Department createDepartment(String name, String code) {
        Department department = Department.builder()
                .name(name)
                .code(code)
                .build();
        return entityManager.persist(department);
    }

    private Student createStudentWithDetail(
            String name,
            String studentNumber,
            Department department,
            String address,
            String phoneNumber,
            String email,
            LocalDate dateOfBirth
    ) {
        Student student = Student.builder()
                .name(name)
                .studentNumber(studentNumber)
                //Student에 Deppartment 저장
                .department(department)
                .build();

        StudentDetail detail = StudentDetail.builder()
                .address(address)
                .phoneNumber(phoneNumber)
                .email(email)
                .dateOfBirth(dateOfBirth)
                //StudentDetail에 Student 저장
                .student(student)
                .build();

        //Student 에 StudentDetail 저장
        student.setStudentDetail(detail);
        //Department에 Student 저장
        department.getStudents().add(student);

        return entityManager.persist(student);
    }

    @Test
    @DisplayName("학과 코드로 학과를 단건 조회한다")
    void findByCode_success() {
        // given
        Department saved = createDepartment("컴퓨터공학과", "CS");
        entityManager.flush();
        entityManager.clear();

        // when
        Optional<Department> result = departmentRepository.findByCode("CS");

        // then
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(saved.getId());
        assertThat(result.get().getName()).isEqualTo("컴퓨터공학과");
        assertThat(result.get().getCode()).isEqualTo("CS");
    }

    @Test
    @DisplayName("존재하지 않는 학과 코드로 조회하면 빈 Optional을 반환한다")
    void findByCode_notFound() {
        // when
        Optional<Department> result = departmentRepository.findByCode("UNKNOWN");

        // then
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("findAll() 조회 시 소속 학생 컬렉션 접근에 따른 지연 로딩 동작을 확인한다 (findAllSummaries 비교용)")
    void findAll_lazyLoadingComparison() {
        // given
        Department cs = createDepartment("컴퓨터공학과", "CS");
        Department math = createDepartment("수학과", "MATH");

        createStudentWithDetail(
                "홍길동", "20260001", cs,
                "서울시 강동구", "010-1111-2222", "hong@example.com", LocalDate.of(2004, 3, 15)
        );
        createStudentWithDetail(
                "김영희", "20260002", math,
                "서울시 송파구", "010-3333-4444", "kim@example.com", LocalDate.of(2004, 7, 20)
        );

        entityManager.flush();
        entityManager.clear();

        // when
        List<Department> departments = departmentRepository.findAll();

        // 영속성 컨텍스트가 열려 있는 상태에서 students에 접근하면 학과 수만큼 추가 SELECT가 발생할 수 있음
        long csStudentCount = departments.stream()
                .filter(d -> d.getCode().equals("CS"))
                .findFirst()
                .map(d -> (long) d.getStudents().size())
                .orElse(0L);

        long mathStudentCount = departments.stream()
                .filter(d -> d.getCode().equals("MATH"))
                .findFirst()
                .map(d -> (long) d.getStudents().size())
                .orElse(0L);

        // then
        assertThat(departments).hasSize(2);
        assertThat(csStudentCount).isEqualTo(1L);
        assertThat(mathStudentCount).isEqualTo(1L);
    }

    @Test
    @DisplayName("학과 목록과 소속 학생 수를 함께 조회한다 (학생이 없는 학과는 0명)")
    void findAllSummaries_includesZeroStudentCount() {
        // given
        Department cs = createDepartment("컴퓨터공학과", "CS");
        Department ee = createDepartment("전자공학과", "EE");
        Department math = createDepartment("수학과", "MATH");

        createStudentWithDetail(
                "홍길동", "20260001", cs,
                "서울시 강동구", "010-1111-2222", "hong@example.com", LocalDate.of(2004, 3, 15)
        );
        createStudentWithDetail(
                "김영희", "20260002", cs,
                "서울시 송파구", "010-3333-4444", "kim@example.com", LocalDate.of(2004, 7, 20)
        );
        createStudentWithDetail(
                "이철수", "20260003", ee,
                "서울시 강남구", "010-5555-6666", "lee@example.com", LocalDate.of(2003, 11, 5)
        );

        entityManager.flush();
        entityManager.clear();

        // when
        List<DepartmentSummary> summaries = departmentRepository.findAllSummaries();

        // then
        assertThat(summaries).hasSize(3);
        assertThat(summaries)
                .extracting(DepartmentSummary::getId)
                .containsExactly(cs.getId(), ee.getId(), math.getId());

        assertThat(summaries)
                .extracting(DepartmentSummary::getCode, DepartmentSummary::getName, DepartmentSummary::getStudentCount)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("CS", "컴퓨터공학과", 2L),
                        org.assertj.core.groups.Tuple.tuple("EE", "전자공학과", 1L),
                        org.assertj.core.groups.Tuple.tuple("MATH", "수학과", 0L)
                );
    }

    @Test
    @DisplayName("학과 ID로 조회 시 소속 학생과 학생 상세정보(StudentDetail)를 함께 페치 조인한다")
    void findByIdWithStudents_fetchesStudentsAndDetails() {
        // given
        Department cs = createDepartment("컴퓨터공학과", "CS");
        createStudentWithDetail(
                "홍길동", "20260001", cs,
                "서울시 강동구", "010-1111-2222", "hong@example.com", LocalDate.of(2004, 3, 15)
        );
        createStudentWithDetail(
                "김영희", "20260002", cs,
                "서울시 송파구", "010-3333-4444", "kim@example.com", LocalDate.of(2004, 7, 20)
        );

        entityManager.flush();
        entityManager.clear();

        // when
        Optional<Department> result = departmentRepository.findByIdWithStudents(cs.getId());

        // then
        assertThat(result).isPresent();
        Department found = result.get();
        assertThat(found.getStudents()).hasSize(2);
        assertThat(found.getStudents())
                .extracting(Student::getName, s -> s.getStudentDetail().getPhoneNumber(),
                        s -> s.getStudentDetail().getEmail())
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple("홍길동", "010-1111-2222", "hong@example.com"),
                        org.assertj.core.groups.Tuple.tuple("김영희", "010-3333-4444", "kim@example.com")
                );
    }

    @Test
    @DisplayName("학과 코드로 조회 시 소속 학생과 학생 상세정보(StudentDetail)를 함께 페치 조인한다")
    void findByCodeWithStudents_fetchesStudentsAndDetails() {
        // given
        Department ee = createDepartment("전자공학과", "EE");
        createStudentWithDetail(
                "박민수", "20260004", ee,
                "경기도 하남시", "010-7777-8888", "park@example.com", LocalDate.of(2005, 1, 10)
        );

        entityManager.flush();
        entityManager.clear();

        // when
        Optional<Department> result = departmentRepository.findByCodeWithStudents("EE");

        // then
        assertThat(result).isPresent();
        Department found = result.get();
        assertThat(found.getCode()).isEqualTo("EE");
        assertThat(found.getStudents()).hasSize(1);
        assertThat(found.getStudents().get(0).getStudentDetail().getAddress()).isEqualTo("경기도 하남시");
    }

    @Test
    @DisplayName("학과 코드 및 학과명 존재 여부를 확인한다")
    void existsByCodeAndExistsByName() {
        // given
        createDepartment("소프트웨어학과", "SW");
        entityManager.flush();
        entityManager.clear();

        // when & then
        assertThat(departmentRepository.existsByCode("SW")).isTrue();
        assertThat(departmentRepository.existsByCode("AI")).isFalse();

        assertThat(departmentRepository.existsByName("소프트웨어학과")).isTrue();
        assertThat(departmentRepository.existsByName("인공지능학과")).isFalse();
    }
}