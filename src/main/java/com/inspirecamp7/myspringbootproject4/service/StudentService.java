package com.inspirecamp7.myspringbootproject4.service;

import com.inspirecamp7.myspringbootproject4.controller.dto.StudentDTO;
import com.inspirecamp7.myspringbootproject4.entity.Student;
import com.inspirecamp7.myspringbootproject4.exception.BusinessException;
import com.inspirecamp7.myspringbootproject4.exception.ErrorCode;
import com.inspirecamp7.myspringbootproject4.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Stream;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class StudentService {

    private final StudentRepository studentRepository;

    //Student등록
    @Transactional
    public StudentDTO.Response createStudent(StudentDTO.Request request) {
        //학번이 중복되는지 체크. 중복이면 익셉션이 발생하게 한다.
        if(studentRepository.existsByStudentNumber(request.getStudentNumber())) {
            // 중복을 말해주는 코드는 없음. 추후 비즈니스 익셉션을 썼으니 동일하게 출력되게? 나오는 일을 하겠다하심
            //throw new BusinessException("이미 존재하는 학번입니다.", HttpStatus.CONFLICT);
            throw new BusinessException(ErrorCode.STUDENT_NUMBER_DUPLICATE,request.getStudentNumber());
        }
        //Request DTO => Entity로 변환
        Student student = Student.builder()
                .name(request.getName())
                .studentNumber(request.getStudentNumber())
                .build();
        Student savedStudent = studentRepository.save(student);
        //Entity => Response DTO로 변환
        //저장하는 학생을 DTO로 변환하여 집어넣음
        return StudentDTO.Response.fromEntity(savedStudent);

    }

    //Id로 1명의 학생조회
    public StudentDTO.Response getStudentById(Long id) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "Student", "id", id));
        return StudentDTO.Response.fromEntity(student);
    }
    //StudentNumber(학번)으로 1명의 학생 조회
    public StudentDTO.Response getStudentByStudentNumber(String studentNumber) {
        Student student = studentRepository.findByStudentNumber(studentNumber)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                "Student", "student number", studentNumber));
        return StudentDTO.Response.fromEntity(student);
    }
    //Student 목록조회(이해를돕기위한 긴 설명)
    public List<StudentDTO.Response> getAllStudentsVer1() {
        //단계별로 타입 받아볼 예정
        //List<Student> => Stream<Student> => Stream<StudentDTO.Response> => List<StudentDTO.Response>
        List<Student> studentList = studentRepository.findAll();
        Stream<Student> studentStream = studentList.stream();
        //Stream map(Function) 이라는 메서드가 있음.
        //Stream map(Function) Function의 R apply (T t) T -> R
        Stream<StudentDTO.Response> dtoResponseStream =
                studentStream.map(entity -> StudentDTO.Response.fromEntity(entity));
        List<StudentDTO.Response> dtoResponseList = dtoResponseStream.toList();
        return dtoResponseList;
    }

    public List<StudentDTO.Response> getAllStudents() {
        // 1단계 List<Student>
        return studentRepository.findAll()
                // 2단계 Stream<Student>
                .stream()
                // 3단계 Stream<StudentDTO.Response>
                //.map(studentEntity -> StudentDTO.Response.fromEntity(studentEntity))
                .map(StudentDTO.Response::fromEntity)
                // 4단계 List<StudentDTO.Response>
                .toList();
    }


    //Student 수정
    @Transactional
    public StudentDTO.Response updateStudent(Long id, StudentDTO.Request request) {
        // Find the student
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "Student", "id", id));

        // 저장된 학번(student.getStudentNumber())과 요청한 학번(request.getStudentNumber())이 일치하지 않으면
        if (!student.getStudentNumber().equals(request.getStudentNumber()) &&
                //요청한 학번이 중복되는지 체크하기 위해서 해당학번으로 Student 조회
                studentRepository.existsByStudentNumber(request.getStudentNumber())) {
            throw new BusinessException(ErrorCode.STUDENT_NUMBER_DUPLICATE,
                    request.getStudentNumber());
        }

        // Update student basic info
        // Setter Method를 호출하면 Dirty Checking을 해서 Update SQL이 실행됨 -> 굳이 세이브가 필요없어짐
        student.setName(request.getName());
        student.setStudentNumber(request.getStudentNumber());

        // Save and return updated student
//        Student updatedStudent = studentRepository.save(student);
//        return StudentDTO.Response.fromEntity(updatedStudent);
        return StudentDTO.Response.fromEntity(student);
    }

    @Transactional
    public void deleteStudent(Long id) {
        if (!studentRepository.existsById(id)) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                    "Student", "id", id);
        }
        studentRepository.deleteById(id);
    }

}
