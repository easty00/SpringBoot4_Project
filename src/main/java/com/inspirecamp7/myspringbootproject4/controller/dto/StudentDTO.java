package com.inspirecamp7.myspringbootproject4.controller.dto;

import com.inspirecamp7.myspringbootproject4.entity.Student;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.logging.log4j.core.config.plugins.validation.constraints.NotBlank;

public class StudentDTO {

    //요청(Request)데이터를 저장하는 Static Inner클래스

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Request {

        @NotEmpty(message = "학생 이름 입력이 필요합니다")
        @Size(max = 100, message = "학생 이름은 100자를 넘을 수 없습니다.")
        private String name;

        @NotBlank(message = "학번 입력이 필요합니다.")
        @Size(max = 20, message = "학번은 20자를 넘을 수 없습니다.")
        private String studentNumber;
    }    //StudentDTO Request

    //응답(Response) 데이터를 저장하는 Static Inner 클래스
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Response {
        private Long id;
        private String name;
        private String studentNumber;

        public static Response fromEntity(Student student) {
            return Response.builder()
                    .id(student.getId())
                    .name(student.getName())
                    .studentNumber(student.getStudentNumber())
                    .build();
        }
    }//Response
}
