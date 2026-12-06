package de.spricom.zaster2.repository;

import de.spricom.zaster2.entities.BitgetFinancialRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface BitgetFinancialRecordRepository extends JpaRepository<BitgetFinancialRecordEntity, Long>,
        JpaSpecificationExecutor<BitgetFinancialRecordEntity> {

    @Query("SELECT MAX(ts) FROM BitgetFinancialRecordEntity WHERE category = :category")
    Instant findMaxTs(@Param("category") String category);

    @Query("SELECT DISTINCT category FROM BitgetFinancialRecordEntity WHERE category IS NOT NULL ORDER BY category")
    List<String> findDistinctCategories();

    @Query("SELECT DISTINCT coin FROM BitgetFinancialRecordEntity WHERE coin IS NOT NULL ORDER BY coin")
    List<String> findDistinctCoins();

    @Query("SELECT DISTINCT type FROM BitgetFinancialRecordEntity WHERE type IS NOT NULL ORDER BY type")
    List<String> findDistinctTypes();
}
