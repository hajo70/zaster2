package de.spricom.zaster2.repository;

import de.spricom.zaster2.entities.BitgetFinancialRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface BitgetFinancialRecordRepository extends JpaRepository<BitgetFinancialRecordEntity, Long> {

    @Query("SELECT MAX(ts) FROM BitgetFinancialRecordEntity WHERE category = :category")
    Instant findMaxTs(@Param("category") String category);
}
