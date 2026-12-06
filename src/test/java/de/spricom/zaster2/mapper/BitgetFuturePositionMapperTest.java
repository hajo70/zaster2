package de.spricom.zaster2.mapper;

import de.spricom.botlib.api.bitget.model.BitgetPositionHistoryItem;
import de.spricom.zaster2.entities.BitgetFuturePositionEntity;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class BitgetFuturePositionMapperTest {

    private final BitgetFuturePositionMapper mapper = new BitgetFuturePositionMapperImpl();

    @Test
    void mapsDocumentationSampleOfPositionsHistory() {
        BitgetPositionHistoryItem item = BitgetPositionHistoryItem.builder()
                .positionId("1111111111111111111")
                .category("USDT-FUTURES")
                .symbol("EOSUSDT")
                .marginCoin("USDT")
                .holdMode("one_way_mode")
                .posSide("long")
                .marginMode("crossed")
                .openPriceAvg("1960.001")
                .closePriceAvg("1959.999")
                .openTotalPos("58")
                .closeTotalPos("58")
                .cumRealisedPnl("-0.116")
                .netProfit("-45.588")
                .totalFunding("0")
                .openFeeTotal("-22.7360116")
                .closeFeeTotal("-22.7359884")
                .cashDividend("0")
                .createdTime("1729928018076")
                .updatedTime("1729929656321")
                .build();

        BitgetFuturePositionEntity entity = mapper.toEntity(item);

        assertThat(entity.getPositionId()).isEqualTo(1111111111111111111L);
        assertThat(entity.getCategory()).isEqualTo("USDT-FUTURES");
        assertThat(entity.getSymbol()).isEqualTo("EOSUSDT");
        assertThat(entity.getMarginCoin()).isEqualTo("USDT");
        assertThat(entity.getPosMode()).isEqualTo("one_way_mode");
        assertThat(entity.getHoldSide()).isEqualTo("long");
        assertThat(entity.getMarginMode()).isEqualTo("crossed");
        assertThat(entity.getOpenAvgPrice()).isEqualByComparingTo(new BigDecimal("1960.001"));
        assertThat(entity.getCloseAvgPrice()).isEqualByComparingTo(new BigDecimal("1959.999"));
        assertThat(entity.getOpenTotalPos()).isEqualByComparingTo(new BigDecimal("58"));
        assertThat(entity.getCloseTotalPos()).isEqualByComparingTo(new BigDecimal("58"));
        assertThat(entity.getPnl()).isEqualByComparingTo(new BigDecimal("-0.116"));
        assertThat(entity.getNetProfit()).isEqualByComparingTo(new BigDecimal("-45.588"));
        assertThat(entity.getTotalFunding()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(entity.getOpenFee()).isEqualByComparingTo(new BigDecimal("-22.7360116"));
        assertThat(entity.getCloseFee()).isEqualByComparingTo(new BigDecimal("-22.7359884"));
        assertThat(entity.getCashDividend()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(entity.getCreatedAt()).isEqualTo(Instant.ofEpochMilli(1729928018076L));
        assertThat(entity.getUpdatedAt()).isEqualTo(Instant.ofEpochMilli(1729929656321L));
    }

    @Test
    void mapsEmptyNumbersToNull() {
        BitgetPositionHistoryItem item = BitgetPositionHistoryItem.builder()
                .positionId("1").openPriceAvg("").netProfit("").cashDividend("").createdTime("").build();

        BitgetFuturePositionEntity entity = mapper.toEntity(item);

        assertThat(entity.getPositionId()).isEqualTo(1L);
        assertThat(entity.getOpenAvgPrice()).isNull();
        assertThat(entity.getNetProfit()).isNull();
        assertThat(entity.getCashDividend()).isNull();
        assertThat(entity.getCreatedAt()).isNull();
    }
}
