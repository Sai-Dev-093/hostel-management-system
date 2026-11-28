
package com.hostel.service;

import com.hostel.entity.Room;
import com.hostel.entity.Student;
import com.hostel.exception.ApiException;
import com.hostel.repository.RoomRepository;
import com.hostel.repository.StudentRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class RoomService {

    private final RoomRepository rooms;
    private final StudentRepository students;

    // =========================================
    // 1. CREATE ROOM
    // =========================================

    @Transactional
    public Room create(Room room) {

        if (room == null ||
                !StringUtils.hasText(room.getRoomNumber())) {

            throw ApiException.bad(
                    "Room number is required"
            );
        }

        if (room.getCapacity() <= 0) {

            throw ApiException.bad(
                    "Room capacity must be greater than zero"
            );
        }

        // Always initialize a new room with zero occupancy.
        room.setId(null);
        room.setRoomNumber(room.getRoomNumber().trim());
        room.setOccupied(0);

        Room savedRoom = rooms.save(room);

        log.info(
                "Room created: {}",
                savedRoom.getRoomNumber()
        );

        return savedRoom;
    }

    // =========================================
    // 2. GET ALL ROOMS
    // =========================================

    @Transactional(readOnly = true)
    public List<Room> all() {

        return rooms.findAll();
    }

    // =========================================
    // 3. ALLOCATE ROOM TO STUDENT
    // =========================================

    @Transactional
    public Student allocate(Long roomId, Long studentId) {

        // Step 1: Lock and find the student.
        Student student = students.findByIdForUpdate(studentId)
                .filter(Student::isActive)
                .orElseThrow(() ->
                        ApiException.notFound("Active student")
                );

        // Step 2: Check whether the student already has a room.
        if (student.getRoom() != null) {

            throw ApiException.bad(
                    "Student already has a room"
            );
        }

        // Step 3: Lock and find the requested room.
        Room room = rooms.findByIdForUpdate(roomId)
                .orElseThrow(() ->
                        ApiException.notFound("Room")
                );

        // Step 4: Validate room capacity.
        if (room.getCapacity() <= 0) {

            throw ApiException.bad(
                    "Room has an invalid capacity"
            );
        }

        // Step 5: Check occupancy consistency.
        if (room.getOccupied() < 0 ||
                room.getOccupied() > room.getCapacity()) {

            throw ApiException.bad(
                    "Room occupancy data is inconsistent"
            );
        }

        // Step 6: Check whether the room is full.
        if (room.getOccupied() == room.getCapacity()) {

            throw ApiException.bad(
                    "Room is full"
            );
        }

        // Step 7: Increase room occupancy.
        room.setOccupied(room.getOccupied() + 1);

        // Step 8: Assign room to student.
        student.setRoom(room);

        // Step 9: Save both changes in the same transaction.
        rooms.save(room);
        students.save(student);

        log.info(
                "Student {} allocated to room {}",
                studentId,
                room.getRoomNumber()
        );

        return student;
    }

    // =========================================
    // 4. VACATE ROOM
    // =========================================

    @Transactional
    public Student vacate(Long studentId) {

        // Step 1: Lock and find the student.
        Student student = students.findByIdForUpdate(studentId)
                .orElseThrow(() ->
                        ApiException.notFound("Student")
                );

        // Step 2: Get the student's current room.
        Room room = student.getRoom();

        if (room == null) {

            throw ApiException.bad(
                    "Student has no room"
            );
        }

        // Step 3: Lock the student's current room.
        room = rooms.findByIdForUpdate(room.getId())
                .orElseThrow(() ->
                        ApiException.notFound("Room")
                );

        // Step 4: Validate room capacity.
        if (room.getCapacity() <= 0) {

            throw ApiException.bad(
                    "Room has an invalid capacity"
            );
        }

        // Step 5: Check occupancy consistency.
        if (room.getOccupied() < 0 ||
                room.getOccupied() > room.getCapacity()) {

            throw ApiException.bad(
                    "Room occupancy data is inconsistent"
            );
        }

        // Step 6: Check whether occupancy can be decreased.
        if (room.getOccupied() == 0) {

            throw ApiException.bad(
                    "Room occupancy data is inconsistent"
            );
        }

        // Step 7: Decrease room occupancy.
        room.setOccupied(room.getOccupied() - 1);

        // Step 8: Remove room from student.
        student.setRoom(null);

        // Step 9: Save both changes in the same transaction.
        rooms.save(room);
        students.save(student);

        log.info(
                "Student {} vacated room {}",
                studentId,
                room.getRoomNumber()
        );

        return student;
    }
}
