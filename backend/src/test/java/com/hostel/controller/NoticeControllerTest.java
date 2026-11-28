package com.hostel.controller;

import com.hostel.entity.Notice;
import com.hostel.repository.UserRepository;
import com.hostel.security.JwtUtil;
import com.hostel.security.SecurityConfig;
import com.hostel.service.NoticeService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = NoticeController.class)
@Import(SecurityConfig.class)
class NoticeControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private NoticeService noticeService;

    @MockBean
    private JwtUtil jwtUtil;

    @MockBean
    private UserRepository userRepository;


    private Notice sampleNotice(String postedBy) {

        Notice notice = new Notice();

        notice.setId(1L);
        notice.setTitle("Hostel Update");
        notice.setContent("Water supply will be unavailable tomorrow.");
        notice.setPostedBy(postedBy);
        notice.setPostedAt(
                LocalDateTime.of(2026, 11, 29, 10, 0)
        );

        return notice;
    }


    // 1. ADMIN can create a notice.

    @Test
    void adminCanCreateNotice() throws Exception {

        when(noticeService.post(any(Notice.class), eq("admin")))
                .thenReturn(sampleNotice("admin"));

        mvc.perform(
                        post("/api/notices")
                                .with(user("admin").roles("ADMIN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "title": "Hostel Update",
                                    "content": "Water supply will be unavailable tomorrow."
                                }
                                """)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Hostel Update"))
                .andExpect(jsonPath("$.postedBy").value("admin"));

        verify(noticeService)
                .post(any(Notice.class), eq("admin"));
    }


    // 2. WARDEN can create a notice.

    @Test
    void wardenCanCreateNotice() throws Exception {

        when(noticeService.post(any(Notice.class), eq("warden")))
                .thenReturn(sampleNotice("warden"));

        mvc.perform(
                        post("/api/notices")
                                .with(user("warden").roles("WARDEN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "title": "Mess Update",
                                    "content": "New mess timings start tomorrow."
                                }
                                """)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.postedBy").value("warden"));

        verify(noticeService)
                .post(any(Notice.class), eq("warden"));
    }


    // 3. ADMIN can retrieve all notices.

    @Test
    void adminCanGetAllNotices() throws Exception {

        when(noticeService.all())
                .thenReturn(List.of(sampleNotice("admin")));

        mvc.perform(
                        get("/api/notices")
                                .with(user("admin").roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].title")
                        .value("Hostel Update"))
                .andExpect(jsonPath("$[0].postedBy")
                        .value("admin"));

        verify(noticeService).all();
    }


    // 4. STUDENT can read notices.

    @Test
    void studentCanReadNotices() throws Exception {

        when(noticeService.all())
                .thenReturn(List.of(sampleNotice("admin")));

        mvc.perform(
                        get("/api/notices")
                                .with(user("student").roles("STUDENT"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title")
                        .value("Hostel Update"));

        verify(noticeService).all();
    }


    // 5. STUDENT cannot create a notice.

    @Test
    void studentCannotCreateNotice() throws Exception {

        mvc.perform(
                        post("/api/notices")
                                .with(user("student").roles("STUDENT"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "title": "Student Notice",
                                    "content": "This should not be allowed."
                                }
                                """)
                )
                .andExpect(status().isForbidden());

        verify(noticeService, never())
                .post(any(Notice.class), anyString());
    }


    // 6. Blank title must return 400.

    @Test
    void blankTitleReturnsBadRequest() throws Exception {

        mvc.perform(
                        post("/api/notices")
                                .with(user("admin").roles("ADMIN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "title": "",
                                    "content": "Valid notice content."
                                }
                                """)
                )
                .andExpect(status().isBadRequest());

        verify(noticeService, never())
                .post(any(Notice.class), anyString());
    }


    // 7. Blank content must return 400.

    @Test
    void blankContentReturnsBadRequest() throws Exception {

        mvc.perform(
                        post("/api/notices")
                                .with(user("admin").roles("ADMIN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "title": "Valid Notice",
                                    "content": " "
                                }
                                """)
                )
                .andExpect(status().isBadRequest());

        verify(noticeService, never())
                .post(any(Notice.class), anyString());
    }


    // 8. Title longer than 150 characters must return 400.

    @Test
    void titleExceedingMaximumLengthReturnsBadRequest()
            throws Exception {

        String longTitle = "A".repeat(151);

        String requestBody = """
                {
                    "title": "%s",
                    "content": "Valid notice content."
                }
                """.formatted(longTitle);

        mvc.perform(
                        post("/api/notices")
                                .with(user("admin").roles("ADMIN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest());

        verify(noticeService, never())
                .post(any(Notice.class), anyString());
    }


    // 9. Unauthenticated users cannot read notices.

    @Test
    void unauthenticatedUserCannotReadNotices() throws Exception {

        mvc.perform(
                        get("/api/notices")
                )
                .andExpect(status().isUnauthorized());

        verify(noticeService, never()).all();
    }


    // 10. Unauthenticated users cannot create notices.

    @Test
    void unauthenticatedUserCannotCreateNotice() throws Exception {

        mvc.perform(
                        post("/api/notices")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "title": "Test Notice",
                                    "content": "Test content."
                                }
                                """)
                )
                .andExpect(status().isUnauthorized());

        verify(noticeService, never())
                .post(any(Notice.class), anyString());
    }
}