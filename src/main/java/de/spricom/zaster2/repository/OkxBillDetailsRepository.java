package de.spricom.zaster2.repository;

import de.spricom.zaster2.entities.OkxBillDetailsEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface OkxBillDetailsRepository extends JpaRepository<OkxBillDetailsEntity, Long>,
        JpaSpecificationExecutor<OkxBillDetailsEntity> {

    @Query("SELECT MAX(ts) FROM OkxBillDetailsEntity")
    Instant findMaxTs();

    @Query("SELECT MAX(billId) FROM OkxBillDetailsEntity")
    Long findMaxBillId();

    @Query("SELECT MAX(fillTime) FROM OkxBillDetailsEntity")
    Instant findMaxFillTime();

    @Query("SELECT DISTINCT ccy FROM OkxBillDetailsEntity WHERE ccy IS NOT NULL ORDER BY ccy")
    List<String> findDistinctCcys();

    @Query("SELECT DISTINCT type FROM OkxBillDetailsEntity WHERE type IS NOT NULL ORDER BY type")
    List<String> findDistinctTypes();

    @Query("SELECT DISTINCT subType FROM OkxBillDetailsEntity WHERE subType IS NOT NULL ORDER BY subType")
    List<String> findDistinctSubTypes();

    @Query("SELECT DISTINCT instType FROM OkxBillDetailsEntity WHERE instType IS NOT NULL ORDER BY instType")
    List<String> findDistinctInstTypes();
}
