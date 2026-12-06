package de.spricom.zaster2.service;

import de.spricom.botlib.api.bitget.model.*;
import de.spricom.botlib.api.bitget.service.BitgetApiClient;
import de.spricom.zaster2.entities.BitgetFinancialRecordEntity;
import de.spricom.zaster2.entities.BitgetFuturePositionEntity;
import de.spricom.zaster2.mapper.BitgetFinancialRecordMapper;
import de.spricom.zaster2.mapper.BitgetFuturePositionMapper;
import de.spricom.zaster2.repository.BitgetFinancialRecordRepository;
import de.spricom.zaster2.repository.BitgetFuturePositionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Imports Bitget unified account data:
 * <ul>
 *     <li>financial records into {@code bitget_financial_records},</li>
 *     <li>closed futures positions into {@code bitget_future_position}.</li>
 * </ul>
 * Bitget only returns data of the last 90 days, and a single request may span at most 30 days.
 * For each category the import therefore starts at the newest record already stored (or 90 days ago),
 * walks forward in windows of at most 30 days and follows the cursor within each window.
 * Records are saved by id, so overlapping windows do not create duplicates.
 */
@Service
@Transactional
@RequiredArgsConstructor
@Log4j2
public class BitgetApiImportService {
    static final List<String> CATEGORIES =
            List.of("SPOT", "MARGIN", "USDT-FUTURES", "COIN-FUTURES", "USDC-FUTURES", "OTHER");
    static final List<String> POSITION_CATEGORIES = List.of("USDT-FUTURES", "COIN-FUTURES", "USDC-FUTURES");
    static final Duration ACCESS_WINDOW = Duration.ofDays(90);
    static final Duration MAX_WINDOW = Duration.ofDays(30);
    private static final int LIMIT = 100;
    private static final int MAX_PAGES_PER_WINDOW = 1000;

    private final BitgetApiClient apiClient;
    private final BitgetFinancialRecordRepository financialRecordRepository;
    private final BitgetFinancialRecordMapper financialRecordMapper;
    private final BitgetFuturePositionRepository futurePositionRepository;
    private final BitgetFuturePositionMapper futurePositionMapper;
    private final Clock clock;

    private record Window(Instant start, Instant end) {
    }

    public void importLastFinancialRecords() {
        int count = 0;
        for (String category : CATEGORIES) {
            count += importLastFinancialRecords(category);
        }
        log.info("Imported {} Bitget financial records.", count);
    }

    public int importLastFinancialRecords(String category) {
        int count = 0;
        for (Window window : windowsSince(financialRecordRepository.findMaxTs(category))) {
            count += importFinancialRecords(category, window);
        }
        log.info("Imported {} Bitget financial records for {}.", count, category);
        return count;
    }

    public void importLatestPositions() {
        int count = 0;
        for (String category : POSITION_CATEGORIES) {
            count += importLatestPositions(category);
        }
        log.info("Imported {} Bitget positions.", count);
    }

    public int importLatestPositions(String category) {
        int count = 0;
        for (Window window : windowsSince(futurePositionRepository.findMaxUpdatedAt(category))) {
            count += importPositions(category, window);
        }
        log.info("Imported {} Bitget positions for {}.", count, category);
        return count;
    }

    /**
     * Splits the time from the newest stored timestamp (at most 90 days back) until now into windows of
     * at most 30 days.
     */
    private List<Window> windowsSince(Instant newestStored) {
        Instant now = clock.instant();
        // keep a small safety margin, so the start is not outside the 90 days when the request arrives
        Instant earliest = now.minus(ACCESS_WINDOW).plus(Duration.ofMinutes(1));
        Instant start = newestStored == null || newestStored.isBefore(earliest) ? earliest : newestStored;
        List<Window> windows = new ArrayList<>();
        while (start.isBefore(now)) {
            Instant end = start.plus(MAX_WINDOW);
            if (end.isAfter(now)) {
                end = now;
            }
            windows.add(new Window(start, end));
            start = end;
        }
        return windows;
    }

    private int importFinancialRecords(String category, Window window) {
        int count = 0;
        String cursor = null;
        for (int page = 0; page < MAX_PAGES_PER_WINDOW; page++) {
            BitgetFinancialRecordsRequest req = BitgetFinancialRecordsRequest.builder()
                    .category(category)
                    .startTime(window.start().toEpochMilli())
                    .endTime(window.end().toEpochMilli())
                    .limit(LIMIT)
                    .cursor(cursor)
                    .build();
            BitgetFinancialRecordsData data = fetch("financial records", category,
                    () -> apiClient.getFinancialRecords(req), BitgetFinancialRecordsData::new);
            List<BitgetFinancialRecordsItem> items = data.getList();
            if (items == null || items.isEmpty()) {
                return count;
            }
            for (BitgetFinancialRecordsItem item : items) {
                BitgetFinancialRecordEntity entity = financialRecordMapper.toEntity(item);
                // store the requested category, so findMaxTs(category) finds it again
                // (Bitget's docs show e.g. "Margin" in responses for category MARGIN)
                entity.setCategory(category);
                financialRecordRepository.save(entity);
                count++;
            }
            log.debug("Got {} Bitget financial records for {} between {} and {}.",
                    items.size(), category, window.start(), window.end());
            if (!data.hasMore() || items.size() < LIMIT || Objects.equals(cursor, data.getCursor())) {
                return count;
            }
            cursor = data.getCursor();
        }
        throw tooManyPages("financial records", category, window);
    }

    private int importPositions(String category, Window window) {
        int count = 0;
        String cursor = null;
        for (int page = 0; page < MAX_PAGES_PER_WINDOW; page++) {
            BitgetPositionHistoryRequest req = BitgetPositionHistoryRequest.builder()
                    .category(category)
                    .startTime(window.start().toEpochMilli())
                    .endTime(window.end().toEpochMilli())
                    .limit(LIMIT)
                    .cursor(cursor)
                    .build();
            BitgetResponseData<BitgetPositionHistoryItem> data = fetch("positions history", category,
                    () -> apiClient.getPositionHistory(req), BitgetResponseData::new);
            List<BitgetPositionHistoryItem> items = data.getList();
            if (items == null || items.isEmpty()) {
                return count;
            }
            for (BitgetPositionHistoryItem item : items) {
                BitgetFuturePositionEntity entity = futurePositionMapper.toEntity(item);
                // store the requested category, so findMaxUpdatedAt(category) finds it again
                entity.setCategory(category);
                futurePositionRepository.save(entity);
                count++;
            }
            log.debug("Got {} Bitget positions for {} between {} and {}.",
                    items.size(), category, window.start(), window.end());
            if (!data.hasMore() || items.size() < LIMIT || Objects.equals(cursor, data.getCursor())) {
                return count;
            }
            cursor = data.getCursor();
        }
        throw tooManyPages("positions", category, window);
    }

    private static <T> T fetch(String what, String category, Supplier<BitgetResponse<T>> request,
                               Supplier<T> empty) {
        BitgetResponse<T> response = request.get();
        if (response == null || !response.isSuccess()) {
            String code = response == null ? null : response.getCode();
            String msg = response == null ? "empty response" : response.getMsg();
            throw new IllegalStateException("Bitget " + what + " request failed for "
                    + category + ": code=" + code + ", msg=" + msg);
        }
        return response.getData() == null ? empty.get() : response.getData();
    }

    private static IllegalStateException tooManyPages(String what, String category, Window window) {
        return new IllegalStateException("Too many pages of Bitget " + what + " for " + category
                + " between " + window.start() + " and " + window.end());
    }
}
