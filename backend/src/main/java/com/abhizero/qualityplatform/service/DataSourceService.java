package com.abhizero.qualityplatform.service;

import com.abhizero.qualityplatform.entity.DataSourceProfile;
import com.abhizero.qualityplatform.repository.DataSourceProfileRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DataSourceService {

    private final DataSourceProfileRepository repository;

    public List<DataSourceProfile> findAll() {
        return repository.findByDeletedFalse();
    }

    public DataSourceProfile findById(UUID id) {
        return repository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException("DataSource not found: " + id));
    }

    public DataSourceProfile create(DataSourceProfile dataSource) {
        return repository.save(dataSource);
    }

    public DataSourceProfile update(UUID id, DataSourceProfile updated) {
        DataSourceProfile existing = findById(id);
        existing.setName(updated.getName());
        existing.setType(updated.getType());
        existing.setConnectionConfig(updated.getConnectionConfig());
        return repository.save(existing);
    }

    public void delete(UUID id) {
        DataSourceProfile existing = findById(id);
        existing.setDeleted(true);
        repository.save(existing);
    }
}
