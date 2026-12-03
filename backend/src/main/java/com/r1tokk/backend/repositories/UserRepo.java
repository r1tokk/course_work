package com.r1tokk.backend.repositories;

import com.r1tokk.backend.entities.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepo extends JpaRepository<UserEntity, UUID> {
    Optional<UserEntity> findByEmail(String email);
    Optional<UserEntity> findByEmailIgnoreCase(String email);
    Optional<UserEntity> findByUsername(String username);
    Optional<UserEntity> findByUsernameIgnoreCase(String username);
    List<UserEntity> findTop50ByEmailContainingIgnoreCaseOrderByUsernameAsc(String emailPart);
    List<UserEntity> findTop50ByUsernameContainingIgnoreCaseOrderByUsernameAsc(String usernamePart);
}
