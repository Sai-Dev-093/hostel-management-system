
package com.hostel;

import com.hostel.dto.Dtos.ComplaintRequest;
import com.hostel.dto.Dtos.ComplaintResponse;

import com.hostel.entity.Complaint;
import com.hostel.entity.Student;

import com.hostel.exception.ApiException;

import com.hostel.repository.ComplaintRepository;
import com.hostel.service.ComplaintService;
import com.hostel.service.StudentService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ComplaintServiceTest {

    @Mock
    private ComplaintRepository repository;

    @Mock
    private StudentService students;

    @InjectMocks
    private ComplaintService complaintService;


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
    // HELPER: CREATE TEST COMPLAINT
    // =========================================

    private Complaint createComplaint(
            Long id,
            Student student,
            Complaint.Status status
    ) {

        Complaint complaint = new Complaint();

        complaint.setId(id);
        complaint.setStudent(student);
        complaint.setTitle("Water Problem");
        complaint.setDescription("Water supply is not working");
        complaint.setStatus(status);
        complaint.setCreatedAt(LocalDateTime.now());

        return complaint;
    }


    // =========================================
    // 1. SUCCESSFUL COMPLAINT SUBMISSION
    // =========================================

    @Test
    void submitComplaintSuccessfully() {

        Student student = createStudent(1L, true);

        ComplaintRequest request = new ComplaintRequest(
                "  Water Problem  ",
                "  Water supply is not working  "
        );

        when(students.byUsername("test@example.com"))
                .thenReturn(student);

        when(repository.save(any(Complaint.class)))
                .thenAnswer(invocation -> {
                    Complaint complaint = invocation.getArgument(0);
                    complaint.setId(1L);
                    complaint.setCreatedAt(LocalDateTime.now());
                    return complaint;
                });

        ComplaintResponse response = complaintService.submit(
                "test@example.com",
                request
        );

        assertNotNull(response);

        assertEquals(1L, response.id());
        assertEquals("Water Problem", response.title());

        assertEquals(
                "Water supply is not working",
                response.description()
        );

        assertEquals("OPEN", response.status());

        assertNotNull(response.student());

        assertEquals(1L, response.student().id());
        assertEquals("Shreya", response.student().name());

        assertNotNull(response.createdAt());

        verify(students).byUsername("test@example.com");
        verify(repository).save(any(Complaint.class));
    }


    // =========================================
    // 2. NULL REQUEST REJECTED
    // =========================================

    @Test
    void nullComplaintRequestRejected() {

        assertThrows(
                ApiException.class,
                () -> complaintService.submit(
                        "test@example.com",
                        null
                )
        );

        verifyNoInteractions(students, repository);
    }


    // =========================================
    // 3. BLANK TITLE REJECTED
    // =========================================

    @Test
    void blankComplaintTitleRejected() {

        ComplaintRequest request = new ComplaintRequest(
                "   ",
                "Water supply is not working"
        );

        assertThrows(
                ApiException.class,
                () -> complaintService.submit(
                        "test@example.com",
                        request
                )
        );

        verifyNoInteractions(students, repository);
    }


    // =========================================
    // 4. BLANK DESCRIPTION REJECTED
    // =========================================

    @Test
    void blankComplaintDescriptionRejected() {

        ComplaintRequest request = new ComplaintRequest(
                "Water Problem",
                "   "
        );

        assertThrows(
                ApiException.class,
                () -> complaintService.submit(
                        "test@example.com",
                        request
                )
        );

        verifyNoInteractions(students, repository);
    }


    // =========================================
    // 5. INACTIVE STUDENT CANNOT SUBMIT
    // =========================================

    @Test
    void inactiveStudentCannotSubmitComplaint() {

        Student student = createStudent(1L, false);

        ComplaintRequest request = new ComplaintRequest(
                "Water Problem",
                "Water supply is not working"
        );

        when(students.byUsername("test@example.com"))
                .thenReturn(student);

        assertThrows(
                ApiException.class,
                () -> complaintService.submit(
                        "test@example.com",
                        request
                )
        );

        verify(repository, never()).save(any(Complaint.class));
    }


    // =========================================
    // 6. GET ALL COMPLAINTS
    // =========================================

    @Test
    void listAllComplaints() {

        Student student = createStudent(1L, true);

        List<Complaint> complaints = List.of(
                createComplaint(
                        1L,
                        student,
                        Complaint.Status.OPEN
                ),
                createComplaint(
                        2L,
                        student,
                        Complaint.Status.RESOLVED
                )
        );

        when(repository.findAll())
                .thenReturn(complaints);

        List<ComplaintResponse> result =
                complaintService.list(null);

        assertEquals(2, result.size());

        assertEquals(1L, result.get(0).id());
        assertEquals(2L, result.get(1).id());

        verify(repository).findAll();

        verify(repository, never())
                .findByStatus(any(Complaint.Status.class));
    }


    // =========================================
    // 7. FILTER COMPLAINTS BY STATUS
    // =========================================

    @Test
    void listComplaintsByStatus() {

        Student student = createStudent(1L, true);

        Complaint complaint = createComplaint(
                1L,
                student,
                Complaint.Status.OPEN
        );

        when(repository.findByStatus(Complaint.Status.OPEN))
                .thenReturn(List.of(complaint));

        List<ComplaintResponse> result =
                complaintService.list(Complaint.Status.OPEN);

        assertEquals(1, result.size());

        assertEquals("OPEN", result.get(0).status());
        assertEquals("Water Problem", result.get(0).title());

        verify(repository).findByStatus(Complaint.Status.OPEN);
        verify(repository, never()).findAll();
    }


    // =========================================
    // 8. GET MY COMPLAINTS
    // =========================================

    @Test
    void getMyComplaintsSuccessfully() {

        Student student = createStudent(1L, true);

        List<Complaint> complaints = List.of(
                createComplaint(
                        1L,
                        student,
                        Complaint.Status.OPEN
                ),
                createComplaint(
                        2L,
                        student,
                        Complaint.Status.IN_PROGRESS
                )
        );

        when(students.byUsername("test@example.com"))
                .thenReturn(student);

        when(repository.findByStudentId(1L))
                .thenReturn(complaints);

        List<ComplaintResponse> result =
                complaintService.mine("test@example.com");

        assertEquals(2, result.size());

        assertEquals(1L, result.get(0).student().id());
        assertEquals("Shreya", result.get(0).student().name());

        verify(students).byUsername("test@example.com");
        verify(repository).findByStudentId(1L);
    }


    // =========================================
    // 9. UPDATE COMPLAINT STATUS
    // =========================================

    @Test
    void updateComplaintStatusSuccessfully() {

        Student student = createStudent(1L, true);

        Complaint complaint = createComplaint(
                1L,
                student,
                Complaint.Status.OPEN
        );

        when(repository.findById(1L))
                .thenReturn(Optional.of(complaint));

        when(repository.save(any(Complaint.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ComplaintResponse response =
                complaintService.updateStatus(
                        1L,
                        Complaint.Status.IN_PROGRESS
                );

        assertNotNull(response);

        assertEquals(1L, response.id());

        assertEquals(
                "IN_PROGRESS",
                response.status()
        );

        verify(repository).findById(1L);
        verify(repository).save(complaint);
    }


    // =========================================
    // 10. NULL STATUS REJECTED
    // =========================================

    @Test
    void nullComplaintStatusRejected() {

        assertThrows(
                ApiException.class,
                () -> complaintService.updateStatus(1L, null)
        );

        verifyNoInteractions(repository);
    }


    // =========================================
    // 11. COMPLAINT NOT FOUND
    // =========================================

    @Test
    void missingComplaintRejected() {

        when(repository.findById(100L))
                .thenReturn(Optional.empty());

        assertThrows(
                ApiException.class,
                () -> complaintService.updateStatus(
                        100L,
                        Complaint.Status.RESOLVED
                )
        );

        verify(repository).findById(100L);

        verify(repository, never()).save(any(Complaint.class));
    }

}
