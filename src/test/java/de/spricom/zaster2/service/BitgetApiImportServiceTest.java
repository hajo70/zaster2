package de.spricom.zaster2.service;

import de.spricom.botlib.api.bitget.model.BitgetFinancialRecordsData;
import de.spricom.botlib.api.bitget.model.BitgetFinancialRecordsItem;
import de.spricom.botlib.api.bitget.model.BitgetFinancialRecordsRequest;
import de.spricom.botlib.api.bitget.model.BitgetResponse;
import de.spricom.botlib.api.bitget.service.BitgetApiClient;
import de.spricom.zaster2.entities.BitgetFinancialRecordEntity;
import de.spricom.zaster2.mapper.BitgetFinancialRecordMapperImpl;
import de.spricom.zaster2.repository.BitgetFinancialRecordRepository;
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
    private BitgetApiImportService service;
    private final List<BitgetFinancialRecordsRequest> requests = new ArrayList<>();

    @BeforeEach
    void setUp() {
        apiClient = mock(BitgetApiClient.class);
        repository = mock(BitgetFinancialRecordRepository.class);
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        service = new BitgetApiImportService(apiClient, repository, new BitgetFinancialRecordMapperImpl(),
                Clock.fixed(NOW, ZoneOffset.UTC));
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
