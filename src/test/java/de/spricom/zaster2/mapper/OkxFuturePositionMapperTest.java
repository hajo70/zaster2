package de.spricom.zaster2.mapper;

import de.spricom.botlib.api.okx.model.OkxPositionHistoryItem;
import de.spricom.zaster2.entities.OkxFuturePositionEntity;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class OkxFuturePositionMapperTest {

    private final OkxFuturePositionMapper mapper = new OkxFuturePositionMapperImpl();

    @Test
    void mapsPositionHistoryItem() {
        OkxPositionHistoryItem item = OkxPositionHistoryItem.builder()
                .instType("FUTURES")
                .instId("GRAM-USD_UM_XPERP-310620")
                .mgnMode("isolated")
                .type("2")
                .cTime("1654177169995")
                .uTime("1654177174419")
                .openAvgPx("29783.9")
                .nonSettleAvgPx("")
                .closeAvgPx("29786.6")
                .posId("452587086133239818")
                .openMaxPos("1")
                .closeTotalPos("1")
                .realizedPnl("0.001")
                .settledPnl("")
                .pnlRatio("0.000906447858888")
                .fee("-0.0001")
                .fundingFee("0")
                .liqPenalty("0")
                .pnl("0.0011")
                .posSide("net")
                .lever("10.0")
                .direction("long")
                .triggerPx("")
                .uly("BTC-USDT")
                .ccy("USDT")
                .build();

        OkxFuturePositionEntity entity = mapper.toEntity(item);

        assertThat(entity.getPosId()).isEqualTo(452587086133239818L);
        assertThat(entity.getCreatedAt()).isEqualTo(Instant.ofEpochMilli(1654177169995L));
        assertThat(entity.getUpdatedAt()).isEqualTo(Instant.ofEpochMilli(1654177174419L));
        assertThat(entity.getInstType()).isEqualTo("FUTURES");
        assertThat(entity.getInstId()).isEqualTo("GRAM-USD_UM_XPERP-310620");
        assertThat(entity.getMgnMode()).isEqualTo("isolated");
        assertThat(entity.getType()).isEqualTo("2");
        assertThat(entity.getOpenAvgPx()).isEqualByComparingTo("29783.9");
        assertThat(entity.getNonSettleAvgPx()).isNull();
        assertThat(entity.getCloseAvgPx()).isEqualByComparingTo("29786.6");
        assertThat(entity.getOpenMaxPos()).isEqualByComparingTo(BigDecimal.ONE);
        assertThat(entity.getCloseTotalPos()).isEqualByComparingTo(BigDecimal.ONE);
        assertThat(entity.getRealizedPnl()).isEqualByComparingTo("0.001");
        assertThat(entity.getSettledPnl()).isNull();
        assertThat(entity.getPnlRatio()).isEqualByComparingTo("0.000906447858888");
        assertThat(entity.getFee()).isEqualByComparingTo("-0.0001");
        assertThat(entity.getFundingFee()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(entity.getLiqPenalty()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(entity.getPnl()).isEqualByComparingTo("0.0011");
        assertThat(entity.getPosSide()).isEqualTo("net");
        assertThat(entity.getLever()).isEqualByComparingTo("10");
        assertThat(entity.getDirection()).isEqualTo("long");
        assertThat(entity.getTriggerPx()).isNull();
        assertThat(entity.getUly()).isEqualTo("BTC-USDT");
        assertThat(entity.getCcy()).isEqualTo("USDT");
    }
}
