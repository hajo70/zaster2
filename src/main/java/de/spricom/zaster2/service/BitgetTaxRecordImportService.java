package de.spricom.zaster2.service;

import de.spricom.botlib.api.bitget.model.BitgetResponse;
import de.spricom.botlib.api.bitget.model.BitgetTaxRecordsItem;
import de.spricom.botlib.api.bitget.model.BitgetTaxRecordsRequest;
import de.spricom.botlib.api.bitget.service.BitgetApiClient;
import de.spricom.zaster2.mapper.BitgetTaxRecordMapper;
import de.spricom.zaster2.repository.BitgetTaxRecordRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Imports Bitget unified account tax records into {@code bitget_tax_records}.
 * <p>
 * Bitget returns tax records of the last 366 days, and a single request may span at most 7 days.
 * For each bizType the import therefore starts at the newest record already stored (or 366 days ago),
 * walks forward in windows of at most 7 days and pages within each window, passing the id of the last
 * record as cursor. Records are saved by id, so overlapping windows do not create duplicates.
 * Windows shorter than one hour are skipped, because Bitget rejects them.
 * The endpoint allows only one request per second, so requests are paced; a first full import
 * (6 bizTypes × 53 windows) takes several minutes.
 */
@Service
@Transactional
@RequiredArgsConstructor
@Log4j2
public class BitgetTaxRecordImportService {
    static final List<String> BIZ_TYPES =
            List.of("SPOT", "USDT-FUTURES", "OTHER");
    static final Duration ACCESS_WINDOW = Duration.ofDays(366);
    static final Duration MAX_WINDOW = Duration.ofDays(7);
    /**
     * Bitget rejects very short windows with 48001 "Parameter validation failed", so shorter remainders
     * are left for the next import.
     */
    static final Duration MIN_WINDOW = Duration.ofHours(1);
    static final int LIMIT = 500;
    private static final int MAX_PAGES_PER_WINDOW = 1000;

    private final BitgetApiClient apiClient;
    private final BitgetTaxRecordRepository repository;
    private final BitgetTaxRecordMapper mapper;
    private final Clock clock;

    /**
     * Minimum time between two requests (Bitget: 1 request per second per UID).
     */
    @Setter(AccessLevel.PACKAGE)
    private Duration requestInterval = Duration.ofMillis(1100);
    private long lastRequestNanos;

    private record Window(Instant start, Instant end) {
    }

    public void importLastTaxRecords() {
        int count = 0;
        for (String bizType : BIZ_TYPES) {
            count += importLastTaxRecords(bizType);
        }
        log.info("Imported {} Bitget tax records.", count);
    }

    public int importLastTaxRecords(String bizType) {
        int count = 0;
        for (Window window : windowsSince(repository.findMaxTs(bizType))) {
            count += importTaxRecords(bizType, window);
        }
        log.info("Imported {} Bitget tax records for {}.", count, bizType);
        return count;
    }

    /**
     * Splits the time from the newest stored timestamp (at most 366 days back) until now into windows of
     * at most 7 days. A remainder shorter than {@link #MIN_WINDOW} is not requested; the next import
     * picks it up, because it starts at the newest stored record again.
     */
    private List<Window> windowsSince(Instant newestStored) {
        Instant now = clock.instant();
        // keep a small safety margin, so the start is not outside the 366 days when the request arrives
        Instant earliest = now.minus(ACCESS_WINDOW).plus(Duration.ofMinutes(1));
        Instant start = newestStored == null || newestStored.isBefore(earliest) ? earliest : newestStored;
        List<Window> windows = new ArrayList<>();
        while (Duration.between(start, now).compareTo(MIN_WINDOW) >= 0) {
            Instant end = start.plus(MAX_WINDOW);
            if (end.isAfter(now)) {
                end = now;
            }
            windows.add(new Window(start, end));
            start = end;
        }
        return windows;
    }

    private int importTaxRecords(String bizType, Window window) {
        int count = 0;
        String cursor = null;
        for (int page = 0; page < MAX_PAGES_PER_WINDOW; page++) {
            BitgetTaxRecordsRequest req = BitgetTaxRecordsRequest.builder()
                    .bizType(bizType)
                    .startTime(window.start().toEpochMilli())
                    .endTime(window.end().toEpochMilli())
                    .limit(LIMIT)
                    .cursor(cursor)
                    .build();
            List<BitgetTaxRecordsItem> items = fetch(bizType, req);
            if (items.isEmpty()) {
                return count;
            }
            for (BitgetTaxRecordsItem item : items) {
                repository.save(mapper.toEntity(item, bizType));
                count++;
            }
            log.debug("Got {} Bitget tax records for {} between {} and {}.",
                    items.size(), bizType, window.start(), window.end());
            String next = items.getLast().getId();
            if (items.size() < LIMIT || next == null || Objects.equals(cursor, next)) {
                return count;
            }
            cursor = next;
        }
        throw new IllegalStateException("Too many pages of Bitget tax records for " + bizType
                + " between " + window.start() + " and " + window.end());
    }

    private List<BitgetTaxRecordsItem> fetch(String bizType, BitgetTaxRecordsRequest req) {
        pace();
        BitgetResponse<List<BitgetTaxRecordsItem>> response = apiClient.getTaxRecords(req);
        if (response == null || !response.isSuccess()) {
            String code = response == null ? null : response.getCode();
            String msg = response == null ? "empty response" : response.getMsg();
            throw new IllegalStateException("Bitget tax records request failed for "
                    + bizType + ": code=" + code + ", msg=" + msg);
        }
        return response.getData() == null ? List.of() : response.getData();
    }

    private void pace() {
        long intervalNanos = requestInterval.toNanos();
        if (intervalNanos > 0 && lastRequestNanos != 0) {
            long waitNanos = lastRequestNanos + intervalNanos - System.nanoTime();
            if (waitNanos > 0) {
                try {
                    Thread.sleep(Duration.ofNanos(waitNanos));
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Interrupted while waiting for the Bitget rate limit", ex);
                }
            }
        }
        lastRequestNanos = System.nanoTime();
    }
}
