package com.autocomfort.demo.catalog.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.autocomfort.demo.catalog.domain.CarGeneration;
import com.autocomfort.demo.catalog.domain.CarMake;
import com.autocomfort.demo.catalog.domain.CarModel;
import com.autocomfort.demo.catalog.domain.GenerationOption;
import com.autocomfort.demo.catalog.repository.CarRepository;

/** Справочник автомобилей для подбора запчастей (UC-02). */
@Service
public class CarService {

    private final CarRepository carRepository;

    public CarService(CarRepository carRepository) {
        this.carRepository = carRepository;
    }

    public List<CarMake> makes() {
        return carRepository.makes();
    }

    public List<CarModel> models(Long makeId) {
        return makeId == null ? List.of() : carRepository.models(makeId);
    }

    public List<CarGeneration> generations(Long modelId) {
        return modelId == null ? List.of() : carRepository.generations(modelId);
    }

    public List<GenerationOption> generationOptions() {
        return carRepository.generationOptions();
    }
}
