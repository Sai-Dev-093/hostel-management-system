
package com.hostel;

import com.hostel.dto.Dtos.AttendanceRequest;
import com.hostel.dto.Dtos.AttendanceResponse;

import com.hostel.entity.Attendance;
import com.hostel.entity.Student;

import com.hostel.exception.ApiException;

import com.hostel.repository.AttendanceRepository;
import com.hostel.service.AttendanceService;
import com.hostel.service.StudentService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {

    @Mock
    private AttendanceRepository repository;

    @Mock
    private StudentService students;

    @InjectMocks
    private AttendanceService attendanceService;


    // =========================================
    // HELPER: CREATE TEST STUDENT
    // =========================================

    private Student createStudent(Long id, boolean active) {

        Student student = new Student();

        student.setId(id);
        student.setName("Shreya");
        student.setEmail("test@example.com");
        student.setActive(active);

        return student;
    }


    // =========================================
    // HELPER: CREATE TEST ATTENDANCE
    // =========================================

    private Attendance createAttendance(
            Long id,
            Student student,
            LocalDate date,
            boolean present
    ) {

        Attendance attendance = new Attendance();

        attendance.setId(id);
        attendance.setStudent(student);
        attendance.setDate(date);
        attendance.setPresent(present);

        return attendance;
    }


    // =========================================
    // 1. SUCCESSFUL ATTENDANCE MARKING
    // =========================================

    @Test
    void markAttendanceSuccessfully() {

        Student student = createStudent(1L, true);

        LocalDate date = LocalDate.now();

        AttendanceRequest request = new AttendanceRequest(
                1L,
                date,
                true
        );

        when(students.get(1L))
                .thenReturn(student);

        when(repository.findByStudentIdAndDate(1L, date))
                .thenReturn(Optional.empty());

        when(repository.save(any(Attendance.class)))
                .thenAnswer(invocation -> {
                    Attendance attendance = invocation.getArgument(0);
                    attendance.setId(1L);
                    return attendance;
                });

        AttendanceResponse response =
                attendanceService.mark(request);

        assertNotNull(response);

        assertEquals(1L, response.id());

        assertEquals(1L, response.student().id());
        assertEquals("Shreya", response.student().name());

        assertEquals(date, response.date());
        assertTrue(response.present());

        verify(students).get(1L);
        verify(repository).findByStudentIdAndDate(1L, date);
        verify(repository).save(any(Attendance.class));
    }


    // =========================================
    // 2. UPDATE EXISTING ATTENDANCE
    // =========================================

    @Test
    void existingAttendanceUpdatedInsteadOfDuplicated() {

        Student student = createStudent(1L, true);

        LocalDate date = LocalDate.now();

        Attendance existing = createAttendance(
                5L,
                student,
                date,
                false
        );

        AttendanceRequest request = new AttendanceRequest(
                1L,
                date,
                true
        );

        when(students.get(1L))
                .thenReturn(student);

        when(repository.findByStudentIdAndDate(1L, date))
                .thenReturn(Optional.of(existing));

        when(repository.save(any(Attendance.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AttendanceResponse response =
                attendanceService.mark(request);

        assertEquals(5L, response.id());
        assertTrue(response.present());

        verify(repository).save(existing);

        assertSame(student, existing.getStudent());
        assertEquals(date, existing.getDate());
        assertTrue(existing.isPresent());
    }


    // =========================================
    // 3. NULL REQUEST REJECTED
    // =========================================

    @Test
    void nullAttendanceRequestRejected() {

        assertThrows(
                ApiException.class,
                () -> attendanceService.mark(null)
        );

        verifyNoInteractions(students, repository);
    }


    // =========================================
    // 4. NULL STUDENT ID REJECTED
    // =========================================

    @Test
    void nullStudentIdRejected() {

        AttendanceRequest request = new AttendanceRequest(
                null,
                LocalDate.now(),
                true
        );

        assertThrows(
                ApiException.class,
                () -> attendanceService.mark(request)
        );

        verifyNoInteractions(students, repository);
    }


    // =========================================
    // 5. FUTURE DATE REJECTED
    // =========================================

    @Test
    void futureAttendanceDateRejected() {

        AttendanceRequest request = new AttendanceRequest(
                1L,
                LocalDate.now().plusDays(1),
                true
        );

        assertThrows(
                ApiException.class,
                () -> attendanceService.mark(request)
        );

        verifyNoInteractions(students, repository);
    }


    // =========================================
    // 6. INACTIVE STUDENT REJECTED
    // =========================================

    @Test
    void inactiveStudentAttendanceRejected() {

        Student student = createStudent(1L, false);

        AttendanceRequest request = new AttendanceRequest(
                1L,
                LocalDate.now(),
                true
        );

        when(students.get(1L))
                .thenReturn(student);

        assertThrows(
                ApiException.class,
                () -> attendanceService.mark(request)
        );

        verify(repository, never())
                .findByStudentIdAndDate(anyLong(), any(LocalDate.class));

        verify(repository, never()).save(any(Attendance.class));
    }


    // =========================================
    // 7. NULL DATE DEFAULTS TO TODAY
    // =========================================

    @Test
    void nullDateDefaultsToToday() {

        Student student = createStudent(1L, true);

        LocalDate today = LocalDate.now();

        AttendanceRequest request = new AttendanceRequest(
                1L,
                null,
                false
        );

        when(students.get(1L))
                .thenReturn(student);

        when(repository.findByStudentIdAndDate(1L, today))
                .thenReturn(Optional.empty());

        when(repository.save(any(Attendance.class)))
                .thenAnswer(invocation -> {
                    Attendance attendance = invocation.getArgument(0);
                    attendance.setId(2L);
                    return attendance;
                });

        AttendanceResponse response =
                attendanceService.mark(request);

        assertEquals(today, response.date());
        assertFalse(response.present());

        verify(repository).findByStudentIdAndDate(1L, today);
    }


    // =========================================
    // 8. GET ALL ATTENDANCE WITHOUT DATE
    // =========================================

    @Test
    void getAllAttendanceSortedNewestFirst() {

        Student student = createStudent(1L, true);

        Attendance oldRecord = createAttendance(
                1L,
                student,
                LocalDate.of(2026, 11, 1),
                true
        );

        Attendance newRecord = createAttendance(
                2L,
                student,
                LocalDate.of(2026, 11, 28),
                true
        );

        Attendance middleRecord = createAttendance(
                3L,
                student,
                LocalDate.of(2026, 11, 12),
                false
        );

        when(repository.findAll())
                .thenReturn(List.of(
                        oldRecord,
                        newRecord,
                        middleRecord
                ));

        List<AttendanceResponse> result =
                attendanceService.byDate(null);

        assertEquals(3, result.size());

        assertEquals(
                LocalDate.of(2026, 11, 28),
                result.get(0).date()
        );

        assertEquals(
                LocalDate.of(2026, 11, 12),
                result.get(1).date()
        );

        assertEquals(
                LocalDate.of(2026, 11, 1),
                result.get(2).date()
        );

        verify(repository).findAll();

        verify(repository, never())
                .findByDate(any(LocalDate.class));
    }


    // =========================================
    // 9. FILTER ATTENDANCE BY DATE
    // =========================================

    @Test
    void getAttendanceBySpecificDate() {

        Student student = createStudent(1L, true);

        LocalDate date = LocalDate.of(2026, 11, 28);

        Attendance attendance = createAttendance(
                1L,
                student,
                date,
                true
        );

        when(repository.findByDate(date))
                .thenReturn(List.of(attendance));

        List<AttendanceResponse> result =
                attendanceService.byDate(date);

        assertEquals(1, result.size());

        assertEquals(date, result.get(0).date());
        assertEquals("Shreya", result.get(0).student().name());
        assertTrue(result.get(0).present());

        verify(repository).findByDate(date);
    }


    // =========================================
    // 10. GET MY ATTENDANCE
    // =========================================

    @Test
    void getMyAttendanceSortedNewestFirst() {

        Student student = createStudent(1L, true);

        Attendance oldRecord = createAttendance(
                1L,
                student,
                LocalDate.of(2026, 11, 1),
                true
        );

        Attendance newRecord = createAttendance(
                2L,
                student,
                LocalDate.of(2026, 11, 28),
                true
        );

        when(students.byUsername("test@example.com"))
                .thenReturn(student);

        when(repository.findByStudentId(1L))
                .thenReturn(List.of(oldRecord, newRecord));

        List<AttendanceResponse> result =
                attendanceService.mine("test@example.com");

        assertEquals(2, result.size());

        assertEquals(
                LocalDate.of(2026, 11, 28),
                result.get(0).date()
        );

        assertEquals(
                LocalDate.of(2026, 11, 1),
                result.get(1).date()
        );

        verify(students).byUsername("test@example.com");
        verify(repository).findByStudentId(1L);
    }

}
