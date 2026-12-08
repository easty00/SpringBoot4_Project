package com.inspirecamp7.myspringbootproject4.repository;

import com.inspirecamp7.myspringbootproject4.entity.Student;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

//StudentRepository 인터페이스
public interface StudentRepository extends JpaRepository<Student, Long> {
    //--------------------------------------------------------------------
    // 목록 조회 : 상세정보 + 학과를 함께 가져와 N+1 을 없앤다
    //--------------------------------------------------------------------

    @Query("SELECT s FROM Student s "
            + "LEFT JOIN FETCH s.studentDetail "
            + "LEFT JOIN FETCH s.department")
    List<Student> findAllWithDetails();

    @Query("SELECT s FROM Student s "
            + "LEFT JOIN FETCH s.studentDetail "
            + "LEFT JOIN FETCH s.department")
    Page<Student> findAllWithDetails(Pageable pageable);

    //--------------------------------------------------------------------
    // 단건 조회
    //--------------------------------------------------------------------

    //LEFT JOIN FETCH : API 는 상세정보를 필수로 받지만, DB 에 직접 들어간 데이터 등
    //                  상세정보가 없는 행이 있어도 학생 조회가 누락되지 않도록 외부 조인을 유지한다
    @Query("SELECT s FROM Student s LEFT JOIN FETCH s.studentDetail WHERE s.id = :id")
    Optional<Student> findByIdWithStudentDetail(@Param("id") Long id);

    @Query("SELECT s FROM Student s "
            + "LEFT JOIN FETCH s.studentDetail "
            + "LEFT JOIN FETCH s.department "
            + "WHERE s.id = :id")
    Optional<Student> findByIdWithAllDetails(@Param("id") Long id);

    //학번으로 조회할 때에도 상세정보/학과를 함께 가져와 쿼리 1번으로 처리한다
    @Query("SELECT s FROM Student s "
            + "LEFT JOIN FETCH s.studentDetail "
            + "LEFT JOIN FETCH s.department "
            + "WHERE s.studentNumber = :studentNumber")
    Optional<Student> findByStudentNumber(@Param("studentNumber") String studentNumber);

    //--------------------------------------------------------------------
    // 학과별 조회
    //--------------------------------------------------------------------

    @Query("SELECT s FROM Student s "
            + "LEFT JOIN FETCH s.studentDetail "
            + "LEFT JOIN FETCH s.department "
            + "WHERE s.department.id = :departmentId")
    List<Student> findByDepartmentId(@Param("departmentId") Long departmentId);

    //WHERE 에 s.department 가 있어 자동 생성 count 쿼리에 departments 조인이 남으므로 직접 지정한다
    @Query(value = "SELECT s FROM Student s "
            + "LEFT JOIN FETCH s.studentDetail "
            + "LEFT JOIN FETCH s.department "
            + "WHERE s.department.id = :departmentId",
            countQuery = "SELECT COUNT(s) FROM Student s WHERE s.department.id = :departmentId")
    Page<Student> findByDepartmentId(@Param("departmentId") Long departmentId, Pageable pageable);

    //--------------------------------------------------------------------
    // 검색 ( 페이징 )
    //--------------------------------------------------------------------
    //WHERE 조건이 Student 자신의 컬럼만 있어서 countQuery를 생략하였음
    @Query("SELECT s FROM Student s "
            + "LEFT JOIN FETCH s.studentDetail "
            + "LEFT JOIN FETCH s.department "
            + "WHERE LOWER(s.name) LIKE LOWER(CONCAT('%', :name, '%'))")
    Page<Student> findByNameContainingIgnoreCase(@Param("name") String name, Pageable pageable);

    @Query("SELECT s FROM Student s "
            + "LEFT JOIN FETCH s.studentDetail "
            + "LEFT JOIN FETCH s.department "
            + "WHERE LOWER(s.studentNumber) LIKE LOWER(CONCAT('%', :studentNumber, '%'))")
    Page<Student> findByStudentNumberContainingIgnoreCase(@Param("studentNumber") String studentNumber,
                                                          Pageable pageable);

    //WHERE 조건에 s.department 가 있어 자동 생성 countQuery에 departments 조인이 남으므로 직접 지정한다
    @Query(value = "SELECT s FROM Student s "
            + "LEFT JOIN FETCH s.studentDetail "
            + "LEFT JOIN FETCH s.department "
            + "WHERE s.department.id = :departmentId "
            + "AND LOWER(s.name) LIKE LOWER(CONCAT('%', :name, '%'))",
            countQuery = "SELECT COUNT(s) FROM Student s "
                    + "WHERE s.department.id = :departmentId "
                    + "AND LOWER(s.name) LIKE LOWER(CONCAT('%', :name, '%'))")
    Page<Student> findByDepartmentIdAndNameContainingIgnoreCase(@Param("departmentId") Long departmentId,
                                                                @Param("name") String name,
                                                                Pageable pageable);

    //--------------------------------------------------------------------
    // 집계 / 존재 확인
    //--------------------------------------------------------------------

    //학과 하나의 학생 수 ( 학과 삭제 전 검사에 사용 )
    @Query("SELECT COUNT(s) FROM Student s WHERE s.department.id = :departmentId")
    Long countByDepartmentId(@Param("departmentId") Long departmentId);

    boolean existsByStudentNumber(String studentNumber);

}