
package com.hostel.controller;

import com.hostel.entity.Room;
import com.hostel.entity.Student;
import com.hostel.service.RoomService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final RoomService svc;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Room create(
            @Valid @RequestBody Room room
    ) {
        return svc.create(room);
    }

    @GetMapping
    public List<Room> all() {
        return svc.all();
    }

    @PostMapping("/{roomId}/allocate/{studentId}")
    public Student allocate(
            @PathVariable Long roomId,
            @PathVariable Long studentId
    ) {
        return svc.allocate(roomId, studentId);
    }

    @PostMapping("/vacate/{studentId}")
    public Student vacate(
            @PathVariable Long studentId
    ) {
        return svc.vacate(studentId);
    }
}
