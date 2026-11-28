
package com.hostel;

import com.hostel.dto.Dtos.DashboardDto;

import com.hostel.entity.Complaint;
import com.hostel.entity.Payment;

import com.hostel.repository.ComplaintRepository;
import com.hostel.repository.PaymentRepository;
import com.hostel.repository.RoomRepository;
import com.hostel.repository.StudentRepository;

import com.hostel.service.DashboardService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private StudentRepository students;

    @Mock
    private RoomRepository rooms;

    @Mock
    private ComplaintRepository complaints;

    @Mock
    private PaymentRepository payments;

    @InjectMocks
    private DashboardService dashboardService;


    // =========================================
    // 1. SUCCESSFUL DASHBOARD CALCULATION
    // =========================================

    @Test
    void dashboardStatsCalculatedSuccessfully() {

        when(students.countByActiveTrue())
                .thenReturn(2L);

        when(rooms.count())
                .thenReturn(1L);

        when(rooms.totalCapacity())
                .thenReturn(2L);

        when(rooms.totalOccupied())
                .thenReturn(2L);

        when(complaints.countByStatus(Complaint.Status.OPEN))
                .thenReturn(0L);

        when(payments.countByStatus(Payment.Status.PENDING))
                .thenReturn(0L);

        DashboardDto result = dashboardService.stats();

        assertNotNull(result);

        assertEquals(2L, result.totalStudents());
        assertEquals(1L, result.totalRooms());
        assertEquals(2L, result.occupiedBeds());
        assertEquals(0L, result.availableBeds());
        assertEquals(0L, result.openComplaints());
        assertEquals(0L, result.pendingPayments());

        verify(students).countByActiveTrue();
        verify(rooms).count();
        verify(rooms).totalCapacity();
        verify(rooms).totalOccupied();

        verify(complaints)
                .countByStatus(Complaint.Status.OPEN);

        verify(payments)
                .countByStatus(Payment.Status.PENDING);
    }


    // =========================================
    // 2. DASHBOARD WITH AVAILABLE BEDS
    // =========================================

    @Test
    void dashboardCalculatesAvailableBedsCorrectly() {

        when(students.countByActiveTrue())
                .thenReturn(5L);

        when(rooms.count())
                .thenReturn(3L);

        when(rooms.totalCapacity())
                .thenReturn(10L);

        when(rooms.totalOccupied())
                .thenReturn(6L);

        when(complaints.countByStatus(Complaint.Status.OPEN))
                .thenReturn(2L);

        when(payments.countByStatus(Payment.Status.PENDING))
                .thenReturn(3L);

        DashboardDto result = dashboardService.stats();

        assertEquals(5L, result.totalStudents());
        assertEquals(3L, result.totalRooms());
        assertEquals(6L, result.occupiedBeds());
        assertEquals(4L, result.availableBeds());
        assertEquals(2L, result.openComplaints());
        assertEquals(3L, result.pendingPayments());
    }


    // =========================================
    // 3. NEGATIVE OCCUPANCY REJECTED
    // =========================================

    @Test
    void negativeOccupiedBedsRejected() {

        when(rooms.totalCapacity())
                .thenReturn(10L);

        when(rooms.totalOccupied())
                .thenReturn(-1L);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> dashboardService.stats()
        );

        assertEquals(
                "Room occupancy data is inconsistent",
                exception.getMessage()
        );

        verify(rooms).totalCapacity();
        verify(rooms).totalOccupied();

        verifyNoInteractions(
                students,
                complaints,
                payments
        );
    }


    // =========================================
    // 4. OCCUPANCY GREATER THAN CAPACITY REJECTED
    // =========================================

    @Test
    void occupiedBedsGreaterThanCapacityRejected() {

        when(rooms.totalCapacity())
                .thenReturn(2L);

        when(rooms.totalOccupied())
                .thenReturn(3L);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> dashboardService.stats()
        );

        assertEquals(
                "Room occupancy data is inconsistent",
                exception.getMessage()
        );

        verify(rooms).totalCapacity();
        verify(rooms).totalOccupied();

        verifyNoInteractions(
                students,
                complaints,
                payments
        );
    }

}
