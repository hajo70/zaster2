package de.spricom.zaster2.service;

import de.spricom.botlib.api.okx.model.BillDetailsData;
import de.spricom.botlib.api.okx.model.BillDetailsRequest;
import de.spricom.botlib.api.okx.model.OkxPositionHistoryItem;
import de.spricom.botlib.api.okx.model.OkxPositionHistoryRequest;
import de.spricom.botlib.api.okx.service.OkxApiClient;
import de.spricom.zaster2.entities.OkxBillDetailsEntity;
import de.spricom.zaster2.entities.OkxFuturePositionEntity;
import de.spricom.zaster2.mapper.OkxBillDetailsMapper;
import de.spricom.zaster2.mapper.OkxFuturePositionMapper;
import de.spricom.zaster2.repository.OkxBillDetailsRepository;
import de.spricom.zaster2.repository.OkxFuturePositionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
@Log4j2
public class OkxApiImportService {
    /** OKX instrument type of the imported positions. OKX EU lists its perpetuals (e.g. *_UM_XPERP-*) as FUTURES. */
    static final String FUTURES = "FUTURES";
    private static final String POSITION_LIMIT = "100";
    private static final int MAX_POSITION_PAGES = 1000;

    private final OkxApiClient apiClient;
    private final OkxBillDetailsRepository billDetailsRepository;
    private final OkxBillDetailsMapper billDetailsMapper;
    private final OkxFuturePositionRepository futurePositionRepository;
    private final OkxFuturePositionMapper futurePositionMapper;

    /**
     * Pause between two positions-history pages. OKX allows 10 requests per 2 seconds, and every signed
     * request is preceded by a server time request.
     */
    Duration positionPageDelay = Duration.ofMillis(250);

    public void importLastBillDetails() {
        Long maxBillId = billDetailsRepository.findMaxBillId();
        String before = maxBillId == null ? null : String.valueOf(maxBillId);
        String after = null;
        List<BillDetailsData> billDetails;
        int count = 0;
        do {
            BillDetailsRequest req = BillDetailsRequest.builder().before(before).after(after).build();
            billDetails = apiClient.getBillsDetails(req);
            OkxBillDetailsEntity entity = null;
            for (BillDetailsData billDetail : billDetails) {
                entity = billDetailsMapper.toEntity(billDetail);
                entity = billDetailsRepository.save(entity);
                count++;
            }
            if (entity != null && (maxBillId == null || maxBillId < entity.getBillId())) {
                after = String.valueOf(entity.getBillId());
            } else {
                break;
            }
        } while (!billDetails.isEmpty());
        log.info("Imported {} OKX bill-details.", count);
    }

    /**
     * Imports the history of future (instType FUTURES) positions into {@code okx_future_position}.
     * <p>
     * OKX serves the positions updated within the last 3 months, newest {@code uTime} first. The import asks
     * for everything updated after the newest stored {@code uTime} and pages backwards with {@code after} = the
     * oldest {@code uTime} of the previous page. OKX returns all records with the same {@code uTime} in one
     * page, so no record is skipped. Positions are saved by (posId, cTime), so a position that changed since
     * the last import is overwritten with its current state.
     *
     * @return the number of saved positions
     */
    public int importLatestFuturePositions() {
        Instant maxUpdatedAt = futurePositionRepository.findMaxUpdatedAt(FUTURES);
        String before = maxUpdatedAt == null ? null : String.valueOf(maxUpdatedAt.toEpochMilli());
        String after = null;
        int count = 0;
        for (int page = 0; page < MAX_POSITION_PAGES; page++) {
            if (page > 0) {
                pause();
            }
            OkxPositionHistoryRequest req = OkxPositionHistoryRequest.builder()
                    .instType(FUTURES)
                    .before(before)
                    .after(after)
                    .limit(POSITION_LIMIT)
                    .build();
            List<OkxPositionHistoryItem> items = apiClient.getPositionHistory(req);
            if (items.isEmpty()) {
                break;
            }
            Instant oldest = null;
            for (OkxPositionHistoryItem item : items) {
                OkxFuturePositionEntity entity = futurePositionRepository.save(futurePositionMapper.toEntity(item));
                count++;
                if (oldest == null || entity.getUpdatedAt().isBefore(oldest)) {
                    oldest = entity.getUpdatedAt();
                }
            }
            String nextAfter = String.valueOf(oldest.toEpochMilli());
            if (nextAfter.equals(after)) {
                throw new IllegalStateException("OKX positions history does not advance at uTime " + after);
            }
            after = nextAfter;
            if (page == MAX_POSITION_PAGES - 1) {
                throw new IllegalStateException("Too many OKX positions history pages, stopped at uTime " + after);
            }
        }
        log.info("Imported {} OKX future positions.", count);
        return count;
    }

    private void pause() {
        if (positionPageDelay.isZero()) {
            return;
        }
        try {
            Thread.sleep(positionPageDelay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while importing OKX positions", e);
        }
    }
}
