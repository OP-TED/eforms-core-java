/*
 * Copyright 2026 European Union
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the European
 * Commission – subsequent versions of the EUPL (the "Licence"); You may not use this work except in
 * compliance with the Licence. You may obtain a copy of the Licence at:
 * https://joinup.ec.europa.eu/software/page/eupl
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the Licence
 * is distributed on an "AS IS" basis, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the Licence for the specific language governing permissions and limitations under
 * the Licence.
 */
package eu.europa.ted.eforms.sdk.repository;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import eu.europa.ted.eforms.sdk.SdkConstants;
import eu.europa.ted.eforms.sdk.SdkVersion;
import eu.europa.ted.eforms.sdk.entity.SdkDataType;

/**
 * Repository of SDK data types.
 *
 * <p>
 * SDK 2 publishes its data types in fields/fwd/data-types.json (TEDEFO-5231). SDK 1 publishes
 * none, so its data types come from the data-types.json resource of this library, which has the
 * same format. The repository of an SDK version, which knows where its data types come from, is
 * given by {@link SdkRepositoryFactory#getSdkDataTypeRepository(SdkVersion, Path)}.
 * </p>
 */
public class SdkDataTypeRepository extends HashMap<String, SdkDataType> {
  private static final long serialVersionUID = 1L;

  /**
   * Creates the repository of the given data types, read from a data-types.json.
   *
   * @param json the content of a data-types.json
   */
  protected SdkDataTypeRepository(final JsonNode json) {
    this.addDataTypes(json);
  }

  private void addDataTypes(final JsonNode json) {
    for (final JsonNode dataType : json.get(SdkConstants.DATA_TYPES_JSON_DATA_TYPES_KEY)) {
      final SdkDataType sdkDataType = new SdkDataType(dataType);
      this.put(sdkDataType.getId(), sdkDataType);
    }
  }

  protected static JsonNode readResource() {
    try (InputStream input =
        SdkDataTypeRepository.class.getResourceAsStream(SdkConstants.DATA_TYPES_JSON_FILE_NAME)) {
      return new ObjectMapper().readTree(input);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    } catch (JacksonException e) {
      // Jackson 3 reports a parsing failure with an unchecked exception; keep reporting it as before.
      throw new UncheckedIOException(new IOException(e.getMessage(), e));
    }
  }

  protected static JsonNode readSdkFile(final Path dataTypesPath) {
    try (InputStream input = Files.newInputStream(dataTypesPath)) {
      return new ObjectMapper().readTree(input);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    } catch (JacksonException e) {
      // Jackson 3 reports a parsing failure with an unchecked exception; keep reporting it as before.
      throw new UncheckedIOException(new IOException(e.getMessage(), e));
    }
  }
}
