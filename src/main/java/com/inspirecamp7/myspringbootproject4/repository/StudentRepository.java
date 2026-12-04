package com.inspirecamp7.myspringbootproject4.repository;

import com.inspirecamp7.myspringbootproject4.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

//StudentRepository 인터페이스
//jpa 레포지토리 상속받음
public interface StudentRepository extends JpaRepository<Student, Long> {

    //학번으로 조회할 때에도 상세정보를 함께 가져와 쿼리 1번으로 처리한다 ( 수정 )
    @Query("SELECT s FROM Student s LEFT JOIN FETCH s.studentDetail WHERE s.studentNumber = :studentNumber")
    Optional<Student> findByStudentNumber(@Param("studentNumber") String studentNumber);
    //Optional<Student> findByStudentNumber(String studentNumber);

    //LEFT JOIN FETCH : 상세정보가 없는 학생도 조회되어야 하므로 외부 조인(OUTER)을 사용한다 ( 신규 )
    @Query("SELECT s FROM Student s LEFT JOIN FETCH s.studentDetail WHERE s.id = :id")
    Optional<Student> findByIdWithStudentDetail(@Param("id") Long id);

    //전체 목록을 상세정보와 함께 조회한다 ( findAll() 의 N+1 문제를 해결 ) ( 신규 )
    @Query("SELECT s FROM Student s LEFT JOIN FETCH s.studentDetail")
    List<Student> findAllWithStudentDetail();

    boolean existsByStudentNumber(String studentNumber);
    List<Student> findByName(String studentName);

}
//    Optional<Student> findByStudentNumber(String studentNumber);
//
//    boolean existsByStudentNumber(String studentNumber);
//    //이름으로 조회
//    List<Student> findByName(String studentName);
//}