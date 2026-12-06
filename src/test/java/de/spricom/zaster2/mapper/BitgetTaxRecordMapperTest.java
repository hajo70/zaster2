package de.spricom.zaster2.mapper;

import de.spricom.botlib.api.bitget.model.BitgetTaxRecordsItem;
import de.spricom.zaster2.entities.BitgetTaxRecordEntity;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class BitgetTaxRecordMapperTest {

    private final BitgetTaxRecordMapper mapper = new BitgetTaxRecordMapperImpl();

    @Test
    void mapsDocumentationSample() {
        BitgetTaxRecordsItem item = BitgetTaxRecordsItem.builder()
                .id("1375573238088888369")
                .coin("USDT")
                .type("ORDER_DEALT_FROZEN_OUT")
                .amount("-1.9998656")
                .fee("0")
                .balance("42.41856383400698")
                .ts("1763688137552")
                .build();

        BitgetTaxRecordEntity entity = mapper.toEntity(item, "SPOT");

        assertThat(entity.getId()).isEqualTo(1375573238088888369L);
        assertThat(entity.getBizType()).isEqualTo("SPOT");
        assertThat(entity.getCoin()).isEqualTo("USDT");
        assertThat(entity.getType()).isEqualTo("ORDER_DEALT_FROZEN_OUT");
        assertThat(entity.getAmount()).isEqualByComparingTo(new BigDecimal("-1.9998656"));
        assertThat(entity.getFee()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(entity.getBalance()).isEqualByComparingTo(new BigDecimal("42.41856383400698"));
        assertThat(entity.getTs()).isEqualTo(Instant.ofEpochMilli(1763688137552L));
    }

    @Test
    void mapsEmptyNumbersToNull() {
        BitgetTaxRecordsItem item = BitgetTaxRecordsItem.builder()
                .id("1").amount("").fee("").balance("").ts("")
                .build();

        BitgetTaxRecordEntity entity = mapper.toEntity(item, "OTHER");

        assertThat(entity.getId()).isEqualTo(1L);
        assertThat(entity.getBizType()).isEqualTo("OTHER");
        assertThat(entity.getAmount()).isNull();
        assertThat(entity.getFee()).isNull();
        assertThat(entity.getBalance()).isNull();
        assertThat(entity.getTs()).isNull();
    }
}
