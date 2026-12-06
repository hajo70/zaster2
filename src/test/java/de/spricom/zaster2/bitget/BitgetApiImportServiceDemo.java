package de.spricom.zaster2.bitget;

import de.spricom.zaster2.service.BitgetApiImportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Manual tool: calls the real Bitget API and writes to the zaster2 database.
 */
@SpringBootTest
@ActiveProfiles("test")
public class BitgetApiImportServiceDemo {

    @Autowired
    private BitgetApiImportService service;

    @Test
    void importLastFinancialRecords() {
        service.importLastFinancialRecords();
    }

    @Test
    void importLatestPositions() {
        service.importLatestPositions();
    }
}
