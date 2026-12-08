package com.inspirecamp7.myspringbootproject4.repository;

import com.inspirecamp7.myspringbootproject4.entity.Department;
import com.inspirecamp7.myspringbootproject4.entity.Student;

import org.junit.jupiter.api.DisplayName;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * DepartmentRepository 테스트
 *
 * [ @DataJpaTest ]
 *  - JPA 관련 빈( Entity, Repository, EntityManager )만 띄운다. Controller, Service, Runner 는 띄우지 않는다.
 *  - 내장 H2 DB 를 사용하고, 각 테스트는 @Transactional 이 적용되어 끝나면 롤백된다.
 *  - DataInitRunner 가 실행되지 않으므로 RepositoryTestFixture 에서 넣은 데이터만 존재한다.
 *
 * [ @ActiveProfiles("test") ]
 *  - application.properties 의 기본 프로파일이 prod 라서 MariaDBDialect 설정이 적용된다.
 *    test 프로파일로 바꿔서 H2 에 맞는 설정으로 실행되게 한다.
 */
@DataJpaTest
@ActiveProfiles("test")
class DepartmentRepositoryTest extends RepositoryTestFixture {

    // =====================================================================
    @Nested
    @DisplayName("기본 조회 / 존재 확인")
    class Basic {

        @Test
        @DisplayName("findByCode - 학과 코드로 조회한다")
        void findByCode() {
            Optional<Department> result = departmentRepository.findByCode("EE");

            assertThat(result).isPresent();
            assertThat(result.get().getName()).isEqualTo("Electrical Engineering");
        }

        @Test
        @DisplayName("findByCode - 없는 코드면 Optional.empty")
        void findByCode_notFound() {
            assertThat(departmentRepository.findByCode("XX")).isEmpty();
        }

