package de.spricom.zaster2.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Unified account financial record from Bitget (GET /api/v3/account/financial-records).
 */
@Entity
@Table(name = "bitget_financial_records",
        indexes = @Index(name = "idx_bitget_financial_records_category_ts", columnList = "category, ts"))
@Getter
@Setter
@ToString
public class BitgetFinancialRecordEntity {

    @Id
    private Long id;

    @Column(length = 20, nullable = false)
    private String category;

    @Column(length = 50)
    private String symbol;

    @Column(length = 20)
    private String coin;

    @Column(length = 50)
    private String type;

    @Column(length = 20)
    private String positionType;

    @Column(precision = 30, scale = 16)
    private BigDecimal fee;

    @Column(precision = 30, scale = 16)
    private BigDecimal positionAmount;

    @Column(precision = 30, scale = 16)
    private BigDecimal positionBalance;

    @Column(precision = 30, scale = 16)
    private BigDecimal amount;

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

        BitgetFinancialRecordEntity that = (BitgetFinancialRecordEntity) other;
        if (id != null) {
            return id.equals(that.id);
        }
        return false;
    }
}
