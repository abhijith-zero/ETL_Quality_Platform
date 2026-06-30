package com.abhizero.qualityplatform.repository;

import com.abhizero.qualityplatform.entity.DataSourceProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DataSourceProfileRepository extends JpaRepository<DataSourceProfile, UUID> {

    List<DataSourceProfile> findByDeletedFalse();

    Optional<DataSourceProfile> findByIdAndDeletedFalse(UUID id);
}
