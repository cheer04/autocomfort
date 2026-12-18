package com.autocomfort.demo.stock.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.autocomfort.demo.stock.domain.Supplier;
import com.autocomfort.demo.stock.repository.SupplierRepository;

@Service
public class SupplierService {

    private final SupplierRepository supplierRepository;

    public SupplierService(SupplierRepository supplierRepository) {
        this.supplierRepository = supplierRepository;
    }

    public List<Supplier> findAll() {
        return supplierRepository.findAll();
    }
}
