package de.spricom.zaster2.service;

import de.spricom.botlib.api.bitget.model.BitgetResponse;
import de.spricom.botlib.api.bitget.model.BitgetTaxRecordsItem;
import de.spricom.botlib.api.bitget.model.BitgetTaxRecordsRequest;
import de.spricom.botlib.api.bitget.service.BitgetApiClient;
import de.spricom.zaster2.entities.BitgetTaxRecordEntity;
import de.spricom.zaster2.mapper.BitgetTaxRecordMapperImpl;
import de.spricom.zaster2.repository.BitgetTaxRecordRepository;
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

class BitgetTaxRecordImportServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-06T12:00:00Z");

    private BitgetApiClient apiClient;
    private BitgetTaxRecordRepository repository;
    private BitgetTaxRecordImportService service;
    private final List<BitgetTaxRecordsRequest> requests = new ArrayList<>();

    @BeforeEach
    void setUp() {
        apiClient = mock(BitgetApiClient.class);
        repository = mock(BitgetTaxRecordRepository.class);
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        service = new BitgetTaxRecordImportService(apiClient, repository, new BitgetTaxRecordMapperImpl(),
                Clock.fixed(NOW, ZoneOffset.UTC));
        service.setRequestInterval(Duration.ZERO);
    }

    @Test
    void splitsLast366DaysIntoWindowsOfAtMost7Days() {
        when(apiClient.getTaxRecords(any(BitgetTaxRecordsRequest.class))).thenAnswer(inv -> {
            requests.add(inv.getArgument(0));
            return response(List.of());
        });

        int count = service.importLastTaxRecords("SPOT");

        assertThat(count).isZero();
        assertThat(requests).hasSize(53);
        assertThat(requests.getFirst().getStartTime())
                .isEqualTo(NOW.minus(Duration.ofDays(366)).plus(Duration.ofMinutes(1)).toEpochMilli());
        assertThat(requests.getLast().getEndTime()).isEqualTo(NOW.toEpochMilli());
        for (int i = 0; i < requests.size(); i++) {
            BitgetTaxRecordsRequest req = requests.get(i);
            assertThat(req.getBizType()).isEqualTo("SPOT");
            assertThat(req.getLimit()).isEqualTo(500);
            assertThat(req.getEndTime() - req.getStartTime()).isLessThanOrEqualTo(Duration.ofDays(7).toMillis());
            if (i > 0) {
                assertThat(req.getStartTime()).isEqualTo(requests.get(i - 1).getEndTime());
            }
        }
    }

    @Test
    void startsAtNewestStoredRecordAndPagesWithLastId() {
        Instant maxTs = NOW.minus(Duration.ofDays(2));
        when(repository.findMaxTs("USDT-FUTURES")).thenReturn(maxTs);
        when(apiClient.getTaxRecords(any(BitgetTaxRecordsRequest.class))).thenAnswer(inv -> {
            BitgetTaxRecordsRequest req = inv.getArgument(0);
            requests.add(req);
            // Bitget returns the newest records first
            return req.getCursor() == null ? response(items(1000, 500)) : response(items(500, 3));
        });

        int count = service.importLastTaxRecords("USDT-FUTURES");

        assertThat(count).isEqualTo(503);
        assertThat(requests).hasSize(2);
        assertThat(requests.getFirst().getStartTime()).isEqualTo(maxTs.toEpochMilli());
        assertThat(requests.getFirst().getCursor()).isNull();
        assertThat(requests.get(1).getCursor()).isEqualTo("501");
        ArgumentCaptor<BitgetTaxRecordEntity> saved = ArgumentCaptor.forClass(BitgetTaxRecordEntity.class);
        verify(repository, times(503)).save(saved.capture());
        assertThat(saved.getAllValues()).allMatch(e -> e.getBizType().equals("USDT-FUTURES"));
    }

    @Test
    void skipsWindowShorterThanOneHour() {
        when(repository.findMaxTs("USDT-FUTURES")).thenReturn(NOW.minus(Duration.ofMinutes(59)));

        int count = service.importLastTaxRecords("USDT-FUTURES");

        assertThat(count).isZero();
        verify(apiClient, never()).getTaxRecords(any(BitgetTaxRecordsRequest.class));
    }

    @Test
    void skipsTrailingRemainderShorterThanOneHour() {
        Instant maxTs = NOW.minus(Duration.ofDays(7)).minus(Duration.ofMinutes(30));
        when(repository.findMaxTs("USDT-FUTURES")).thenReturn(maxTs);
        when(apiClient.getTaxRecords(any(BitgetTaxRecordsRequest.class))).thenAnswer(inv -> {
            requests.add(inv.getArgument(0));
            return response(List.of());
        });

        service.importLastTaxRecords("USDT-FUTURES");

        assertThat(requests).hasSize(1);
        assertThat(requests.getFirst().getStartTime()).isEqualTo(maxTs.toEpochMilli());
        assertThat(requests.getFirst().getEndTime()).isEqualTo(maxTs.plus(Duration.ofDays(7)).toEpochMilli());
    }

    @Test
    void importsAllBizTypes() {
        when(repository.findMaxTs(any())).thenReturn(NOW.minus(Duration.ofDays(1)));
        when(apiClient.getTaxRecords(any(BitgetTaxRecordsRequest.class))).thenAnswer(inv -> {
            requests.add(inv.getArgument(0));
            return response(List.of());
        });

        service.importLastTaxRecords();

        assertThat(requests).extracting(BitgetTaxRecordsRequest::getBizType)
                .containsExactly("SPOT", "USDT-FUTURES", "OTHER");
    }

    @Test
    void failsOnErrorResponse() {
        BitgetResponse<List<BitgetTaxRecordsItem>> error = new BitgetResponse<>();
        error.setCode("40001");
        error.setMsg("bad request");
        when(apiClient.getTaxRecords(any(BitgetTaxRecordsRequest.class))).thenReturn(error);

        assertThatThrownBy(() -> service.importLastTaxRecords("SPOT"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("40001");
        verify(repository, never()).save(any());
    }

    /**
     * Records with descending ids, starting at {@code firstId}.
     */
    private static List<BitgetTaxRecordsItem> items(int firstId, int count) {
        return IntStream.range(0, count)
                .mapToObj(i -> BitgetTaxRecordsItem.builder()
                        .id(String.valueOf(firstId - i)).coin("USDT").type("CONTRACT_MAIN_SETTLE_FEE")
                        .ts(String.valueOf(NOW.toEpochMilli()))
                        .build())
                .toList();
    }

    private static BitgetResponse<List<BitgetTaxRecordsItem>> response(List<BitgetTaxRecordsItem> items) {
        BitgetResponse<List<BitgetTaxRecordsItem>> response = new BitgetResponse<>();
        response.setCode("00000");
        response.setData(items);
        return response;
    }
}
