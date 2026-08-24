package com.bugai.repository;

import com.bugai.auth.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RepositoryEntityRepository extends JpaRepository<RepositoryEntity, UUID> {
    List<RepositoryEntity> findByUser(User user);
    List<RepositoryEntity> findByIsDemoTrue();
}
