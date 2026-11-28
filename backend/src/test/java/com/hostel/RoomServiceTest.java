
package com.hostel;

import com.hostel.entity.Room;
import com.hostel.entity.Student;
import com.hostel.exception.ApiException;
import com.hostel.repository.RoomRepository;
import com.hostel.repository.StudentRepository;
import com.hostel.service.RoomService;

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

    @Test
    void allocateIncrementsOccupancy() {

        Room room = new Room();
        room.setId(1L);
        room.setRoomNumber("A-101");
        room.setCapacity(2);
        room.setOccupied(0);

        Student student = new Student();
        student.setId(2L);
        student.setActive(true);

        when(students.findByIdForUpdate(2L))
                .thenReturn(Optional.of(student));

        when(rooms.findByIdForUpdate(1L))
                .thenReturn(Optional.of(room));

        when(rooms.save(any(Room.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(students.save(any(Student.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Student result = svc.allocate(1L, 2L);

        assertEquals(1, room.getOccupied());
        assertSame(room, result.getRoom());

        verify(rooms).save(room);
        verify(students).save(student);
    }

    @Test
    void fullRoomIsRejected() {

        Room room = new Room();
        room.setId(1L);
        room.setCapacity(1);
        room.setOccupied(1);

        Student student = new Student();
        student.setId(2L);
        student.setActive(true);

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

    @Test
    void inactiveStudentCannotBeAllocated() {

        Student student = new Student();
        student.setId(2L);
        student.setActive(false);

        when(students.findByIdForUpdate(2L))
                .thenReturn(Optional.of(student));

        assertThrows(
                ApiException.class,
                () -> svc.allocate(1L, 2L)
        );

        verifyNoInteractions(rooms);
    }

    @Test
    void studentAlreadyHavingRoomCannotBeAllocatedAgain() {

        Room existingRoom = new Room();
        existingRoom.setId(10L);

        Student student = new Student();
        student.setId(2L);
        student.setActive(true);
        student.setRoom(existingRoom);

        when(students.findByIdForUpdate(2L))
                .thenReturn(Optional.of(student));

        assertThrows(
                ApiException.class,
                () -> svc.allocate(1L, 2L)
        );

        verifyNoInteractions(rooms);
    }

    @Test
    void missingRoomIsRejected() {

        Student student = new Student();
        student.setId(2L);
        student.setActive(true);

        when(students.findByIdForUpdate(2L))
                .thenReturn(Optional.of(student));

        when(rooms.findByIdForUpdate(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ApiException.class,
                () -> svc.allocate(1L, 2L)
        );
    }

    @Test
    void vacateDecreasesOccupancy() {

        Room room = new Room();
        room.setId(1L);
        room.setRoomNumber("A-101");
        room.setCapacity(2);
        room.setOccupied(1);

        Student student = new Student();
        student.setId(2L);
        student.setRoom(room);

        when(students.findByIdForUpdate(2L))
                .thenReturn(Optional.of(student));

        when(rooms.findByIdForUpdate(1L))
                .thenReturn(Optional.of(room));

        when(rooms.save(any(Room.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(students.save(any(Student.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Student result = svc.vacate(2L);

        assertEquals(0, room.getOccupied());
        assertNull(result.getRoom());

        verify(rooms).save(room);
        verify(students).save(student);
    }

    @Test
    void vacatingStudentWithoutRoomIsRejected() {

        Student student = new Student();
        student.setId(2L);
        student.setRoom(null);

        when(students.findByIdForUpdate(2L))
                .thenReturn(Optional.of(student));

        assertThrows(
                ApiException.class,
                () -> svc.vacate(2L)
        );

        verifyNoInteractions(rooms);
    }
}
