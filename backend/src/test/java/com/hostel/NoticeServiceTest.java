
package com.hostel;

import com.hostel.entity.Notice;
import com.hostel.exception.ApiException;
import com.hostel.repository.NoticeRepository;
import com.hostel.service.NoticeService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NoticeServiceTest {

    @Mock
    private NoticeRepository repository;

    @InjectMocks
    private NoticeService noticeService;


    // =========================================
    // HELPER: CREATE TEST NOTICE
    // =========================================

    private Notice createNotice(
            Long id,
            String title,
            String content,
            String postedBy,
            LocalDateTime postedAt
    ) {

        Notice notice = new Notice();

        notice.setId(id);
        notice.setTitle(title);
        notice.setContent(content);
        notice.setPostedBy(postedBy);
        notice.setPostedAt(postedAt);

        return notice;
    }


    // =========================================
    // 1. SUCCESSFUL NOTICE CREATION
    // =========================================

    @Test
    void postNoticeSuccessfully() {

        Notice notice = createNotice(
                99L,
                "  Water Supply Notice  ",
                "  Water supply will be unavailable tomorrow.  ",
                "old-user",
                null
        );

        when(repository.save(any(Notice.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Notice result = noticeService.post(notice, "admin");

        assertNotNull(result);

        // Existing ID must be reset before saving.
        assertNull(result.getId());

        assertEquals("Water Supply Notice", result.getTitle());

        assertEquals(
                "Water supply will be unavailable tomorrow.",
                result.getContent()
        );

        assertEquals("admin", result.getPostedBy());

        assertNotNull(result.getPostedAt());

        verify(repository).save(notice);
    }


    // =========================================
    // 2. NULL NOTICE REJECTED
    // =========================================

    @Test
    void nullNoticeRejected() {

        assertThrows(
                ApiException.class,
                () -> noticeService.post(null, "admin")
        );

        verifyNoInteractions(repository);
    }


    // =========================================
    // 3. BLANK TITLE REJECTED
    // =========================================

    @Test
    void blankNoticeTitleRejected() {

        Notice notice = createNotice(
                null,
                "   ",
                "Important hostel announcement",
                null,
                null
        );

        assertThrows(
                ApiException.class,
                () -> noticeService.post(notice, "admin")
        );

        verifyNoInteractions(repository);
    }


    // =========================================
    // 4. BLANK CONTENT REJECTED
    // =========================================

    @Test
    void blankNoticeContentRejected() {

        Notice notice = createNotice(
                null,
                "Hostel Notice",
                "   ",
                null,
                null
        );

        assertThrows(
                ApiException.class,
                () -> noticeService.post(notice, "admin")
        );

        verifyNoInteractions(repository);
    }


    // =========================================
    // 5. BLANK USERNAME REJECTED
    // =========================================

    @Test
    void blankPostedByUsernameRejected() {

        Notice notice = createNotice(
                null,
                "Hostel Notice",
                "Important hostel announcement",
                null,
                null
        );

        assertThrows(
                ApiException.class,
                () -> noticeService.post(notice, "   ")
        );

        verifyNoInteractions(repository);
    }


    // =========================================
    // 6. GET ALL NOTICES
    // =========================================

    @Test
    void getAllNoticesSuccessfully() {

        Notice first = createNotice(
                1L,
                "Water Supply",
                "Water maintenance tomorrow",
                "admin",
                LocalDateTime.of(2026, 11, 27, 10, 0)
        );

        Notice second = createNotice(
                2L,
                "Hostel Meeting",
                "Meeting at 5 PM",
                "warden1",
                LocalDateTime.of(2026, 11, 28, 9, 0)
        );

        List<Notice> notices = List.of(second, first);

        when(repository.findAllByOrderByPostedAtDesc())
                .thenReturn(notices);

        List<Notice> result = noticeService.all();

        assertEquals(2, result.size());

        assertEquals(
                "Hostel Meeting",
                result.get(0).getTitle()
        );

        assertEquals(
                "Water Supply",
                result.get(1).getTitle()
        );

        verify(repository).findAllByOrderByPostedAtDesc();
    }

}
