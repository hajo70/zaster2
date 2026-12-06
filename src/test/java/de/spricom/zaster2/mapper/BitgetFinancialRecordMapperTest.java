package de.spricom.zaster2.mapper;

import de.spricom.botlib.api.bitget.model.BitgetFinancialRecordsItem;
import de.spricom.zaster2.entities.BitgetFinancialRecordEntity;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class BitgetFinancialRecordMapperTest {

    private final BitgetFinancialRecordMapper mapper = new BitgetFinancialRecordMapperImpl();

    @Test
    void mapsDocumentationSample() {
        BitgetFinancialRecordsItem item = BitgetFinancialRecordsItem.builder()
                .category("Margin")
                .id("13111111111111111")
                .symbol("BTCUSDT")
                .coin("BTC")
                .type("ORDER_DEALT_IN")
                .positionType("crossed")
                .fee("-0.00000531")
                .positionAmount("0.001")
                .positionBalance("0.001")
                .amount("0.00531168")
                .balance("55.10017801")
                .ts("1745853486185")
                .build();

        BitgetFinancialRecordEntity entity = mapper.toEntity(item);

        assertThat(entity.getId()).isEqualTo(13111111111111111L);
        assertThat(entity.getCategory()).isEqualTo("Margin");
        assertThat(entity.getSymbol()).isEqualTo("BTCUSDT");
        assertThat(entity.getCoin()).isEqualTo("BTC");
        assertThat(entity.getType()).isEqualTo("ORDER_DEALT_IN");
        assertThat(entity.getPositionType()).isEqualTo("crossed");
        assertThat(entity.getFee()).isEqualByComparingTo(new BigDecimal("-0.00000531"));
        assertThat(entity.getPositionAmount()).isEqualByComparingTo(new BigDecimal("0.001"));
        assertThat(entity.getPositionBalance()).isEqualByComparingTo(new BigDecimal("0.001"));
        assertThat(entity.getAmount()).isEqualByComparingTo(new BigDecimal("0.00531168"));
        assertThat(entity.getBalance()).isEqualByComparingTo(new BigDecimal("55.10017801"));
        assertThat(entity.getTs()).isEqualTo(Instant.ofEpochMilli(1745853486185L));
    }

    @Test
    void mapsEmptyNumbersToNull() {
        BitgetFinancialRecordsItem item = BitgetFinancialRecordsItem.builder()
                .id("1").fee("").positionAmount("").positionBalance("").amount("").balance("").ts("")
                .build();

        BitgetFinancialRecordEntity entity = mapper.toEntity(item);

        assertThat(entity.getId()).isEqualTo(1L);
        assertThat(entity.getFee()).isNull();
        assertThat(entity.getPositionAmount()).isNull();
        assertThat(entity.getPositionBalance()).isNull();
        assertThat(entity.getAmount()).isNull();
        assertThat(entity.getBalance()).isNull();
        assertThat(entity.getTs()).isNull();
    }
}
