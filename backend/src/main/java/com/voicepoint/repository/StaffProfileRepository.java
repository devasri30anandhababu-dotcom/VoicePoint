package com.voicepoint.repository;

import com.voicepoint.entity.StaffProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface StaffProfileRepository extends JpaRepository<StaffProfile, Long> {
    Optional<StaffProfile> findByUserId(Long userId);
    Optional<StaffProfile> findByEmployeeCodeIgnoreCase(String employeeCode);
    List<StaffProfile> findByDepartmentIdAndActiveTrue(Long departmentId);

    @Query("SELECT sp FROM StaffProfile sp JOIN FETCH sp.user JOIN FETCH sp.department ORDER BY sp.user.fullName ASC")
    List<StaffProfile> findAllWithDetails();

    @Query("SELECT sp FROM StaffProfile sp JOIN FETCH sp.user JOIN FETCH sp.department WHERE sp.active = true AND sp.user.active = true ORDER BY sp.user.fullName ASC")
    List<StaffProfile> findActiveWithDetails();
}
