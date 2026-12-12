package de.spricom.zaster2.repository;

import de.spricom.zaster2.entities.OkxFuturePositionEntity;
import de.spricom.zaster2.entities.OkxFuturePositionId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface OkxFuturePositionRepository extends JpaRepository<OkxFuturePositionEntity, OkxFuturePositionId> {

    @Query("SELECT MAX(updatedAt) FROM OkxFuturePositionEntity WHERE instType = :instType")
    Instant findMaxUpdatedAt(@Param("instType") String instType);
}
