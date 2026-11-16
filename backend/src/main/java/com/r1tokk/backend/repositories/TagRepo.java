package com.r1tokk.backend.repositories;

import com.r1tokk.backend.entities.TagEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface TagRepo extends JpaRepository<TagEntity, Integer> {
    Optional<TagEntity> findByName(String name);
}