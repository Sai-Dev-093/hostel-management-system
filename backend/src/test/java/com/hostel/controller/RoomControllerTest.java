
package com.hostel.controller;

import com.hostel.entity.Room;
import com.hostel.entity.Student;

import com.hostel.repository.UserRepository;
import com.hostel.security.JwtUtil;
import com.hostel.security.SecurityConfig;

import com.hostel.service.RoomService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import static org.springframework.security.test.web.servlet.request
        .SecurityMockMvcRequestPostProcessors.user;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = RoomController.class,
        properties = {
                "app.cors.allowed-origins=http://localhost:5500"
        }
)
@Import(SecurityConfig.class)
class RoomControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RoomService roomService;

    // Dependencies required by the JWT filter
    @MockBean
    private JwtUtil jwtUtil;

    @MockBean
    private UserRepository userRepository;


    // =========================================
    // HELPER: SAMPLE ROOM
    // =========================================

    private Room sampleRoom() {

        return new Room(
                1L,
                "A-101",
                2,
                1
        );
    }


    // =========================================
    // HELPER: SAMPLE STUDENT
    // =========================================

    private Student sampleStudent() {

        Student student = new Student();

        student.setId(1L);
        student.setName("Test Student");
        student.setEmail("student@example.com");
        student.setPhone("9876543210");
        student.setCourse("CSE");
        student.setActive(true);

        return student;
    }


    // =========================================
    // TEST 1: GET ALL ROOMS
    // =========================================

    @Test
    void getAllRoomsReturns200() throws Exception {

        when(roomService.all())
                .thenReturn(List.of(sampleRoom()));

        mockMvc.perform(
                        get("/api/rooms")
                                .with(user("admin").roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].roomNumber").value("A-101"))
                .andExpect(jsonPath("$[0].capacity").value(2))
                .andExpect(jsonPath("$[0].occupied").value(1));

        verify(roomService).all();
    }


    // =========================================
    // TEST 2: CREATE ROOM
    // =========================================

    @Test
    void createRoomReturns201() throws Exception {

        when(roomService.create(any(Room.class)))
                .thenReturn(sampleRoom());

        mockMvc.perform(
                        post("/api/rooms")
                                .with(user("admin").roles("ADMIN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "roomNumber": "A-101",
                                            "capacity": 2,
                                            "occupied": 0
                                        }
                                        """)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roomNumber").value("A-101"))
                .andExpect(jsonPath("$.capacity").value(2));

        verify(roomService).create(any(Room.class));
    }


    // =========================================
    // TEST 3: WARDEN CAN CREATE ROOM
    // =========================================

    @Test
    void wardenCanCreateRoom() throws Exception {

        when(roomService.create(any(Room.class)))
                .thenReturn(sampleRoom());

        mockMvc.perform(
                        post("/api/rooms")
                                .with(user("warden").roles("WARDEN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "roomNumber": "A-101",
                                            "capacity": 2,
                                            "occupied": 0
                                        }
                                        """)
                )
                .andExpect(status().isCreated());

        verify(roomService).create(any(Room.class));
    }


    // =========================================
    // TEST 4: INVALID ROOM REQUEST
    // =========================================

    @Test
    void invalidRoomRequestReturns400() throws Exception {

        mockMvc.perform(
                        post("/api/rooms")
                                .with(user("admin").roles("ADMIN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "roomNumber": "",
                                            "capacity": 0,
                                            "occupied": 0
                                        }
                                        """)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(roomService);
    }


    // =========================================
    // TEST 5: ALLOCATE ROOM TO STUDENT
    // =========================================

    @Test
    void allocateRoomReturns200() throws Exception {

        Room room = sampleRoom();

        Student student = sampleStudent();
        student.setRoom(room);

        when(roomService.allocate(1L, 1L))
                .thenReturn(student);

        mockMvc.perform(
                        post("/api/rooms/1/allocate/1")
                                .with(user("admin").roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test Student"))
                .andExpect(jsonPath("$.email")
                        .value("student@example.com"))
                .andExpect(jsonPath("$.room.roomNumber")
                        .value("A-101"));

        verify(roomService).allocate(1L, 1L);
    }


    // =========================================
    // TEST 6: WARDEN CAN ALLOCATE ROOM
    // =========================================

    @Test
    void wardenCanAllocateRoom() throws Exception {

        Student student = sampleStudent();
        student.setRoom(sampleRoom());

        when(roomService.allocate(1L, 1L))
                .thenReturn(student);

        mockMvc.perform(
                        post("/api/rooms/1/allocate/1")
                                .with(user("warden").roles("WARDEN"))
                )
                .andExpect(status().isOk());

        verify(roomService).allocate(1L, 1L);
    }


    // =========================================
    // TEST 7: VACATE ROOM
    // =========================================

    @Test
    void vacateRoomReturns200() throws Exception {

        Student student = sampleStudent();

        when(roomService.vacate(1L))
                .thenReturn(student);

        mockMvc.perform(
                        post("/api/rooms/vacate/1")
                                .with(user("admin").roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test Student"));

        verify(roomService).vacate(1L);
    }


    // =========================================
    // TEST 8: STUDENT CANNOT ACCESS ROOM API
    // =========================================

    @Test
    void studentCannotAccessRoomApi() throws Exception {

        mockMvc.perform(
                        get("/api/rooms")
                                .with(user("student").roles("STUDENT"))
                )
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(roomService);
    }


    // =========================================
    // TEST 9: UNAUTHENTICATED USER CANNOT ACCESS ROOMS
    // =========================================

    @Test
    void unauthenticatedUserCannotAccessRooms()
            throws Exception {

        mockMvc.perform(
                        get("/api/rooms")
                )
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ));

        verifyNoInteractions(roomService);
    }

}
