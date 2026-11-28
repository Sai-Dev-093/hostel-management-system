
package com.hostel;

import com.hostel.dto.Dtos.StudentRequest;
import com.hostel.entity.Role;
import com.hostel.entity.Student;
import com.hostel.entity.User;
import com.hostel.exception.ApiException;
import com.hostel.repository.StudentRepository;
import com.hostel.repository.UserRepository;
import com.hostel.service.RoomService;
import com.hostel.service.StudentService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock
    private StudentRepository students;

    @Mock
    private UserRepository users;

    @Mock
    private PasswordEncoder enc;

    @Mock
    private RoomService rooms;

    @InjectMocks
    private StudentService svc;

    // Strong password used by successful creation tests
    private static final String VALID_PASSWORD = "Hostel@123";


    // =========================================
    // 1. DUPLICATE USERNAME
    // =========================================

    @Test
    void duplicateUsernameIsRejected() {

        when(users.existsByUsername("a@b.com"))
                .thenReturn(true);

        StudentRequest request = new StudentRequest(
                "A",
                "a@b.com",
                "1234567890",
                "CS",
                VALID_PASSWORD
        );

        assertThrows(
                ApiException.class,
                () -> svc.create(request)
        );

        verify(users, never()).save(any(User.class));
        verify(students, never()).save(any(Student.class));
    }


    // =========================================
    // 2. DUPLICATE STUDENT EMAIL
    // =========================================

    @Test
    void duplicateStudentEmailIsRejected() {

        when(users.existsByUsername("a@b.com"))
                .thenReturn(false);

        when(students.existsByEmail("a@b.com"))
                .thenReturn(true);

        StudentRequest request = new StudentRequest(
                "A",
                "a@b.com",
                "1234567890",
                "CS",
                VALID_PASSWORD
        );

        assertThrows(
                ApiException.class,
                () -> svc.create(request)
        );

        verify(users, never()).save(any(User.class));
        verify(students, never()).save(any(Student.class));
    }


    // =========================================
    // 3. SUCCESSFUL STUDENT CREATION
    // =========================================

    @Test
    void createsStudentWithUser() {

        StudentRequest request = new StudentRequest(
                "A",
                "a@b.com",
                "1234567890",
                "CS",
                VALID_PASSWORD
        );

        when(users.existsByUsername("a@b.com"))
                .thenReturn(false);

        when(students.existsByEmail("a@b.com"))
                .thenReturn(false);

        when(enc.encode(VALID_PASSWORD))
                .thenReturn("hashedPassword");

        when(users.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(students.save(any(Student.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Student result = svc.create(request);

        // Verify student details
        assertEquals("A", result.getName());
        assertEquals("a@b.com", result.getEmail());
        assertEquals("1234567890", result.getPhone());
        assertEquals("CS", result.getCourse());

        // Verify linked user
        assertNotNull(result.getUser());

        assertEquals(
                Role.STUDENT,
                result.getUser().getRole()
        );

        assertEquals(
                "a@b.com",
                result.getUser().getUsername()
        );

        assertEquals(
                "hashedPassword",
                result.getUser().getPassword()
        );

        assertTrue(result.isActive());
        assertTrue(result.getUser().isActive());

        // Verify password encoding and database saves
        verify(enc).encode(VALID_PASSWORD);
        verify(users).save(any(User.class));
        verify(students).save(any(Student.class));
    }


    // =========================================
    // 4. WEAK PASSWORD REJECTION
    // =========================================

    @Test
    void weakPasswordIsRejected() {

        StudentRequest request = new StudentRequest(
                "A",
                "a@b.com",
                "1234567890",
                "CS",
                "weakpass1"
        );

        assertThrows(
                ApiException.class,
                () -> svc.create(request)
        );

        // No database access should happen
        verifyNoInteractions(users, students, enc);
    }


    // =========================================
    // 5. BLANK NAME REJECTION
    // =========================================

    @Test
    void blankNameIsRejected() {

        StudentRequest request = new StudentRequest(
                " ",
                "a@b.com",
                "1234567890",
                "CS",
                VALID_PASSWORD
        );

        assertThrows(
                ApiException.class,
                () -> svc.create(request)
        );

        verifyNoInteractions(users, students, enc);
    }


    // =========================================
    // 6. NULL REQUEST REJECTION
    // =========================================

    @Test
    void nullRequestIsRejected() {

        assertThrows(
                ApiException.class,
                () -> svc.create(null)
        );

        verifyNoInteractions(users, students, enc);
    }


    // =========================================
    // 7. BLANK PHONE REJECTION DURING CREATION
    // =========================================

    @Test
    void blankPhoneIsRejectedOnCreate() {

        StudentRequest request = new StudentRequest(
                "A",
                "a@b.com",
                " ",
                "CS",
                VALID_PASSWORD
        );

        assertThrows(
                ApiException.class,
                () -> svc.create(request)
        );

        verifyNoInteractions(users, students, enc);
    }


    // =========================================
    // 8. PHONE LENGTH VALIDATION
    // =========================================

    @Test
    void phoneLongerThan15CharactersIsRejected() {

        StudentRequest request = new StudentRequest(
                "A",
                "a@b.com",
                "1234567890123456",
                "CS",
                VALID_PASSWORD
        );

        assertThrows(
                ApiException.class,
                () -> svc.create(request)
        );

        verifyNoInteractions(users, students, enc);
    }


    // =========================================
    // 9. BLANK PHONE REJECTION DURING UPDATE
    // =========================================

    @Test
    void blankPhoneIsRejectedOnUpdate() {

        StudentRequest request = new StudentRequest(
                "Updated Name",
                "a@b.com",
                " ",
                "CS",
                null
        );

        assertThrows(
                ApiException.class,
                () -> svc.update(1L, request)
        );

        // Phone is validated before database retrieval
        verifyNoInteractions(students, users, enc, rooms);
    }

}
