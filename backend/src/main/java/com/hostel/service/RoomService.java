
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

            throw ApiException.bad("Room number is required");
        }

        if (room.getCapacity() <= 0) {

            throw ApiException.bad(
                    "Room capacity must be greater than zero"
            );
        }

        room.setId(null);
        room.setRoomNumber(room.getRoomNumber().trim());
        room.setOccupied(0);

        Room savedRoom = rooms.save(room);

        log.info("Room created: {}", savedRoom.getRoomNumber());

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

        // First lock and find the student.
        Student student = students.findByIdForUpdate(studentId)
                .filter(Student::isActive)
                .orElseThrow(() ->
                        ApiException.notFound("Active student")
                );

        // Check whether the student already has a room
        // BEFORE accessing the RoomRepository.
        if (student.getRoom() != null) {

            throw ApiException.bad(
                    "Student already has a room"
            );
        }

        // Now lock and find the requested room.
        Room room = rooms.findByIdForUpdate(roomId)
                .orElseThrow(() ->
                        ApiException.notFound("Room")
                );

        // Validate room capacity.
        if (room.getCapacity() <= 0) {

            throw ApiException.bad(
                    "Room has an invalid capacity"
            );
        }

        if (room.getOccupied() >= room.getCapacity()) {

            throw ApiException.bad("Room is full");
        }

        // Update room occupancy.
        room.setOccupied(room.getOccupied() + 1);

        // Establish the student-room relationship.
        student.setRoom(room);

        // Save both changes in the same transaction.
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

        // Lock and find student.
        Student student = students.findByIdForUpdate(studentId)
                .orElseThrow(() ->
                        ApiException.notFound("Student")
                );

        Room room = student.getRoom();

        if (room == null) {

            throw ApiException.bad("Student has no room");
        }

        // Lock the student's current room.
        room = rooms.findByIdForUpdate(room.getId())
                .orElseThrow(() ->
                        ApiException.notFound("Room")
                );

        if (room.getOccupied() <= 0) {

            throw ApiException.bad(
                    "Room occupancy data is inconsistent"
            );
        }

        // Decrease room occupancy.
        room.setOccupied(room.getOccupied() - 1);

        // Remove room from student.
        student.setRoom(null);

        // Save both changes.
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
