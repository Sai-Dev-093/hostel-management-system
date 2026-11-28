
package com.hostel.repository;

import com.hostel.entity.Student;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {

    @Query("""
        SELECT s FROM Student s
        WHERE s.active = true
        AND (
            LOWER(s.name) LIKE LOWER(CONCAT('%', :q, '%'))
            OR LOWER(s.email) LIKE LOWER(CONCAT('%', :q, '%'))
        )
        """)
    Page<Student> search(
            @Param("q") String query,
            Pageable pageable
    );

    Optional<Student> findByUserUsername(String username);

    boolean existsByEmail(String email);

    long countByActiveTrue();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Student s WHERE s.id = :id")
    Optional<Student> findByIdForUpdate(@Param("id") Long id);
}
