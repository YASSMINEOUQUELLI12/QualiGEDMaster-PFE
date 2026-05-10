package com.qualiged.auth.repository;

import com.qualiged.auth.entity.User;
import com.qualiged.auth.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    List<User> findByPendingApprovalTrue();
    List<User> findByActiveFalseAndPendingApprovalTrue();
    List<User> findByRole(Role role);
}
