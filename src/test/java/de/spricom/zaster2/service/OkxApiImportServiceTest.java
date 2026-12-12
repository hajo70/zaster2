package de.spricom.zaster2.service;

import de.spricom.botlib.api.okx.model.OkxPositionHistoryItem;
import de.spricom.botlib.api.okx.model.OkxPositionHistoryRequest;
import de.spricom.botlib.api.okx.service.OkxApiClient;
import de.spricom.zaster2.entities.OkxFuturePositionEntity;
import de.spricom.zaster2.mapper.OkxBillDetailsMapperImpl;
import de.spricom.zaster2.mapper.OkxFuturePositionMapperImpl;
import de.spricom.zaster2.repository.OkxBillDetailsRepository;
import de.spricom.zaster2.repository.OkxFuturePositionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OkxApiImportServiceTest {

    private OkxApiClient apiClient;
    private OkxFuturePositionRepository positionRepository;
    private OkxApiImportService service;
    private final List<OkxPositionHistoryRequest> requests = new ArrayList<>();

    @BeforeEach
    void setUp() {
        apiClient = mock(OkxApiClient.class);
        positionRepository = mock(OkxFuturePositionRepository.class);
        when(positionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        service = new OkxApiImportService(apiClient, mock(OkxBillDetailsRepository.class),
                new OkxBillDetailsMapperImpl(), positionRepository, new OkxFuturePositionMapperImpl());
        service.positionPageDelay = Duration.ZERO;
    }

    @Test
    void firstImportPagesBackwardsByUTime() {
        when(apiClient.getPositionHistory(any())).thenAnswer(inv -> {
            OkxPositionHistoryRequest req = inv.getArgument(0);
            requests.add(req);
            if (req.getAfter() == null) {
                return List.of(item("1", 3000), item("2", 2000));
            }
            if (req.getAfter().equals("2000")) {
                return List.of(item("3", 1000), item("4", 1000));
            }
            return List.of();
        });

        int count = service.importLatestFuturePositions();

        assertThat(count).isEqualTo(4);
        assertThat(requests).hasSize(3);
        assertThat(requests).allSatisfy(req -> {
            assertThat(req.getInstType()).isEqualTo("FUTURES");
            assertThat(req.getBefore()).isNull();
            assertThat(req.getLimit()).isEqualTo("100");
        });
        assertThat(requests).extracting(OkxPositionHistoryRequest::getAfter)
                .containsExactly(null, "2000", "1000");

        ArgumentCaptor<OkxFuturePositionEntity> saved = ArgumentCaptor.forClass(OkxFuturePositionEntity.class);
        verify(positionRepository, times(4)).save(saved.capture());
        assertThat(saved.getAllValues()).extracting(OkxFuturePositionEntity::getPosId)
                .containsExactly(1L, 2L, 3L, 4L);
    }

    @Test
    void startsAfterNewestStoredUpdate() {
        when(positionRepository.findMaxUpdatedAt("FUTURES")).thenReturn(Instant.ofEpochMilli(5000));
        when(apiClient.getPositionHistory(any())).thenAnswer(inv -> {
            OkxPositionHistoryRequest req = inv.getArgument(0);
            requests.add(req);
            return req.getAfter() == null ? List.of(item("7", 6000)) : List.of();
        });

        int count = service.importLatestFuturePositions();

        assertThat(count).isEqualTo(1);
        assertThat(requests).extracting(OkxPositionHistoryRequest::getBefore).containsOnly("5000");
        assertThat(requests).extracting(OkxPositionHistoryRequest::getAfter).containsExactly(null, "6000");
    }

    @Test
    void importsNothingWhenNoNewPositions() {
        when(apiClient.getPositionHistory(any())).thenReturn(List.of());

        assertThat(service.importLatestFuturePositions()).isZero();
        verify(positionRepository, never()).save(any());
    }

    private static OkxPositionHistoryItem item(String posId, long uTime) {
        return OkxPositionHistoryItem.builder()
                .instType("FUTURES")
                .instId("GRAM-USD_UM_XPERP-310620")
                .posId(posId)
                .cTime(String.valueOf(uTime - 500))
                .uTime(String.valueOf(uTime))
                .realizedPnl("1.5")
                .build();
    }
}
