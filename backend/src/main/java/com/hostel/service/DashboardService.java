
package com.hostel.service;

import com.hostel.dto.Dtos.DashboardDto;
import com.hostel.entity.Complaint;
import com.hostel.entity.Payment;
import com.hostel.repository.ComplaintRepository;
import com.hostel.repository.PaymentRepository;
import com.hostel.repository.RoomRepository;
import com.hostel.repository.StudentRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class DashboardService {

    private final StudentRepository students;
    private final RoomRepository rooms;
    private final ComplaintRepository complaints;
    private final PaymentRepository payments;

    @Transactional(readOnly = true)
    public DashboardDto stats() {

        long totalCapacity = rooms.totalCapacity();
        long occupiedBeds = rooms.totalOccupied();

        long availableBeds = totalCapacity - occupiedBeds;

        if (occupiedBeds < 0 || availableBeds < 0) {
            log.error(
                    "Invalid room occupancy data. Capacity: {}, Occupied: {}",
                    totalCapacity,
                    occupiedBeds
            );

            throw new IllegalStateException(
                    "Room occupancy data is inconsistent"
            );
        }

        return new DashboardDto(
                students.countByActiveTrue(),
                rooms.count(),
                occupiedBeds,
                availableBeds,
                complaints.countByStatus(Complaint.Status.OPEN),
                payments.countByStatus(Payment.Status.PENDING)
        );
    }
}
