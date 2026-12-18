package com.autocomfort.demo.catalog.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.autocomfort.demo.catalog.domain.Brand;
import com.autocomfort.demo.catalog.domain.Category;
import com.autocomfort.demo.catalog.domain.Unit;
import com.autocomfort.demo.catalog.repository.ReferenceRepository;

@Service
public class ReferenceService {

    private final ReferenceRepository referenceRepository;

    public ReferenceService(ReferenceRepository referenceRepository) {
        this.referenceRepository = referenceRepository;
    }

    public List<Category> categories() {
        return referenceRepository.categories();
    }

    public List<Brand> brands() {
        return referenceRepository.brands();
    }

    public List<Unit> units() {
        return referenceRepository.units();
    }
}
