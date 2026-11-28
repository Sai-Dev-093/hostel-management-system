
package com.hostel.service;

import com.hostel.entity.Room;
import com.hostel.entity.Student;
import com.hostel.exception.ApiException;
import com.hostel.repository.RoomRepository;
import com.hostel.repository.StudentRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {

    @Mock
    private RoomRepository rooms;

    @Mock
    private StudentRepository students;

    @InjectMocks
    private RoomService svc;

    // =========================================
    // HELPER METHODS
    // =========================================

    private Room createRoom(int capacity, int occupied) {

        Room room = new Room();

        room.setId(1L);
        room.setRoomNumber("A-101");
        room.setCapacity(capacity);
        room.setOccupied(occupied);

        return room;
    }

    private Student createStudent() {

        Student student = new Student();

        student.setId(2L);
        student.setActive(true);

        return student;
    }

    // =========================================
    // 1. SUCCESSFUL ALLOCATION
    // =========================================

    @Test
    void allocateIncrementsOccupancy() {

        Room room = createRoom(2, 0);
        Student student = createStudent();

        when(students.findByIdForUpdate(2L))
                .thenReturn(Optional.of(student));

        when(rooms.findByIdForUpdate(1L))
                .thenReturn(Optional.of(room));

        when(rooms.save(any(Room.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        when(students.save(any(Student.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Student result = svc.allocate(1L, 2L);

        assertEquals(1, room.getOccupied());
        assertSame(room, result.getRoom());

        verify(rooms).save(room);
        verify(students).save(student);
    }

    // =========================================
    // 2. FULL ROOM REJECTION
    // =========================================

    @Test
    void fullRoomIsRejected() {

        Room room = createRoom(1, 1);
        Student student = createStudent();

        when(students.findByIdForUpdate(2L))
                .thenReturn(Optional.of(student));

        when(rooms.findByIdForUpdate(1L))
                .thenReturn(Optional.of(room));

        assertThrows(
                ApiException.class,
                () -> svc.allocate(1L, 2L)
        );

        assertEquals(1, room.getOccupied());

        verify(students, never()).save(any(Student.class));
        verify(rooms, never()).save(any(Room.class));
    }

    // =========================================
    // 3. INACTIVE STUDENT REJECTION
    // =========================================

    @Test
    void inactiveStudentCannotBeAllocated() {

        Student student = createStudent();
        student.setActive(false);

        when(students.findByIdForUpdate(2L))
                .thenReturn(Optional.of(student));

        assertThrows(
                ApiException.class,
                () -> svc.allocate(1L, 2L)
        );

        verifyNoInteractions(rooms);
    }

    // =========================================
    // 4. ALREADY ALLOCATED STUDENT
    // =========================================

    @Test
    void studentAlreadyHavingRoomCannotBeAllocatedAgain() {

        Room existingRoom = createRoom(2, 1);

        Student student = createStudent();
        student.setRoom(existingRoom);

        when(students.findByIdForUpdate(2L))
                .thenReturn(Optional.of(student));

        assertThrows(
                ApiException.class,
                () -> svc.allocate(1L, 2L)
        );

        verifyNoInteractions(rooms);
    }

    // =========================================
    // 5. MISSING ROOM
    // =========================================

    @Test
    void missingRoomIsRejected() {

        Student student = createStudent();

        when(students.findByIdForUpdate(2L))
                .thenReturn(Optional.of(student));

        when(rooms.findByIdForUpdate(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ApiException.class,
                () -> svc.allocate(1L, 2L)
        );
    }

    // =========================================
    // 6. NEGATIVE OCCUPANCY DURING ALLOCATION
    // =========================================

    @Test
    void negativeOccupancyIsRejectedDuringAllocation() {

        Room room = createRoom(2, -1);
        Student student = createStudent();

        when(students.findByIdForUpdate(2L))
                .thenReturn(Optional.of(student));

        when(rooms.findByIdForUpdate(1L))
                .thenReturn(Optional.of(room));

        assertThrows(
                ApiException.class,
                () -> svc.allocate(1L, 2L)
        );

        assertEquals(-1, room.getOccupied());

        verify(rooms, never()).save(any(Room.class));
        verify(students, never()).save(any(Student.class));
    }

    // =========================================
    // 7. OCCUPANCY EXCEEDS CAPACITY
    // =========================================

    @Test
    void occupancyGreaterThanCapacityIsRejectedDuringAllocation() {

        Room room = createRoom(2, 3);
        Student student = createStudent();

        when(students.findByIdForUpdate(2L))
                .thenReturn(Optional.of(student));

        when(rooms.findByIdForUpdate(1L))
                .thenReturn(Optional.of(room));

        assertThrows(
                ApiException.class,
                () -> svc.allocate(1L, 2L)
        );

        assertEquals(3, room.getOccupied());

        verify(rooms, never()).save(any(Room.class));
        verify(students, never()).save(any(Student.class));
    }

    // =========================================
    // 8. SUCCESSFUL VACATING
    // =========================================

    @Test
    void vacateDecreasesOccupancy() {

        Room room = createRoom(2, 1);

        Student student = createStudent();
        student.setRoom(room);

        when(students.findByIdForUpdate(2L))
                .thenReturn(Optional.of(student));

        when(rooms.findByIdForUpdate(1L))
                .thenReturn(Optional.of(room));

        when(rooms.save(any(Room.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        when(students.save(any(Student.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Student result = svc.vacate(2L);

        assertEquals(0, room.getOccupied());
        assertNull(result.getRoom());

        verify(rooms).save(room);
        verify(students).save(student);
    }

    // =========================================
    // 9. VACATING WITHOUT A ROOM
    // =========================================

    @Test
    void vacatingStudentWithoutRoomIsRejected() {

        Student student = createStudent();
        student.setRoom(null);

        when(students.findByIdForUpdate(2L))
                .thenReturn(Optional.of(student));

        assertThrows(
                ApiException.class,
                () -> svc.vacate(2L)
        );

        verifyNoInteractions(rooms);
    }

    // =========================================
    // 10. NEGATIVE OCCUPANCY DURING VACATING
    // =========================================

    @Test
    void negativeOccupancyIsRejectedDuringVacating() {

        Room room = createRoom(2, -1);

        Student student = createStudent();
        student.setRoom(room);

        when(students.findByIdForUpdate(2L))
                .thenReturn(Optional.of(student));

        when(rooms.findByIdForUpdate(1L))
                .thenReturn(Optional.of(room));

        assertThrows(
                ApiException.class,
                () -> svc.vacate(2L)
        );

        assertEquals(-1, room.getOccupied());

        verify(rooms, never()).save(any(Room.class));
        verify(students, never()).save(any(Student.class));
    }

    // =========================================
    // 11. OCCUPANCY GREATER THAN CAPACITY
    // =========================================

    @Test
    void occupancyGreaterThanCapacityIsRejectedDuringVacating() {

        Room room = createRoom(2, 3);

        Student student = createStudent();
        student.setRoom(room);

        when(students.findByIdForUpdate(2L))
                .thenReturn(Optional.of(student));

        when(rooms.findByIdForUpdate(1L))
                .thenReturn(Optional.of(room));

        assertThrows(
                ApiException.class,
                () -> svc.vacate(2L)
        );

        assertEquals(3, room.getOccupied());

        verify(rooms, never()).save(any(Room.class));
        verify(students, never()).save(any(Student.class));
    }

    // =========================================
    // 12. ZERO OCCUPANCY DURING VACATING
    // =========================================

    @Test
    void zeroOccupancyIsRejectedDuringVacating() {

        Room room = createRoom(2, 0);

        Student student = createStudent();
        student.setRoom(room);

        when(students.findByIdForUpdate(2L))
                .thenReturn(Optional.of(student));

        when(rooms.findByIdForUpdate(1L))
                .thenReturn(Optional.of(room));

        assertThrows(
                ApiException.class,
                () -> svc.vacate(2L)
        );

        assertEquals(0, room.getOccupied());

        verify(rooms, never()).save(any(Room.class));
        verify(students, never()).save(any(Student.class));
    }
}
