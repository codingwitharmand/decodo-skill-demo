package com.cwa.freshdocs.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings for the Decodo Web Data API.
 *
 * @param baseUrl the API base URL
 * @param apiKey  the API key, read from the DECODO_API_KEY environment variable
 */
@ConfigurationProperties("decodo")
public record DecodoProperties(
        @DefaultValue("https://data.decodo.com/v1") String baseUrl,
        String apiKey) {

    public boolean hasApiKey() {
        return apiKey != null && !apiKey.isBlank();
    }

    @Override
    public String toString() {
        // Never expose the API key.
        return "DecodoProperties[baseUrl=" + baseUrl + ", apiKey=" + (hasApiKey() ? "***" : "<unset>") + "]";
    }
}
