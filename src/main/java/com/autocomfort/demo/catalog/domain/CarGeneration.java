package com.autocomfort.demo.catalog.domain;

/** Поколение модели. yearTo == null — выпускается до сих пор. */
public record CarGeneration(Long id, Long modelId, String name, int yearFrom, Integer yearTo) {

    public String years() {
        return yearFrom + "–" + (yearTo == null ? "н. в." : yearTo);
    }
}
