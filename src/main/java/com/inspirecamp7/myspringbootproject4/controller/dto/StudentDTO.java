package com.inspirecamp7.myspringbootproject4.controller.dto;

import com.inspirecamp7.myspringbootproject4.entity.Student;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

public class StudentDTO {
    //요청(Request)데이터를 저장하는 Static Inner 클래스
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Request {
        @NotBlank(message = "Student name is required")
        @Size(max = 30, message = "Student name cannot exceed 30 characters")
        private String name;

        @NotBlank(message = "Student number is required")
        @Size(max = 20, message = "Student number cannot exceed 20 characters")
        private String studentNumber;

        @Valid
        private StudentDetailDTO detailRequest;
    }//StudentDTO.Request

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class StudentDetailDTO {

        private String address;

        @NotBlank(message = "Phone number is required")
        @Size(max = 20, message = "Phone number cannot exceed 20 characters")
        private String phoneNumber;

        @Email
        @Size(max = 100, message = "Email cannot exceed 100 characters")
        private String email;

        private LocalDate dateOfBirth;
    } //StudentDetailDTO

    //응답(Response)데이터를 저장하는 Static Inner 클래스
//    @Data
//    @NoArgsConstructor
//    @AllArgsConstructor
//    @Builder
//    public static class Response {
//        private Long id;
//        private String name;
//        private String studentNumber;
//
//        public static Response fromEntity(Student student) {
//            return Response.builder() //StudentDTO.ResponseBuilder
//                    .id(student.getId())
//                    .name(student.getName())
//                    .studentNumber(student.getStudentNumber())
//                    .build(); //StudentDTO.Response
//        }
//    }//StudentDTO.Response

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Response {
        private Long id;
        private String name;
        private String studentNumber;
        private StudentDetailResponse detail;

        public static Response fromEntity(Student student) {
            StudentDetailResponse detailResponse = student.getStudentDetail() != null
                    ? StudentDetailResponse.builder()
                    .id(student.getStudentDetail().getId())
                    .address(student.getStudentDetail().getAddress())
                    .phoneNumber(student.getStudentDetail().getPhoneNumber())
                    .email(student.getStudentDetail().getEmail())
                    .dateOfBirth(student.getStudentDetail().getDateOfBirth())
                    .build()
                    : null;

            return Response.builder()
                    .id(student.getId())
                    .name(student.getName())
                    .studentNumber(student.getStudentNumber())
                    .detail(detailResponse)
                    .build();
        }
    }//StudentDTO.Response

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class StudentDetailResponse {
        private Long id;
        private String address;
        private String phoneNumber;
        private String email;
        private LocalDate dateOfBirth;
    }//StduentDTO.StudentDetailResponse
}