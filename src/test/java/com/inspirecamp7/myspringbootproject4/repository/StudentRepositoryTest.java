package com.inspirecamp7.myspringbootproject4.repository;

import com.inspirecamp7.myspringbootproject4.entity.Student;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * StudentRepository 테스트
 *  - @DataJpaTest : JPA 관련 빈만 띄우고 H2 를 사용, 각 테스트는 끝나면 롤백된다.
 *  - 테스트 데이터는 RepositoryTestFixture 의 표를 참고한다.
 *
 * [ Fetch Join 확인 방법 ]
 *  Hibernate.isInitialized(연관객체) 가 true 이면 조회할 때 함께 로딩된 것이다.
 *  false 이면 아직 프록시(가짜 객체) 상태라서, 접근하는 순간 SELECT 가 한 번 더 실행된다.
 */
@DataJpaTest
@ActiveProfiles("test")
class StudentRepositoryTest extends RepositoryTestFixture {

    private static final Sort BY_ID = Sort.by("id");

    // =====================================================================
    @Nested
    @DisplayName("목록 조회 findAllWithDetails()")
    class FindAll {

        @Test
        @DisplayName("List - 전체 학생을 상세정보/학과와 함께 조회한다 ( 상세정보 없는 학생 포함 )")
        void findAllWithDetails() {
            List<Student> result = studentRepository.findAllWithDetails();

            assertThat(result).hasSize(5);
            assertThat(result).allSatisfy(s ->
                    assertThat(Hibernate.isInitialized(s.getDepartment())).isTrue());   // 학과가 함께 로딩됨
            assertThat(result).extracting(Student::getStudentNumber).contains("CS003"); // 상세정보 없는 학생도 포함
        }

        @Test
        @DisplayName("Page - 2개씩 나누면 전체 5명, 3페이지")
        void findAllWithDetails_paged() {
            Page<Student> page = studentRepository.findAllWithDetails(PageRequest.of(0, 2, BY_ID));

            assertThat(page.getContent()).extracting(Student::getStudentNumber)
                    .containsExactly("CS001", "CS002");
            assertThat(page.getTotalElements()).isEqualTo(5);   // countQuery 를 생략해도 자동 생성된 count 쿼리가 동작
            assertThat(page.getTotalPages()).isEqualTo(3);
            assertThat(page.getContent().get(0).getStudentDetail().getEmail()).isEqualTo("alice@test.com");
            assertThat(Hibernate.isInitialized(page.getContent().get(0).getDepartment())).isTrue();
        }

        @Test
        @DisplayName("Page - 마지막 페이지에는 1명만 남는다")
        void findAllWithDetails_lastPage() {
            Page<Student> page = studentRepository.findAllWithDetails(PageRequest.of(2, 2, BY_ID));

            assertThat(page.getContent()).extracting(Student::getStudentNumber).containsExactly("EE002");
            assertThat(page.isLast()).isTrue();
        }

        @Test
        @DisplayName("Page - 이름 내림차순 정렬")
        void findAllWithDetails_sortByNameDesc() {
            Page<Student> page = studentRepository.findAllWithDetails(
                    PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "name")));

            assertThat(page.getContent()).extracting(Student::getName)
                    .containsExactly("Charlie", "Bob", "Alicia", "Alice", "ALI Kim");
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("단건 조회")
    class FindOne {

        @Test
        @DisplayName("findByIdWithStudentDetail - 상세정보만 함께 조회, 학과는 프록시 ( 지연로딩 )")
        void findByIdWithStudentDetail() {
            Student result = studentRepository.findByIdWithStudentDetail(alice.getId()).orElseThrow();

            assertThat(result.getStudentDetail().getPhoneNumber()).isEqualTo("010-0000-0001");
            // 이 쿼리는 학과를 Fetch Join 하지 않으므로 학과는 아직 로딩되지 않았다
            assertThat(Hibernate.isInitialized(result.getDepartment())).isFalse();
        }

        @Test
        @DisplayName("findByIdWithStudentDetail - 상세정보가 없는 학생도 조회된다 ( LEFT JOIN )")
        void findByIdWithStudentDetail_noDetail() {
            Student result = studentRepository.findByIdWithStudentDetail(alicia.getId()).orElseThrow();

            assertThat(result.getName()).isEqualTo("Alicia");
            assertThat(result.getStudentDetail()).isNull();
        }

        @Test
        @DisplayName("findByIdWithAllDetails - 상세정보와 학과를 모두 함께 조회한다")
        void findByIdWithAllDetails() {
            Student result = studentRepository.findByIdWithAllDetails(charlie.getId()).orElseThrow();

            assertThat(result.getStudentDetail().getEmail()).isEqualTo("charlie@test.com");
            assertThat(Hibernate.isInitialized(result.getDepartment())).isTrue();
            assertThat(result.getDepartment().getCode()).isEqualTo("EE");
        }

        @Test
        @DisplayName("findByIdWithAllDetails - 없는 id 면 Optional.empty")
        void findByIdWithAllDetails_notFound() {
            assertThat(studentRepository.findByIdWithAllDetails(9999L)).isEmpty();
        }

        @Test
        @DisplayName("findByStudentNumber - 학번으로 조회한다")
        void findByStudentNumber() {
            Student result = studentRepository.findByStudentNumber("CS002").orElseThrow();

            assertThat(result.getId()).isEqualTo(bob.getId());
            assertThat(result.getDepartment().getCode()).isEqualTo("CS");
        }

