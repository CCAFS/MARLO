/*****************************************************************
 * This file is part of Managing Agricultural Research for Learning &
 * Outcomes Platform (MARLO).
 * MARLO is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * at your option) any later version.
 * MARLO is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 * You should have received a copy of the GNU General Public License
 * along with MARLO. If not, see <http://www.gnu.org/licenses/>.
 *****************************************************************/

package org.cgiar.ccafs.marlo.utils.specificity;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Reads {@code specificities/specificity-metadata.json} into a {@link SpecificityMetadata} (CHG-SPECPREV-001,
 * design.md DD-2: read per request, never cached, and never throws to the caller).
 * <p>
 * A missing or invalid source yields {@link SpecificityMetadata#empty()} and one ERROR (FN-007). Entries with an
 * unknown area or effect are kept and reported once in one WARN listing the keys.
 */
public final class SpecificityMetadataLoader {

  /** Classpath location of the metadata file. */
  public static final String RESOURCE = "/specificities/specificity-metadata.json";

  private static final Logger LOG = LoggerFactory.getLogger(SpecificityMetadataLoader.class);

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private SpecificityMetadataLoader() {
  }

  /**
   * Loads the shipped metadata file.
   */
  public static SpecificityMetadata load() {
    return load(RESOURCE);
  }

  /**
   * Loads a classpath resource; never throws.
   */
  public static SpecificityMetadata load(String classpathResource) {
    try (InputStream in = SpecificityMetadataLoader.class.getResourceAsStream(classpathResource)) {
      return load(in, classpathResource);
    } catch (IOException e) {
      // Only closing the stream can fail here; reading problems are handled in load(InputStream, String).
      LOG.warn("Could not close specificity metadata resource {}: {}", classpathResource, e.getClass().getName());
      return SpecificityMetadata.empty();
    }
  }

  /**
   * Parses a stream; never throws. A null stream counts as a missing resource.
   *
   * @param in the JSON source, closed by the caller
   * @param sourceName the name used in log messages
   */
  public static SpecificityMetadata load(InputStream in, String sourceName) {
    try {
      if (in == null) {
        throw new IOException("resource not found");
      }
      SpecificityMetadata metadata = parse(MAPPER.readTree(in));
      logUnknown(metadata, sourceName);
      return metadata;
    } catch (IOException | RuntimeException e) {
      LOG.error("Specificity metadata unavailable, every specificity falls under Other. Source: {}, cause: {}",
        sourceName, e.getClass().getName());
      return SpecificityMetadata.empty();
    }
  }

  private static void logUnknown(SpecificityMetadata metadata, String sourceName) {
    if (!metadata.getKeysWithUnknownArea().isEmpty() || !metadata.getKeysWithUnknownEffects().isEmpty()) {
      LOG.warn("Specificity metadata {} unknown area keys (shown under Other): {}; unknown effect keys (dropped): {}",
        sourceName, metadata.getKeysWithUnknownArea(), metadata.getKeysWithUnknownEffects());
    }
  }

  private static SpecificityMetadata parse(JsonNode root) throws IOException {
    if (root == null || !root.isObject()) {
      throw new IOException("root is not a JSON object");
    }
    Map<String, SpecificityMetadata.Declaration> declarations = new LinkedHashMap<>();
    JsonNode specificities = root.path("specificities");
    if (specificities.isObject()) {
      specificities.fields().forEachRemaining(field -> {
        JsonNode area = field.getValue().path("area");
        declarations.put(field.getKey(),
          new SpecificityMetadata.Declaration(area.isTextual() ? area.asText() : null,
            texts(field.getValue().path("effects"))));
      });
    }
    return new SpecificityMetadata(texts(root.path("areas")), texts(root.path("effects")), declarations);
  }

  private static List<String> texts(JsonNode array) {
    List<String> values = new ArrayList<>();
    if (array.isArray()) {
      for (JsonNode item : array) {
        if (item.isTextual()) {
          values.add(item.asText());
        }
      }
    }
    return values;
  }
}