        @Test
        @DisplayName("existsByCode / existsByName")
        void exists() {
            assertThat(departmentRepository.existsByCode("CS")).isTrue();
            assertThat(departmentRepository.existsByCode("XX")).isFalse();
            assertThat(departmentRepository.existsByName("Computer Science")).isTrue();
            assertThat(departmentRepository.existsByName("Physics")).isFalse();
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("findAllSummaries() - 학과 + 학생 수 프로젝션")
    class Summaries {

        @Test
        @DisplayName("List - 모든 학과를 id 순으로, 학생 수와 함께 조회한다 ( 학생 없는 학과는 0 )")
        void findAllSummaries() {
            List<DepartmentSummary> result = departmentRepository.findAllSummaries();

            assertThat(result)
                    .extracting(DepartmentSummary::getCode, DepartmentSummary::getStudentCount)
                    .containsExactly(
                            tuple("CS", 3L),
                            tuple("EE", 2L),
                            tuple("ME", 0L));
        }

        @Test
        @DisplayName("Page - 첫 페이지 : 학과 2개, 전체 3개, 전체 2페이지")
        void findAllSummaries_firstPage() {
            Pageable pageable = PageRequest.of(0, 2, Sort.by("id"));   // 0번 페이지, 2개씩, id 오름차순

            Page<DepartmentSummary> page = departmentRepository.findAllSummaries(pageable);

            assertThat(page.getContent())
                    .extracting(DepartmentSummary::getCode, DepartmentSummary::getStudentCount)
                    .containsExactly(tuple("CS", 3L), tuple("EE", 2L));
            assertThat(page.getTotalElements()).isEqualTo(3);   // countQuery 결과 = 학과 수
            assertThat(page.getTotalPages()).isEqualTo(2);
            assertThat(page.isFirst()).isTrue();
            assertThat(page.hasNext()).isTrue();
        }

        @Test
        @DisplayName("Page - 마지막 페이지 : 남은 학과 1개")
        void findAllSummaries_lastPage() {
            Page<DepartmentSummary> page =
                    departmentRepository.findAllSummaries(PageRequest.of(1, 2, Sort.by("id")));

            assertThat(page.getContent())
                    .extracting(DepartmentSummary::getCode, DepartmentSummary::getStudentCount)
                    .containsExactly(tuple("ME", 0L));
            assertThat(page.isLast()).isTrue();
        }

        @Test
        @DisplayName("Page - 범위를 벗어난 페이지는 빈 content, totalElements 는 그대로")
        void findAllSummaries_outOfRange() {
            Page<DepartmentSummary> page =
                    departmentRepository.findAllSummaries(PageRequest.of(5, 2, Sort.by("id")));

            assertThat(page.getContent()).isEmpty();
            assertThat(page.getTotalElements()).isEqualTo(3);
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("[ 수업 비교용 ] 1:N 컬렉션 + 페이징")
    class CollectionPaging {

        @Test
        @DisplayName("(A) findAllWithStudentsPaged - 결과(학과 2개, 학생 목록)는 정확하다 ( 단, 메모리에서 페이징 )")
        void fetchJoinPaged_resultIsCorrect() {
            Page<Department> page =
                    departmentRepository.findAllWithStudentsPaged(PageRequest.of(0, 2, Sort.by("id")));

            // 콘솔에 WARN HHH90003004 ( firstResult/maxResults specified with collection fetch; applying in memory ) 가 출력된다
            assertThat(page.getContent()).extracting(Department::getCode).containsExactly("CS", "EE");
            assertThat(page.getTotalElements()).isEqualTo(3);

            Department csResult = page.getContent().get(0);
            // Fetch Join 으로 students 컬렉션이 이미 로딩되어 있다 ( 추가 SELECT 없음 )
            assertThat(Hibernate.isInitialized(csResult.getStudents())).isTrue();
            assertThat(csResult.getStudents())
                    .extracting(Student::getStudentNumber)
                    .containsExactlyInAnyOrder("CS001", "CS002", "CS003");
        }

        @Test
        @DisplayName("(B) findAllJoinPaged - 학생 수만큼 늘어난 행을 잘라서, 요청한 2개 학과를 받지 못한다")
        void plainJoinPaged_wrongDepartmentCount() {
            Page<Department> page =
                    departmentRepository.findAllJoinPaged(PageRequest.of(0, 2, Sort.by("id")));

            // SQL 결과 행 : CS, CS, CS, EE, EE, ME → LIMIT 2 → CS, CS
            // 학과 2개( CS, EE )를 기대했지만 서로 다른 학과는 CS 하나뿐이다
            long distinctDepartments = page.getContent().stream()
                    .map(Department::getId)
                    .distinct()
                    .count();

            assertThat(distinctDepartments).isEqualTo(1);
            assertThat(page.getContent()).extracting(Department::getCode).containsOnly("CS");
            assertThat(page.getTotalElements()).isEqualTo(3);  // countQuery 는 학과 수라서 맞다 → 페이지 정보와 내용이 어긋난다
        }

//        @Test
//        @DisplayName("(A) 해결 - findAllPaged + batch : DB 에서 페이징하고, 학생은 첫 접근 시 페이지 전체를 한 번에 로딩한다")
//        void batchPaged() {
//            Page<Department> page = departmentRepository.findAllPaged(PageRequest.of(0, 2, Sort.by("id")));
//
//            assertThat(page.getContent()).extracting(Department::getCode).containsExactly("CS", "EE");
//            assertThat(page.getTotalElements()).isEqualTo(3);
//
//            Department csResult = page.getContent().get(0);
//            Department eeResult = page.getContent().get(1);
//
//            // 조회 직후 : Fetch Join 을 하지 않았으므로 students 는 아직 로딩되지 않았다 ( 빈 껍데기 컬렉션 )
//            assertThat(Hibernate.isInitialized(csResult.getStudents())).isFalse();
//            assertThat(Hibernate.isInitialized(eeResult.getStudents())).isFalse();
//
//            // CS 의 학생에만 접근한다 → size() 를 호출하는 순간 IN 쿼리가 한 번 실행된다
//            assertThat(csResult.getStudents()).hasSize(3);
//
//            // default_batch_fetch_size 덕분에 접근하지 않은 EE 의 학생까지 같은 쿼리로 함께 로딩되었다
//            assertThat(Hibernate.isInitialized(eeResult.getStudents())).isTrue();
//            assertThat(eeResult.getStudents()).hasSize(2);
//        }
    }

    // =====================================================================
    @Nested
    @DisplayName("학과 상세 - 소속 학생 + 학생 상세정보 Fetch Join")
    class WithStudents {

        @Test
        @DisplayName("findByIdWithStudents - 학생과 상세정보까지 한 번에 로딩된다")
        void findByIdWithStudents() {
            Department result = departmentRepository.findByIdWithStudents(cs.getId()).orElseThrow();

            assertThat(Hibernate.isInitialized(result.getStudents())).isTrue();
            assertThat(result.getStudents()).hasSize(3);    // 중복 없이 3명 ( Hibernate 6 은 자동으로 중복 제거 )

            Student aliceResult = result.getStudents().stream()
                    .filter(s -> s.getStudentNumber().equals("CS001")).findFirst().orElseThrow();
            assertThat(aliceResult.getStudentDetail().getEmail()).isEqualTo("alice@test.com");

            // 상세정보가 없는 학생도 LEFT JOIN 이라 빠지지 않는다
            Student aliciaResult = result.getStudents().stream()
                    .filter(s -> s.getStudentNumber().equals("CS003")).findFirst().orElseThrow();
            assertThat(aliciaResult.getStudentDetail()).isNull();
        }

        @Test
        @DisplayName("findByIdWithStudents - 학생이 없는 학과도 조회된다 ( LEFT JOIN )")
        void findByIdWithStudents_noStudents() {
            Department result = departmentRepository.findByIdWithStudents(me.getId()).orElseThrow();

            assertThat(result.getStudents()).isEmpty();
        }

        @Test
        @DisplayName("findByIdWithStudents - 없는 id 면 Optional.empty")
        void findByIdWithStudents_notFound() {
            assertThat(departmentRepository.findByIdWithStudents(9999L)).isEmpty();
        }

        @Test
        @DisplayName("findByCodeWithStudents - 학과 코드로 학생까지 함께 조회한다")
        void findByCodeWithStudents() {
            Department result = departmentRepository.findByCodeWithStudents("EE").orElseThrow();

            assertThat(result.getId()).isEqualTo(ee.getId());
            assertThat(Hibernate.isInitialized(result.getStudents())).isTrue();
            assertThat(result.getStudents())
                    .extracting(Student::getName)
                    .containsExactlyInAnyOrder("Charlie", "ALI Kim");
        }

        @Test
        @DisplayName("findByCodeWithStudents - 없는 코드면 Optional.empty")
        void findByCodeWithStudents_notFound() {
            assertThat(departmentRepository.findByCodeWithStudents("XX")).isEmpty();
        }
    }
}