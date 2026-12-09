package com.cwa.freshdocs.client;

import com.cwa.freshdocs.client.model.MapResponse;
import com.cwa.freshdocs.client.model.MapResult;
import com.cwa.freshdocs.client.model.OrganicResult;
import com.cwa.freshdocs.client.model.SearchResponse;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class SampleDeserializationTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void deserializesSearchSample() {
        SearchResponse response = mapper.readValue(Path.of("samples/search.json").toFile(), SearchResponse.class);

        assertThat(response.status()).isEqualTo("done");
        assertThat(response.organic()).hasSize(9);
        assertThat(response.organic()).extracting(OrganicResult::rank).containsExactly(1, 2, 3, 4, 5, 6, 7, 8, 9);

        OrganicResult first = response.organic().getFirst();
        assertThat(first.title()).isEqualTo("PC Laptop, Notebook - Best Buy");
        assertThat(first.link()).startsWith("https://www.bestbuy.com/site/laptop-computers/");
        assertThat(first.description()).isNotBlank();
    }

    @Test
    void deserializesMapSample() {
        MapResponse response = mapper.readValue(Path.of("samples/map.json").toFile(), MapResponse.class);

        assertThat(response.results()).hasSize(1);
        MapResult result = response.results().getFirst();
        assertThat(result.url()).isEqualTo("https://decodo.com");
        assertThat(result.statusCode()).isEqualTo(200);
        assertThat(result.mapId()).isEqualTo("c85a455c-d0fd-4b92-acb9-cd673444a2c9");
        assertThat(result.content().total()).isEqualTo(124);
        assertThat(result.content().links()).hasSize(124);

        assertThat(response.urls())
                .hasSize(124)
                .startsWith("https://decodo.com/legal", "https://decodo.com/")
                .endsWith("https://decodo.com/scraping/amazon/asin");
    }
}
