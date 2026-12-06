package de.spricom.zaster2.service;

import de.spricom.botlib.api.bitget.model.*;
import de.spricom.botlib.api.bitget.service.BitgetApiClient;
import de.spricom.zaster2.entities.BitgetFinancialRecordEntity;
import de.spricom.zaster2.entities.BitgetFuturePositionEntity;
import de.spricom.zaster2.mapper.BitgetFinancialRecordMapperImpl;
import de.spricom.zaster2.mapper.BitgetFuturePositionMapperImpl;
import de.spricom.zaster2.repository.BitgetFinancialRecordRepository;
import de.spricom.zaster2.repository.BitgetFuturePositionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BitgetApiImportServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-06T12:00:00Z");

    private BitgetApiClient apiClient;
    private BitgetFinancialRecordRepository repository;
    private BitgetFuturePositionRepository positionRepository;
    private BitgetApiImportService service;
    private final List<BitgetFinancialRecordsRequest> requests = new ArrayList<>();
    private final List<BitgetPositionHistoryRequest> positionRequests = new ArrayList<>();

    @BeforeEach
    void setUp() {
        apiClient = mock(BitgetApiClient.class);
        repository = mock(BitgetFinancialRecordRepository.class);
        positionRepository = mock(BitgetFuturePositionRepository.class);
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(positionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        service = new BitgetApiImportService(apiClient, repository, new BitgetFinancialRecordMapperImpl(),
                positionRepository, new BitgetFuturePositionMapperImpl(), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void splitsLast90DaysIntoWindowsOfAtMost30Days() {
        when(apiClient.getFinancialRecords(any())).thenAnswer(inv -> {
            requests.add(inv.getArgument(0));
            return response(List.of(), null);
        });

        int count = service.importLastFinancialRecords("SPOT");

        assertThat(count).isZero();
        assertThat(requests).hasSize(3);
        assertThat(requests.getFirst().getStartTime())
                .isEqualTo(NOW.minus(Duration.ofDays(90)).plus(Duration.ofMinutes(1)).toEpochMilli());
        assertThat(requests.getLast().getEndTime()).isEqualTo(NOW.toEpochMilli());
        for (int i = 0; i < requests.size(); i++) {
            BitgetFinancialRecordsRequest req = requests.get(i);
            assertThat(req.getCategory()).isEqualTo("SPOT");
            assertThat(req.getEndTime() - req.getStartTime()).isLessThanOrEqualTo(Duration.ofDays(30).toMillis());
            if (i > 0) {
                assertThat(req.getStartTime()).isEqualTo(requests.get(i - 1).getEndTime());
            }
        }
    }

    @Test
    void startsAtNewestStoredRecordAndFollowsCursor() {
        Instant maxTs = NOW.minus(Duration.ofDays(2));
        when(repository.findMaxTs("USDT-FUTURES")).thenReturn(maxTs);
        when(apiClient.getFinancialRecords(any())).thenAnswer(inv -> {
            BitgetFinancialRecordsRequest req = inv.getArgument(0);
            requests.add(req);
            return req.getCursor() == null ? response(items(1, 100), "c1") : response(items(101, 5), "c2");
        });

        int count = service.importLastFinancialRecords("USDT-FUTURES");

        assertThat(count).isEqualTo(105);
        assertThat(requests).hasSize(2);
        assertThat(requests.getFirst().getStartTime()).isEqualTo(maxTs.toEpochMilli());
        assertThat(requests.getFirst().getCursor()).isNull();
        assertThat(requests.get(1).getCursor()).isEqualTo("c1");
        ArgumentCaptor<BitgetFinancialRecordEntity> saved = ArgumentCaptor.forClass(BitgetFinancialRecordEntity.class);
        verify(repository, times(105)).save(saved.capture());
        assertThat(saved.getAllValues()).allMatch(e -> e.getCategory().equals("USDT-FUTURES"));
    }

    @Test
    void failsOnErrorResponse() {
        BitgetResponse<BitgetFinancialRecordsData> error = new BitgetResponse<>();
        error.setCode("40001");
        error.setMsg("bad request");
        when(apiClient.getFinancialRecords(any())).thenReturn(error);

        assertThatThrownBy(() -> service.importLastFinancialRecords("SPOT"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("40001");
        verify(repository, never()).save(any());
    }

    @Test
    void importsPositionsOfAllFuturesCategoriesInWindowsOfAtMost30Days() {
        when(apiClient.getPositionHistory(any())).thenAnswer(inv -> {
            positionRequests.add(inv.getArgument(0));
            return positionResponse(List.of(), null);
        });

        service.importLatestPositions();

        assertThat(positionRequests).hasSize(9);
        assertThat(positionRequests).extracting(BitgetPositionHistoryRequest::getCategory)
                .containsOnly("USDT-FUTURES", "COIN-FUTURES", "USDC-FUTURES");
        BitgetPositionHistoryRequest first = positionRequests.getFirst();
        assertThat(first.getStartTime())
                .isEqualTo(NOW.minus(Duration.ofDays(90)).plus(Duration.ofMinutes(1)).toEpochMilli());
        assertThat(positionRequests.get(2).getEndTime()).isEqualTo(NOW.toEpochMilli());
        assertThat(positionRequests).allMatch(req ->
                req.getEndTime() - req.getStartTime() <= Duration.ofDays(30).toMillis());
        verify(positionRepository, never()).save(any());
    }

    @Test
    void startsPositionsAtNewestStoredUpdateAndFollowsCursor() {
        Instant maxUpdatedAt = NOW.minus(Duration.ofDays(3));
        when(positionRepository.findMaxUpdatedAt("USDT-FUTURES")).thenReturn(maxUpdatedAt);
        when(apiClient.getPositionHistory(any())).thenAnswer(inv -> {
            BitgetPositionHistoryRequest req = inv.getArgument(0);
            positionRequests.add(req);
            return req.getCursor() == null ? positionResponse(positions(1, 100), "c1")
                    : positionResponse(positions(101, 2), "c2");
        });

        int count = service.importLatestPositions("USDT-FUTURES");

        assertThat(count).isEqualTo(102);
        assertThat(positionRequests).hasSize(2);
        assertThat(positionRequests.getFirst().getStartTime()).isEqualTo(maxUpdatedAt.toEpochMilli());
        assertThat(positionRequests.getFirst().getLimit()).isEqualTo(100);
        assertThat(positionRequests.get(1).getCursor()).isEqualTo("c1");
        ArgumentCaptor<BitgetFuturePositionEntity> saved = ArgumentCaptor.forClass(BitgetFuturePositionEntity.class);
        verify(positionRepository, times(102)).save(saved.capture());
        assertThat(saved.getAllValues()).allMatch(e -> e.getCategory().equals("USDT-FUTURES"));
        assertThat(saved.getAllValues().getLast().getPositionId()).isEqualTo(102L);
    }

    @Test
    void failsOnPositionsErrorResponse() {
        BitgetResponse<BitgetResponseData<BitgetPositionHistoryItem>> error = new BitgetResponse<>();
        error.setCode("40002");
        error.setMsg("bad position request");
        when(apiClient.getPositionHistory(any())).thenReturn(error);

        assertThatThrownBy(() -> service.importLatestPositions("USDT-FUTURES"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("40002");
        verify(positionRepository, never()).save(any());
    }

    private static List<BitgetPositionHistoryItem> positions(int firstId, int count) {
        return IntStream.range(firstId, firstId + count)
                .mapToObj(id -> BitgetPositionHistoryItem.builder()
                        .positionId(String.valueOf(id)).category("USDT-FUTURES").symbol("BTCUSDT")
                        .createdTime(String.valueOf(NOW.toEpochMilli()))
                        .updatedTime(String.valueOf(NOW.toEpochMilli()))
                        .build())
                .toList();
    }

    private static BitgetResponse<BitgetResponseData<BitgetPositionHistoryItem>> positionResponse(
            List<BitgetPositionHistoryItem> items, String cursor) {
        BitgetResponseData<BitgetPositionHistoryItem> data = new BitgetResponseData<>();
        data.setList(items);
        data.setCursor(cursor);
        BitgetResponse<BitgetResponseData<BitgetPositionHistoryItem>> response = new BitgetResponse<>();
        response.setCode("00000");
        response.setData(data);
        return response;
    }

    private static List<BitgetFinancialRecordsItem> items(int firstId, int count) {
        return IntStream.range(firstId, firstId + count)
                .mapToObj(id -> BitgetFinancialRecordsItem.builder()
                        .id(String.valueOf(id)).category("USDT-FUTURES").ts(String.valueOf(NOW.toEpochMilli()))
                        .build())
                .toList();
    }

    private static BitgetResponse<BitgetFinancialRecordsData> response(List<BitgetFinancialRecordsItem> items,
                                                                        String cursor) {
        BitgetResponse<BitgetFinancialRecordsData> response = new BitgetResponse<>();
        response.setCode("00000");
        response.setData(new BitgetFinancialRecordsData(items, cursor));
        return response;
    }
}