        @Test
        @DisplayName("findByStudentNumber - 없는 학번이면 Optional.empty ( 부분 일치는 안 된다 )")
        void findByStudentNumber_notFound() {
            assertThat(studentRepository.findByStudentNumber("CS")).isEmpty();
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("학과별 조회 findByDepartmentId()")
    class ByDepartment {

        @Test
        @DisplayName("List - 학과에 속한 학생만 조회한다")
        void findByDepartmentId() {
            List<Student> result = studentRepository.findByDepartmentId(cs.getId());

            assertThat(result).extracting(Student::getStudentNumber)
                    .containsExactlyInAnyOrder("CS001", "CS002", "CS003");
        }

        @Test
        @DisplayName("List - 학생이 없는 학과는 빈 목록")
        void findByDepartmentId_empty() {
            assertThat(studentRepository.findByDepartmentId(me.getId())).isEmpty();
        }

        @Test
        @DisplayName("Page - 직접 지정한 countQuery 로 학과의 학생 수만 센다")
        void findByDepartmentId_paged() {
            Page<Student> page = studentRepository.findByDepartmentId(cs.getId(), PageRequest.of(0, 2, BY_ID));

            assertThat(page.getContent()).extracting(Student::getStudentNumber)
                    .containsExactly("CS001", "CS002");
            assertThat(page.getTotalElements()).isEqualTo(3);   // 전체 학생 5명이 아니라 CS 학생 3명
            assertThat(page.getTotalPages()).isEqualTo(2);
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("검색 ( 페이징 )")
    class Search {

        @Test
        @DisplayName("이름 검색 - 부분 일치 + 대소문자 무시 ( \"ali\" → Alice, Alicia, ALI Kim )")
        void findByNameContainingIgnoreCase() {
            Page<Student> page = studentRepository.findByNameContainingIgnoreCase("ali", PageRequest.of(0, 10, BY_ID));

            assertThat(page.getContent()).extracting(Student::getName)
                    .containsExactly("Alice", "Alicia", "ALI Kim");
            assertThat(page.getTotalElements()).isEqualTo(3);
        }

        @Test
        @DisplayName("이름 검색 - 페이지 크기보다 결과가 많으면 다음 페이지가 있다")
        void findByNameContainingIgnoreCase_paged() {
            Page<Student> page = studentRepository.findByNameContainingIgnoreCase("ALI", PageRequest.of(0, 2, BY_ID));

            assertThat(page.getContent()).hasSize(2);
            assertThat(page.getTotalElements()).isEqualTo(3);   // 자동 생성 count 쿼리도 검색 조건을 반영한다
            assertThat(page.hasNext()).isTrue();
        }

        @Test
        @DisplayName("이름 검색 - 일치하는 학생이 없으면 빈 페이지")
        void findByNameContainingIgnoreCase_noResult() {
            Page<Student> page = studentRepository.findByNameContainingIgnoreCase("zzz", PageRequest.of(0, 10));

            assertThat(page.getContent()).isEmpty();
            assertThat(page.getTotalElements()).isZero();
        }

        @Test
        @DisplayName("학번 검색 - \"ee\" → EE001, EE002")
        void findByStudentNumberContainingIgnoreCase() {
            Page<Student> page = studentRepository.findByStudentNumberContainingIgnoreCase("ee", PageRequest.of(0, 10, BY_ID));

            assertThat(page.getContent()).extracting(Student::getStudentNumber)
                    .containsExactly("EE001", "EE002");
            assertThat(page.getTotalElements()).isEqualTo(2);
        }

        @Test
        @DisplayName("학과 + 이름 검색 - CS 학과에서 \"ALI\" → Alice, Alicia ( EE 의 ALI Kim 은 제외 )")
        void findByDepartmentIdAndNameContainingIgnoreCase() {
            Page<Student> page = studentRepository.findByDepartmentIdAndNameContainingIgnoreCase(
                    cs.getId(), "ALI", PageRequest.of(0, 10, BY_ID));

            assertThat(page.getContent()).extracting(Student::getName)
                    .containsExactly("Alice", "Alicia");
            assertThat(page.getTotalElements()).isEqualTo(2);
        }

        @Test
        @DisplayName("학과 + 이름 검색 - 학생이 없는 학과는 빈 페이지")
        void findByDepartmentIdAndNameContainingIgnoreCase_emptyDepartment() {
            Page<Student> page = studentRepository.findByDepartmentIdAndNameContainingIgnoreCase(
                    me.getId(), "ali", PageRequest.of(0, 10));

            assertThat(page.getContent()).isEmpty();
            assertThat(page.getTotalElements()).isZero();
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("집계 / 존재 확인")
    class CountAndExists {

        @Test
        @DisplayName("countByDepartmentId - 학과별 학생 수")
        void countByDepartmentId() {
            assertThat(studentRepository.countByDepartmentId(cs.getId())).isEqualTo(3L);
            assertThat(studentRepository.countByDepartmentId(ee.getId())).isEqualTo(2L);
            assertThat(studentRepository.countByDepartmentId(me.getId())).isZero();
        }

        @Test
        @DisplayName("existsByStudentNumber")
        void existsByStudentNumber() {
            assertThat(studentRepository.existsByStudentNumber("EE001")).isTrue();
            assertThat(studentRepository.existsByStudentNumber("XX999")).isFalse();
        }
    }
}