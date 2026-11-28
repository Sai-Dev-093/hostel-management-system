
package com.hostel.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Entity
@Table(name = "rooms")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Room number is required")
    @Column(unique = true, nullable = false, length = 20)
    private String roomNumber;

    @Min(value = 1, message = "Room capacity must be at least 1")
    @Column(nullable = false)
    private int capacity;

    @Min(value = 0, message = "Occupied count cannot be negative")
    @Column(nullable = false)
    private int occupied = 0;

    @AssertTrue(message = "Occupied students cannot exceed room capacity")
    public boolean isOccupancyValid() {
        return occupied <= capacity;
    }
}
