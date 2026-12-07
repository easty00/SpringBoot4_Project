package com.inspirecamp7.myspringbootproject4.controller;

import com.inspirecamp7.myspringbootproject4.controller.dto.DepartmentDTO;
import com.inspirecamp7.myspringbootproject4.controller.dto.StudentDTO;
import com.inspirecamp7.myspringbootproject4.exception.BusinessException;
import com.inspirecamp7.myspringbootproject4.exception.ErrorCode;
import com.inspirecamp7.myspringbootproject4.service.DepartmentService;
import com.inspirecamp7.myspringbootproject4.service.StudentService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
// 요청(Request)
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
// 응답(Response)
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * DepartmentController 단위(슬라이스) 테스트
 *
 * [ @WebMvcTest 란? ]
 *  - 웹 계층( Controller, ControllerAdvice, WebMvcConfigurer 등 )만 띄우는 테스트이다.
 *  - Service, Repository, DB 는 띄우지 않는다. 그래서 빠르고, DB 가 필요 없다.
 *  - Controller 가 의존하는 Service 는 @MockitoBean 으로 "가짜(Mock)" 객체를 넣어 준다.
 *
 * [ 테스트 작성 순서 - Given / When / Then ]
 *  - Given : given(서비스.메서드(...)).willReturn(...) 으로 가짜 서비스가 돌려줄 값을 정한다.
 *  - When  : mockMvc.perform(get/post/put/delete ...) 로 HTTP 요청을 보낸다.
 *  - Then  : andExpect(status(), jsonPath()) 로 응답 상태코드와 JSON 본문을 검증한다.
 */
@WebMvcTest(DepartmentController.class)
class DepartmentControllerTest {

    @Autowired
    MockMvc mockMvc;              // 실제 서버 없이 HTTP 요청을 흉내 내는 객체

    @MockitoBean
    DepartmentService departmentService;   // 가짜 DepartmentService

    @MockitoBean
    StudentService studentService;         // DepartmentController 가 StudentService 도 사용하므로 함께 Mock

    // ===== 테스트용 응답 데이터 만들기 =====
    private DepartmentDTO.Response csResponse() {
        return DepartmentDTO.Response.builder()
                .id(1L)
                .name("Computer Science")
                .code("CS")
                .studentCount(2L)
                .students(List.of(
                        StudentDTO.SimpleResponse.builder().id(1L).name("Alice").studentNumber("CS001").build(),
                        StudentDTO.SimpleResponse.builder().id(2L).name("Bob").studentNumber("CS002").build()))
                .build();
    }

    // =====================================================================
    @Nested
    @DisplayName("GET /api/departments")
    class GetAll {

        @Test
        @DisplayName("200 OK - 학과 목록과 학생 수를 반환한다")
        void getAllDepartments() throws Exception {
            // Given
            given(departmentService.getAllDepartments()).willReturn(List.of(
                    DepartmentDTO.SimpleResponse.builder().id(1L).name("Computer Science").code("CS").studentCount(2L).build(),
                    DepartmentDTO.SimpleResponse.builder().id(2L).name("Electrical Engineering").code("EE").studentCount(0L).build()));

            // When & Then
            mockMvc.perform(get("/api/departments"))
                    .andDo(print())                               // 요청/응답 내용을 콘솔에 출력 ( 디버깅용 )
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$", hasSize(2)))         // $ 는 JSON 최상위 ( 여기서는 배열 )
                    .andExpect(jsonPath("$[0].code").value("CS"))
                    .andExpect(jsonPath("$[0].name").value("Computer Science"))
                    .andExpect(jsonPath("$[0].studentCount").value(2))
                    .andExpect(jsonPath("$[1].code").value("EE"))
                    .andExpect(jsonPath("$[1].name").value("Electrical Engineering"))
                    .andExpect(jsonPath("$[1].studentCount").value(0));
        }

