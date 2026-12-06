package de.spricom.zaster2.config;

import de.spricom.botlib.api.bitget.config.BitgetProperties;
import de.spricom.botlib.api.bitget.service.BitgetApiClient;
import de.spricom.botlib.api.bitget.service.BitgetSignatureGenerator;
import de.spricom.botlib.api.common.config.CommonApiConfig;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * Uses the Bitget REST client from botlib. Only the client classes are imported (no component scan of the
 * botlib package), so the WebSocket price monitor and trading API are not instantiated.
 */
@Configuration
@EnableConfigurationProperties(BitgetProperties.class)
@Import({CommonApiConfig.class, BitgetApiClient.class, BitgetSignatureGenerator.class})
public class BitgetConfig {
}
