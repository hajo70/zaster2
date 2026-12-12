package de.spricom.zaster2.runners;

import de.spricom.zaster2.service.BitgetApiImportService;
import de.spricom.zaster2.service.BitgetTaxRecordImportService;
import de.spricom.zaster2.service.OkxApiImportService;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@Profile("run")
public class ApiImportRunner implements ApplicationRunner {

    @Autowired
    private OkxApiImportService okxApiImportService;

    @Autowired
    private BitgetApiImportService bitgetApiImportService;

    @Autowired
    private BitgetTaxRecordImportService bitgetTaxRecordImportService;

    @Override
    public void run(@NonNull ApplicationArguments args) throws IOException {
        okxApiImportService.importLastBillDetails();
        okxApiImportService.importLatestFuturePositions();
        bitgetApiImportService.importLastFinancialRecords();
        bitgetApiImportService.importLatestPositions();
        bitgetTaxRecordImportService.importLastTaxRecords();
    }
}
