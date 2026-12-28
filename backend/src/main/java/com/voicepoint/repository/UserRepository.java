package com.voicepoint.repository;

import com.voicepoint.entity.Role;
import com.voicepoint.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<User> findByRoleOrderByFullNameAsc(Role role);
    List<User> findByRoleAndActiveTrueOrderByFullNameAsc(Role role);
    List<User> findByRoleAndStudentDepartmentIdAndActiveTrueOrderByFullNameAsc(Role role, Long departmentId);
    List<User> findByRoleOrderByCreatedAtDesc(Role role);
    List<User> findByRoleAndCreatedByIdOrderByCreatedAtDesc(Role role, Long createdById);
    List<User> findAllByOrderByCreatedAtDesc();
}
