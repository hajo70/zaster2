package de.spricom.zaster2.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Unified account tax record from Bitget (GET /api/v3/tax/records).
 */
@Entity
@Table(name = "bitget_tax_records",
        indexes = @Index(name = "idx_bitget_tax_records_biz_type_ts", columnList = "bizType, ts"))
@Getter
@Setter
@ToString
public class BitgetTaxRecordEntity {

    @Id
    private Long id;

    /**
     * The requested product type: SPOT, MARGIN, USDT-FUTURES, COIN-FUTURES, USDC-FUTURES or OTHER.
     */
    @Column(length = 20, nullable = false)
    private String bizType;

    @Column(length = 20)
    private String coin;

    @Column(length = 50)
    private String type;

    @Column(precision = 30, scale = 16)
    private BigDecimal amount;

    @Column(precision = 30, scale = 16)
    private BigDecimal fee;

    @Column(precision = 30, scale = 16)
    private BigDecimal balance;

    @Column(columnDefinition = "DATETIME(3)", nullable = false)
    private Instant ts;

    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : super.hashCode();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        BitgetTaxRecordEntity that = (BitgetTaxRecordEntity) other;
        if (id != null) {
            return id.equals(that.id);
        }
        return false;
    }
}
