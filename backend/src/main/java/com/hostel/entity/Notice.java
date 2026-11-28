
package com.hostel.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "notices")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Notice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Notice title is required")
    @Size(max = 150, message = "Title cannot exceed 150 characters")
    @Column(nullable = false, length = 150)
    private String title;

    @NotBlank(message = "Notice content is required")
    @Size(max = 2000, message = "Content cannot exceed 2000 characters")
    @Column(nullable = false, length = 2000)
    private String content;

    @Size(max = 150, message = "Posted by cannot exceed 150 characters")
    @Column(length = 150)
    private String postedBy;

    @Column(nullable = false, updatable = false)
    private LocalDateTime postedAt;

    @PrePersist
    protected void onCreate() {

        if (postedAt == null) {
            postedAt = LocalDateTime.now();
        }
    }
}