        @Test
        @DisplayName("200 OK - 학과가 없으면 빈 배열을 반환한다")
        void getAllDepartments_empty() throws Exception {
            given(departmentService.getAllDepartments()).willReturn(List.of());

            mockMvc.perform(get("/api/departments"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("GET /api/departments/{id}, /code/{code}")
    class GetOne {

        @Test
        @DisplayName("200 OK - id 로 학과와 소속 학생 목록을 조회한다")
        void getDepartmentById() throws Exception {
            given(departmentService.getDepartmentById(1L)).willReturn(csResponse());

            mockMvc.perform(get("/api/departments/{id}", 1L))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.name").value("Computer Science"))
                    .andExpect(jsonPath("$.studentCount").value(2))
                    .andExpect(jsonPath("$.students", hasSize(2)))
                    .andExpect(jsonPath("$.students[0].studentNumber").value("CS001"));
        }

        @Test
        @DisplayName("404 Not Found - 서비스가 RESOURCE_NOT_FOUND 예외를 던지면 에러 JSON 을 반환한다")
        void getDepartmentById_notFound() throws Exception {
            // Given : 서비스가 예외를 던지도록 설정
            given(departmentService.getDepartmentById(99L)).willThrow(
                    new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Department", "id", 99L));

            // Then : DefaultExceptionAdvice 가 예외를 ErrorObject JSON 으로 바꿔 준다
            mockMvc.perform(get("/api/departments/{id}", 99L))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.statusCode").value(404))
                    .andExpect(jsonPath("$.message").value("Department not found with id: 99"))
                    .andExpect(jsonPath("$.timestamp").exists());
        }

        @Test
        @DisplayName("200 OK - 학과 코드로 조회한다")
        void getDepartmentByCode() throws Exception {
            given(departmentService.getDepartmentByCode("CS")).willReturn(csResponse());

            mockMvc.perform(get("/api/departments/code/{code}", "CS"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value("CS"));
        }

        @Test
        @DisplayName("404 Not Found - 없는 학과 코드")
        void getDepartmentByCode_notFound() throws Exception {
            given(departmentService.getDepartmentByCode("XX")).willThrow(
                    new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Department", "code", "XX"));

            mockMvc.perform(get("/api/departments/code/{code}", "XX"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("Department not found with code: XX"));
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("GET /api/departments/{id}/students")
    class GetStudents {

        @Test
        @DisplayName("200 OK - 학과에 속한 학생 목록을 반환한다 ( StudentService 호출 )")
        void getStudentsByDepartmentId() throws Exception {
            StudentDTO.Response alice = StudentDTO.Response.builder()
                    .id(1L).name("Alice").studentNumber("CS001")
                    .department(DepartmentDTO.SimpleResponse.builder().id(1L).name("Computer Science").code("CS").build())
                    .build();
            given(studentService.getStudentsByDepartmentId(1L)).willReturn(List.of(alice));

            mockMvc.perform(get("/api/departments/{id}/students", 1L))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].studentNumber").value("CS001"))
                    .andExpect(jsonPath("$[0].department.code").value("CS"))
                    // SimpleResponse 의 @JsonInclude(NON_NULL) 때문에 studentCount 는 JSON 에 아예 없다
                    .andExpect(jsonPath("$[0].department.studentCount").doesNotExist());
        }

        @Test
        @DisplayName("404 Not Found - 없는 학과")
        void getStudentsByDepartmentId_notFound() throws Exception {
            given(studentService.getStudentsByDepartmentId(99L)).willThrow(
                    new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Department", "id", 99L));

            mockMvc.perform(get("/api/departments/{id}/students", 99L))
                    .andExpect(status().isNotFound());
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("POST /api/departments")
    class Create {

        @Test
        @DisplayName("201 Created - 학과를 등록한다")
        void createDepartment() throws Exception {
            // Given : 어떤 Request 가 오든( any() ) 아래 응답을 돌려준다
            given(departmentService.createDepartment(any(DepartmentDTO.Request.class)))
                    .willReturn(DepartmentDTO.Response.builder()
                            .id(3L).name("Mechanical Engineering").code("ME")
                            .studentCount(0L).students(List.of()).build());

            // When : 요청 본문(JSON)을 텍스트 블록( """ ) 으로 작성한다
            String body = """
                    {
                      "name": "Mechanical Engineering",
                      "code": "ME"
                    }
                    """;

            mockMvc.perform(post("/api/departments")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andDo(print())
                    // Then
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(3))
                    .andExpect(jsonPath("$.code").value("ME"))
                    .andExpect(jsonPath("$.students", hasSize(0)));

            // 서비스가 JSON 값이 담긴 Request 로 호출되었는지 확인
            verify(departmentService).createDepartment(
                    DepartmentDTO.Request.builder().name("Mechanical Engineering").code("ME").build());
        }

        @Test
        @DisplayName("400 Bad Request - name, code 가 비어 있으면 @Valid 검증에 실패하고 서비스는 호출되지 않는다")
        void createDepartment_blankFields() throws Exception {
            String body = """
                    {
                      "name": "",
                      "code": ""
                    }
                    """;

            mockMvc.perform(post("/api/departments")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andDo(print())
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.message").value("입력항목 검증 오류"))
                    .andExpect(jsonPath("$.errors.name").value("Department name is required"))
                    .andExpect(jsonPath("$.errors.code").value("Department code is required"));

            // 검증에서 막혔으므로 서비스 메서드는 한 번도 호출되면 안 된다
            verify(departmentService, never()).createDepartment(any());
        }

        @Test
        @DisplayName("400 Bad Request - code 가 10자를 넘으면 검증 실패")
        void createDepartment_codeTooLong() throws Exception {
            String body = """
                    { "name": "Physics", "code": "ABCDEFGHIJK" }
                    """;

            mockMvc.perform(post("/api/departments")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.code").value("Department code cannot exceed 10 characters"));
        }

        @Test
        @DisplayName("400 Bad Request - JSON 형식이 깨져 있으면 HttpMessageNotReadableException 처리")
        void createDepartment_malformedJson() throws Exception {
            mockMvc.perform(post("/api/departments")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{ \"name\": \"Physics\", "))      // 닫는 괄호가 없는 잘못된 JSON
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.httpStatus").value(400));
        }

        @Test
        @DisplayName("409 Conflict - 학과 코드 중복")
        void createDepartment_duplicateCode() throws Exception {
            given(departmentService.createDepartment(any(DepartmentDTO.Request.class)))
                    .willThrow(new BusinessException(ErrorCode.DEPARTMENT_CODE_DUPLICATE, "CS"));

            mockMvc.perform(post("/api/departments")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "name": "New CS", "code": "CS" }
                                    """))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.statusCode").value(409))
                    .andExpect(jsonPath("$.message").value("Department already exists with code: CS"));
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("PUT /api/departments/{id}")
    class Update {

        @Test
        @DisplayName("200 OK - 학과를 수정한다")
        void updateDepartment() throws Exception {
            // eq(1L) : 첫 번째 인자는 정확히 1L 일 때만 이 응답을 돌려준다
            given(departmentService.updateDepartment(eq(1L), any(DepartmentDTO.Request.class)))
                    .willReturn(DepartmentDTO.Response.builder()
                            .id(1L).name("Computer Engineering").code("CE")
                            .studentCount(0L).students(List.of()).build());

            mockMvc.perform(put("/api/departments/{id}", 1L)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "name": "Computer Engineering", "code": "CE" }
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("Computer Engineering"))
                    .andExpect(jsonPath("$.code").value("CE"));
        }

        @Test
        @DisplayName("400 Bad Request - 수정 요청도 @Valid 검증을 한다")
        void updateDepartment_invalid() throws Exception {
            mockMvc.perform(put("/api/departments/{id}", 1L)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "name": "Computer Engineering" }
                                    """))                                 // code 누락
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.code").value("Department code is required"));

            verify(departmentService, never()).updateDepartment(any(), any());
        }

        @Test
        @DisplayName("409 Conflict - 다른 학과의 이름으로 변경")
        void updateDepartment_duplicateName() throws Exception {
            given(departmentService.updateDepartment(eq(2L), any(DepartmentDTO.Request.class)))
                    .willThrow(new BusinessException(ErrorCode.DEPARTMENT_NAME_DUPLICATE, "Computer Science"));

            mockMvc.perform(put("/api/departments/{id}", 2L)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "name": "Computer Science", "code": "EE" }
                                    """))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value("Department already exists with name: Computer Science"));
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("DELETE /api/departments/{id}")
    class Delete {

        @Test
        @DisplayName("204 No Content - 학과를 삭제한다")
        void deleteDepartment() throws Exception {
            // void 메서드는 기본적으로 아무 일도 하지 않으므로 given 이 필요 없다

            mockMvc.perform(delete("/api/departments/{id}", 2L))
                    .andExpect(status().isNoContent())
                    .andExpect(content().string(""));             // 204 는 본문이 없다

            verify(departmentService).deleteDepartment(2L);
        }

        @Test
        @DisplayName("409 Conflict - 학생이 있는 학과는 삭제할 수 없다")
        void deleteDepartment_hasStudents() throws Exception {
            // void 메서드가 예외를 던지게 할 때는 willThrow(...).given(mock).메서드() 형태를 쓴다
            willThrow(new BusinessException(ErrorCode.DEPARTMENT_HAS_STUDENTS, 1L, 2L))
                    .given(departmentService).deleteDepartment(1L);

            mockMvc.perform(delete("/api/departments/{id}", 1L))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value("Cannot delete department with id: 1. It has 2 students"));
        }

        @Test
        @DisplayName("404 Not Found - 없는 학과 삭제")
        void deleteDepartment_notFound() throws Exception {
            willThrow(new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Department", "id", 99L))
                    .given(departmentService).deleteDepartment(99L);

            mockMvc.perform(delete("/api/departments/{id}", 99L))
                    .andExpect(status().isNotFound());
        }
    }
}