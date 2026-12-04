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
package eu.europa.ted.eforms.sdk.repository.v2;

import java.nio.file.Path;
import tools.jackson.databind.JsonNode;
import eu.europa.ted.eforms.sdk.SdkConstants;
import eu.europa.ted.eforms.sdk.SdkVersion;
import eu.europa.ted.eforms.sdk.component.SdkComponent;
import eu.europa.ted.eforms.sdk.component.SdkComponentType;
import eu.europa.ted.eforms.sdk.repository.SdkDataTypeRepository;

/**
 * The data types of an SDK 2, read from its fields/fwd/data-types.json.
 */
@SdkComponent(versions = {"2"}, componentType = SdkComponentType.DATA_TYPE_REPOSITORY)
public class SdkDataTypeRepositoryV2 extends SdkDataTypeRepository {
  private static final long serialVersionUID = 1L;

  /**
   * @param sdkVersion the version of the SDK
   * @param json the content of fields/fwd/data-types.json of that SDK version
   */
  public SdkDataTypeRepositoryV2(final SdkVersion sdkVersion, final JsonNode json) {
    super(json);
  }

  /**
   * @param sdkVersion the version of the SDK
   * @param sdkFolder the folder of the SDK, which holds its fields, codelists and notice-types
   *        folders
   */
  public SdkDataTypeRepositoryV2(final SdkVersion sdkVersion, final Path sdkFolder) {
    super(readSdkFile(sdkFolder.resolve(SdkConstants.SdkResource.FIELDS_FWD_DATA_TYPES.getPath())));
  }
}
