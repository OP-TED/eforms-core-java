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
import java.util.Map;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
   * Creates the repository of the data types of the SDK in the given folder, with their privacy
   * masks, the attributes that their fields carry, and the code lists of their values. They are
   * read from the fields/fwd/data-types.json of the SDK, or, for an SDK that publishes no data
   * types, from the data-types.json resource of this library.
   *
   * @param sdkPath the folder of the SDK
   * @deprecated Use {@link SdkRepositoryFactory#getSdkDataTypeRepository(SdkVersion, Path)}, which
   *             finds the data types of an SDK version from the SDK version and the root SDK
   *             folder.
   */
  @Deprecated(since = "2.0.0", forRemoval = true)
  public SdkDataTypeRepository(final Path sdkPath) {
    final Path dataTypesJson =
        sdkPath.resolve(SdkConstants.SdkResource.FIELDS_FWD_DATA_TYPES.getPath());
    this.addDataTypes(Files.exists(dataTypesJson) ? readSdkFile(dataTypesJson) : readResource());
  }

  /**
   * Creates the repository of the given data types, read from a data-types.json.
   *
   * @param json the content of a data-types.json
   */
  protected SdkDataTypeRepository(final JsonNode json) {
    this.addDataTypes(json);
  }

  /**
   * Creates the repository of the data types from the data-types.json resource of this library.
   *
   * @deprecated Use {@link SdkRepositoryFactory#getSdkDataTypeRepository(SdkVersion, Path)}, which
   *             reads the data types of an SDK from the folder of that SDK. This constructor always
   *             gives the list of data types built into this library, whatever the SDK: for SDK 2,
   *             which publishes its own list, the two can differ, for example in their masking
   *             values.
   */
  @Deprecated(since = "1.10.0", forRemoval = true)
  public SdkDataTypeRepository() {
    this.addDataTypes(readResource());
  }

  private SdkDataTypeRepository(final Map<String, SdkDataType> dataTypes) {
    super(dataTypes);
  }

  /**
   * Creates a repository with the default set of SDK data types and their privacy masks. This is a
   * temporary approach until data-types.json is available in the SDK.
   *
   * @deprecated Use {@link SdkRepositoryFactory#getSdkDataTypeRepository(SdkVersion, Path)}, which
   *             also gives the attributes that the fields of each data type carry.
   */
  @Deprecated
  public static SdkDataTypeRepository createDefault() {
    SdkDataTypeRepository repository = new SdkDataTypeRepository(Map.of());

    repository.addType("text", "unpublished");
    repository.addType("text-multilingual", "unpublished");
    repository.addType("code", "unpublished");
    repository.addType("internal-code", "unpublished");
    repository.addType("id", "unpublished");
    repository.addType("id-ref", "unpublished");
    repository.addType("phone", "unpublished");
    repository.addType("email", "unpublished");
    repository.addType("url", "unpublished");
    repository.addType("date", "1970-01-01Z");
    repository.addType("zoned-date", "1970-01-01Z");
    repository.addType("time", "00:00:00Z");
    repository.addType("zoned-time", "00:00:00Z");
    repository.addType("indicator", "0");
    repository.addType("integer", "-1");
    repository.addType("number", "-1");
    repository.addType("amount", "-1");
    repository.addType("measure", "-1");
    repository.addType("duration", "-1");

    return repository;
  }

  private void addType(String id, String privacyMask) {
    this.put(id, new SdkDataType(id, privacyMask));
  }

  private void addDataTypes(final JsonNode json) {
    for (final JsonNode dataType : json.get(SdkConstants.DATA_TYPES_JSON_DATA_TYPES_KEY)) {
      final SdkDataType sdkDataType = new SdkDataType(dataType);
      this.put(sdkDataType.getId(), sdkDataType);
    }
  }

  private static JsonNode readResource() {
    try (InputStream input =
        SdkDataTypeRepository.class.getResourceAsStream(SdkConstants.DATA_TYPES_JSON_FILE_NAME)) {
      return new ObjectMapper().readTree(input);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  protected static JsonNode readSdkFile(final Path dataTypesPath) {
    try (InputStream input = Files.newInputStream(dataTypesPath)) {
      return new ObjectMapper().readTree(input);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
