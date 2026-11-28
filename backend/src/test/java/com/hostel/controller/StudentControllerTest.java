
package com.hostel.controller;

import com.hostel.dto.Dtos.StudentRequest;
import com.hostel.dto.Dtos.StudentResponse;
import com.hostel.service.StudentService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import org.springframework.context.annotation.Import;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import org.springframework.http.MediaType;

import com.hostel.security.SecurityConfig;
import com.hostel.security.JwtUtil;
import com.hostel.repository.UserRepository;

import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

import static org.springframework.security.test.web.servlet.request
        .SecurityMockMvcRequestPostProcessors.user;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = StudentController.class,
        properties = {
                "app.cors.allowed-origins=http://localhost:5500"
        }
)
@Import(SecurityConfig.class)
class StudentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private StudentService studentService;

    // Dependencies required by SecurityConfig and JwtFilter
    @MockBean
    private JwtUtil jwtUtil;

    @MockBean
    private UserRepository userRepository;


    // =========================================
    // SAMPLE STUDENT RESPONSE
    // =========================================

    private StudentResponse sampleStudent() {

        return new StudentResponse(
                1L,
                "Sai",
                "sai@example.com",
                "9876543210",
                "CSE",
                true,
                null
        );
    }


    // =========================================
    // SAMPLE REQUEST JSON
    // =========================================

    private String validStudentJson() {

        return """
                {
                    "name": "Sai",
                    "email": "sai@example.com",
                    "phone": "9876543210",
                    "course": "CSE",
                    "password": "Hostel@123"
                }
                """;
    }


    // =========================================
    // TEST 1: CREATE STUDENT
    // =========================================

    @Test
    void createStudentReturns201() throws Exception {

        when(studentService.createResponse(
                any(StudentRequest.class)
        )).thenReturn(sampleStudent());

        mockMvc.perform(
                        post("/api/students")
                                .with(user("admin").roles("ADMIN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validStudentJson())
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Sai"))
                .andExpect(jsonPath("$.email").value("sai@example.com"))
                .andExpect(jsonPath("$.course").value("CSE"));

        verify(studentService).createResponse(
                any(StudentRequest.class)
        );
    }


    // =========================================
    // TEST 2: LIST STUDENTS
    // =========================================

    @Test
    void listStudentsReturns200() throws Exception {

        Page<StudentResponse> studentPage =
                new PageImpl<>(
                        List.of(sampleStudent()),
                        PageRequest.of(0, 10),
                        1
                );

        when(studentService.listResponses(
                eq("Sai"),
                any()
        )).thenReturn(studentPage);

        mockMvc.perform(
                        get("/api/students")
                                .param("search", "Sai")
                                .param("page", "0")
                                .param("size", "10")
                                .with(user("admin").roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Sai"))
                .andExpect(jsonPath("$.content[0].email")
                        .value("sai@example.com"));

        verify(studentService).listResponses(
                eq("Sai"),
                any()
        );
    }


    // =========================================
    // TEST 3: GET STUDENT BY ID
    // =========================================

    @Test
    void getStudentByIdReturns200() throws Exception {

        when(studentService.getResponse(1L))
                .thenReturn(sampleStudent());

        mockMvc.perform(
                        get("/api/students/1")
                                .with(user("admin").roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Sai"));

        verify(studentService).getResponse(1L);
    }


    // =========================================
    // TEST 4: UPDATE STUDENT
    // =========================================

    @Test
    void updateStudentReturns200() throws Exception {

        StudentResponse updatedStudent =
                new StudentResponse(
                        1L,
                        "Sai Updated",
                        "sai@example.com",
                        "9876543210",
                        "CSE",
                        true,
                        null
                );

        when(studentService.updateResponse(
                eq(1L),
                any(StudentRequest.class)
        )).thenReturn(updatedStudent);

        mockMvc.perform(
                        put("/api/students/1")
                                .with(user("admin").roles("ADMIN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "name": "Sai Updated",
                                            "email": "sai@example.com",
                                            "phone": "9876543210",
                                            "course": "CSE",
                                            "password": null
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Sai Updated"));

        verify(studentService).updateResponse(
                eq(1L),
                any(StudentRequest.class)
        );
    }


    // =========================================
    // TEST 5: DEACTIVATE STUDENT
    // =========================================

    @Test
    void deactivateStudentReturns204() throws Exception {

        doNothing().when(studentService).deactivate(1L);

        mockMvc.perform(
                        delete("/api/students/1")
                                .with(user("admin").roles("ADMIN"))
                )
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(studentService).deactivate(1L);
    }


    // =========================================
    // TEST 6: INVALID STUDENT REQUEST
    // =========================================

    @Test
    void invalidStudentRequestReturns400() throws Exception {

        mockMvc.perform(
                        post("/api/students")
                                .with(user("admin").roles("ADMIN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "name": "",
                                            "email": "invalid-email",
                                            "phone": "",
                                            "course": "CSE"
                                        }
                                        """)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").exists());

        verifyNoInteractions(studentService);
    }


    // =========================================
    // TEST 7: WARDEN CAN CREATE STUDENT
    // =========================================

    @Test
    void wardenCanCreateStudent() throws Exception {

        when(studentService.createResponse(
                any(StudentRequest.class)
        )).thenReturn(sampleStudent());

        mockMvc.perform(
                        post("/api/students")
                                .with(user("warden").roles("WARDEN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validStudentJson())
                )
                .andExpect(status().isCreated());

        verify(studentService).createResponse(
                any(StudentRequest.class)
        );
    }

}
