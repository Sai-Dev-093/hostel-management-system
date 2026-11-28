
package com.hostel.integration;

import com.hostel.dto.Dtos.StudentRequest;
import com.hostel.entity.Room;
import com.hostel.entity.Student;
import com.hostel.repository.RoomRepository;
import com.hostel.repository.StudentRepository;
import com.hostel.service.RoomService;
import com.hostel.service.StudentService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

@SpringBootTest
@ActiveProfiles("test")
class RoomTransactionIntegrationTest {

    @Autowired
    private RoomService roomService;

    @Autowired
    private StudentService studentService;

    @Autowired
    private RoomRepository rooms;

    @SpyBean
    private StudentRepository students;

    // =========================================
    // HELPER: CREATE TEST ROOM
    // =========================================

    private Room createRoom() {

        Room room = new Room();

        room.setRoomNumber(
                "R-" + UUID.randomUUID().toString().substring(0, 8)
        );

        room.setCapacity(2);
        room.setOccupied(0);

        return rooms.saveAndFlush(room);
    }

    // =========================================
    // HELPER: CREATE TEST STUDENT
    // =========================================

    private Student createStudent() {

        String email = "rollback."
                + UUID.randomUUID() + "@test.com";

        StudentRequest request = new StudentRequest(
                "Rollback Test Student",
                email,
                "9876543210",
                "CSE",
                "Hostel@123"
        );

        return studentService.create(request);
    }

    // =========================================
    // 1. ALLOCATION TRANSACTION ROLLBACK
    // =========================================

    @Test
    void allocationRollsBackWhenStudentSaveFails() {

        // Arrange: Create room and student.
        Room room = createRoom();
        Student student = createStudent();

        /*
         * Simulate a database failure when saving the student.
         *
         * First flush pending database changes.
         * Then throw an exception.
         *
         * This helps verify that Spring rolls back the
         * room occupancy update as well.
         */

        doAnswer(invocation -> {

            rooms.flush();

            throw new RuntimeException(
                    "Simulated student save failure"
            );

        }).when(students).save(any(Student.class));

        // Act and Assert: Allocation must fail.
        assertThrows(
                RuntimeException.class,
                () -> roomService.allocate(
                        room.getId(),
                        student.getId()
                )
        );

        // Verify the room occupancy was rolled back.
        Room persistedRoom = rooms.findById(room.getId())
                .orElseThrow();

        assertEquals(0, persistedRoom.getOccupied());

        // Verify the student still has no room.
        Student persistedStudent = students.findById(student.getId())
                .orElseThrow();

        assertNull(persistedStudent.getRoom());
    }

    // =========================================
    // 2. VACATING TRANSACTION ROLLBACK
    // =========================================

    @Test
    void vacatingRollsBackWhenStudentSaveFails() {

        // Arrange: Create room and student.
        Room room = createRoom();
        Student student = createStudent();

        // First allocate the student successfully.
        roomService.allocate(
                room.getId(),
                student.getId()
        );

        /*
         * At this point:
         * Room occupancy = 1
         * Student has a room.
         */

        // Simulate failure when saving the student.
        doAnswer(invocation -> {

            rooms.flush();

            throw new RuntimeException(
                    "Simulated student save failure"
            );

        }).when(students).save(any(Student.class));

        // Act and Assert: Vacating must fail.
        assertThrows(
                RuntimeException.class,
                () -> roomService.vacate(student.getId())
        );

        // Verify the occupancy decrease was rolled back.
        Room persistedRoom = rooms.findById(room.getId())
                .orElseThrow();

        assertEquals(1, persistedRoom.getOccupied());

        // Verify the student still has the original room.
        Student persistedStudent = students.findById(student.getId())
                .orElseThrow();

        assertNotNull(persistedStudent.getRoom());

        assertEquals(
                room.getId(),
                persistedStudent.getRoom().getId()
        );
    }
}
