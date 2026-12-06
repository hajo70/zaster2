package de.spricom.zaster2.service;

import de.spricom.botlib.api.bitget.model.BitgetFinancialRecordsData;
import de.spricom.botlib.api.bitget.model.BitgetFinancialRecordsItem;
import de.spricom.botlib.api.bitget.model.BitgetFinancialRecordsRequest;
import de.spricom.botlib.api.bitget.model.BitgetResponse;
import de.spricom.botlib.api.bitget.service.BitgetApiClient;
import de.spricom.zaster2.entities.BitgetFinancialRecordEntity;
import de.spricom.zaster2.mapper.BitgetFinancialRecordMapper;
import de.spricom.zaster2.repository.BitgetFinancialRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Imports Bitget unified account financial records into {@code bitget_financial_records}.
 * <p>
 * Bitget only returns records of the last 90 days, and a single request may span at most 30 days.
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
    static final Duration ACCESS_WINDOW = Duration.ofDays(90);
    static final Duration MAX_WINDOW = Duration.ofDays(30);
    private static final int LIMIT = 100;
    private static final int MAX_PAGES_PER_WINDOW = 1000;

    private final BitgetApiClient apiClient;
    private final BitgetFinancialRecordRepository financialRecordRepository;
    private final BitgetFinancialRecordMapper financialRecordMapper;
    private final Clock clock;

    public void importLastFinancialRecords() {
        int count = 0;
        for (String category : CATEGORIES) {
            count += importLastFinancialRecords(category);
        }
        log.info("Imported {} Bitget financial records.", count);
    }

    public int importLastFinancialRecords(String category) {
        Instant now = clock.instant();
        // keep a small safety margin, so the start is not outside the 90 days when the request arrives
        Instant earliest = now.minus(ACCESS_WINDOW).plus(Duration.ofMinutes(1));
        Instant maxTs = financialRecordRepository.findMaxTs(category);
        Instant startTime = maxTs == null || maxTs.isBefore(earliest) ? earliest : maxTs;
        int count = 0;
        while (startTime.isBefore(now)) {
            Instant endTime = startTime.plus(MAX_WINDOW);
            if (endTime.isAfter(now)) {
                endTime = now;
            }
            count += importWindow(category, startTime, endTime);
            startTime = endTime;
        }
        log.info("Imported {} Bitget financial records for {}.", count, category);
        return count;
    }

    private int importWindow(String category, Instant startTime, Instant endTime) {
        int count = 0;
        String cursor = null;
        for (int page = 0; page < MAX_PAGES_PER_WINDOW; page++) {
            BitgetFinancialRecordsRequest req = BitgetFinancialRecordsRequest.builder()
                    .category(category)
                    .startTime(startTime.toEpochMilli())
                    .endTime(endTime.toEpochMilli())
                    .limit(LIMIT)
                    .cursor(cursor)
                    .build();
            BitgetFinancialRecordsData data = fetch(req);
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
                    items.size(), category, startTime, endTime);
            if (!data.hasMore() || items.size() < LIMIT || Objects.equals(cursor, data.getCursor())) {
                return count;
            }
            cursor = data.getCursor();
        }
        throw new IllegalStateException("Too many pages of Bitget financial records for " + category
                + " between " + startTime + " and " + endTime);
    }

    private BitgetFinancialRecordsData fetch(BitgetFinancialRecordsRequest req) {
        BitgetResponse<BitgetFinancialRecordsData> response = apiClient.getFinancialRecords(req);
        if (response == null || !response.isSuccess()) {
            String code = response == null ? null : response.getCode();
            String msg = response == null ? "empty response" : response.getMsg();
            throw new IllegalStateException("Bitget financial records request failed for "
                    + req.getCategory() + ": code=" + code + ", msg=" + msg);
        }
        return response.getData() == null ? new BitgetFinancialRecordsData() : response.getData();
    }
}
