package de.spricom.zaster2.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * History of OKX future (instType FUTURES) positions, imported from GET /api/v5/account/positions-history.
 * OKX updates a position record on every partial close, so a row is overwritten when the position changes.
 */
@Entity
@Table(name = "okx_future_position")
@IdClass(OkxFuturePositionId.class)
@Getter
@Setter
@ToString
public class OkxFuturePositionEntity {

    @Id
    private Long posId;

    /** OKX {@code cTime} */
    @Id
    @Column(columnDefinition = "DATETIME(3)", nullable = false)
    private Instant createdAt;

    /** OKX {@code uTime}; with milliseconds, because the incremental import pages by it. */
    @Column(columnDefinition = "DATETIME(3)", nullable = false)
    private Instant updatedAt;

    @Column(length = 20)
    private String instType;

    @Column(length = 50)
    private String instId;

    @Column(length = 20)
    private String uly;

    @Column(length = 20)
    private String ccy;

    @Column(length = 10)
    private String mgnMode;

    @Column(length = 10)
    private String posSide;

    @Column(length = 10)
    private String direction;

    @Column(precision = 10, scale = 2)
    private BigDecimal lever;

    /** Type of the latest close: 1 partially closed, 2 closed all, 3 liquidation, 4 partial liquidation,
     * 5 ADL (not fully closed), 6 ADL (fully closed) */
    @Column(length = 2)
    private String type;

    @Column(precision = 30, scale = 16)
    private BigDecimal openAvgPx;

    @Column(precision = 30, scale = 16)
    private BigDecimal nonSettleAvgPx;

    @Column(precision = 30, scale = 16)
    private BigDecimal closeAvgPx;

    @Column(precision = 30, scale = 16)
    private BigDecimal openMaxPos;

    @Column(precision = 30, scale = 16)
    private BigDecimal closeTotalPos;

    /** pnl + fee + fundingFee + liqPenalty + settledPnl */
    @Column(precision = 30, scale = 16)
    private BigDecimal realizedPnl;

    @Column(precision = 30, scale = 16)
    private BigDecimal settledPnl;

    @Column(precision = 30, scale = 16)
    private BigDecimal pnlRatio;

    @Column(precision = 30, scale = 16)
    private BigDecimal fee;

    @Column(precision = 30, scale = 16)
    private BigDecimal fundingFee;

    @Column(precision = 30, scale = 16)
    private BigDecimal liqPenalty;

    /** PnL excluding fees */
    @Column(precision = 30, scale = 16)
    private BigDecimal pnl;

    @Column(precision = 30, scale = 16)
    private BigDecimal triggerPx;

    @Override
    public int hashCode() {
        return posId != null ? Objects.hash(posId, createdAt) : super.hashCode();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        OkxFuturePositionEntity that = (OkxFuturePositionEntity) other;
        return posId != null && posId.equals(that.posId) && Objects.equals(createdAt, that.createdAt);
    }
}
