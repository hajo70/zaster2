package de.spricom.zaster2.okx;

import de.spricom.zaster2.service.OkxApiImportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
public class OkxApiImportServiceDemo {

    @Autowired
    private OkxApiImportService service;

    @Test
    void importLatestBillDetails() {
        service.importLastBillDetails();
    }

    @Test
    void importLatestFuturePositions() {
        service.importLatestFuturePositions();
    }
}
