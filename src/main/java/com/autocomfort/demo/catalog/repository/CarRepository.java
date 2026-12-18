package com.autocomfort.demo.catalog.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.autocomfort.demo.catalog.domain.CarGeneration;
import com.autocomfort.demo.catalog.domain.CarMake;
import com.autocomfort.demo.catalog.domain.CarModel;
import com.autocomfort.demo.catalog.domain.GenerationOption;

/** Марки, модели, поколения и привязка «товар ↔ поколение» (UC-02, UC-05). */
@Repository
public class CarRepository {

    private final JdbcClient jdbc;

    public CarRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<CarMake> makes() {
        return jdbc.sql("SELECT id, name FROM car_make ORDER BY name").query(CarMake.class).list();
    }

    public List<CarModel> models(Long makeId) {
        return jdbc.sql("SELECT id, make_id, name FROM car_model WHERE make_id = :makeId ORDER BY name")
                .param("makeId", makeId)
                .query(CarModel.class)
                .list();
    }

    public List<CarGeneration> generations(Long modelId) {
        return jdbc.sql("""
                SELECT id, model_id, name, year_from, year_to
                FROM car_generation
                WHERE model_id = :modelId
                ORDER BY year_from
                """)
                .param("modelId", modelId)
                .query(CarGeneration.class)
                .list();
    }

    /** Все поколения одной строкой «марка модель поколение (годы)» — для списка в карточке товара. */
    public List<GenerationOption> generationOptions() {
        return jdbc.sql("""
                SELECT g.id,
                       mk.name || ' ' || m.name || ' ' || g.name || ' ('
                           || g.year_from || '–' || COALESCE(g.year_to::text, 'н. в.') || ')' AS label
                FROM car_generation g
                JOIN car_model m ON m.id = g.model_id
                JOIN car_make mk ON mk.id = m.make_id
                ORDER BY mk.name, m.name, g.year_from
                """)
                .query(GenerationOption.class)
                .list();
    }

    public List<Long> compatibleGenerationIds(Long productId) {
        return jdbc.sql("SELECT car_generation_id FROM product_compatibility WHERE product_id = :productId")
                .param("productId", productId)
                .query(Long.class)
                .list();
    }

    /** Подписи поколений, к которым подходит товар (для карточки). */
    public List<String> compatibilityLabels(Long productId) {
        return jdbc.sql("""
                SELECT mk.name || ' ' || m.name || ' ' || g.name || ' ('
                           || g.year_from || '–' || COALESCE(g.year_to::text, 'н. в.') || ')'
                FROM product_compatibility pc
                JOIN car_generation g ON g.id = pc.car_generation_id
                JOIN car_model m      ON m.id = g.model_id
                JOIN car_make mk      ON mk.id = m.make_id
                WHERE pc.product_id = :productId
                ORDER BY mk.name, m.name, g.year_from
                """)
                .param("productId", productId)
                .query(String.class)
                .list();
    }

    /** Заменить список совместимости целиком: проще и надёжнее, чем вычислять разницу. */
    public void replaceCompatibility(Long productId, Collection<Long> generationIds) {
        jdbc.sql("DELETE FROM product_compatibility WHERE product_id = :productId")
                .param("productId", productId)
                .update();
        for (Long generationId : generationIds) {
            jdbc.sql("INSERT INTO product_compatibility (product_id, car_generation_id) VALUES (:p, :g)")
                    .param("p", productId)
                    .param("g", generationId)
                    .update();
        }
    }
}
