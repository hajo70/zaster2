package de.spricom.zaster2.repository;

import de.spricom.zaster2.entities.BitgetTaxRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface BitgetTaxRecordRepository extends JpaRepository<BitgetTaxRecordEntity, Long>,
        JpaSpecificationExecutor<BitgetTaxRecordEntity> {

    @Query("SELECT MAX(ts) FROM BitgetTaxRecordEntity WHERE bizType = :bizType")
    Instant findMaxTs(@Param("bizType") String bizType);

    @Query("SELECT DISTINCT bizType FROM BitgetTaxRecordEntity WHERE bizType IS NOT NULL ORDER BY bizType")
    List<String> findDistinctBizTypes();

    @Query("SELECT DISTINCT coin FROM BitgetTaxRecordEntity WHERE coin IS NOT NULL ORDER BY coin")
    List<String> findDistinctCoins();

    @Query("SELECT DISTINCT type FROM BitgetTaxRecordEntity WHERE type IS NOT NULL ORDER BY type")
    List<String> findDistinctTypes();
}
