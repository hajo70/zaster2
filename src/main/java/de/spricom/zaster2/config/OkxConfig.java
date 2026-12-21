package de.spricom.zaster2.config;

import de.spricom.botlib.api.common.config.CommonApiConfig;
import de.spricom.botlib.api.okx.config.OkxProperties;
import de.spricom.botlib.api.okx.service.OkxApiClient;
import de.spricom.botlib.api.okx.service.OkxApiClientFactory;
import de.spricom.botlib.api.okx.service.OkxSignatureGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * Uses the OKX REST client from botlib. Only the client classes are imported (no component scan of the
 * botlib package), so the WebSocket price monitor and trading API are not instantiated.
 */
@Configuration
@EnableConfigurationProperties(OkxProperties.class)
@Import({CommonApiConfig.class, OkxApiClientFactory.class, OkxSignatureGenerator.class})
public class OkxConfig {

    /**
     * The client of the account whose data is imported, configured by {@code zaster2.okx.account}.
     */
    @Bean
    OkxApiClient okxApiClient(OkxApiClientFactory clientFactory, @Value("${zaster2.okx.account}") String account) {
        return clientFactory.forAccount(account);
    }
}
