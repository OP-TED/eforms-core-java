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
package eu.europa.ted.eforms.sdk.repository.v1;

import java.nio.file.Path;
import tools.jackson.databind.JsonNode;
import eu.europa.ted.eforms.sdk.SdkConstants;
import eu.europa.ted.eforms.sdk.SdkVersion;
import eu.europa.ted.eforms.sdk.component.SdkComponent;
import eu.europa.ted.eforms.sdk.component.SdkComponentType;
import eu.europa.ted.eforms.sdk.repository.SdkNodeRepository;

/**
 * The nodes of an SDK 1, read from the xmlStructure array of its fields/fields.json.
 */
@SdkComponent(versions = {"1"}, componentType = SdkComponentType.NODE_REPOSITORY)
public class SdkNodeRepositoryV1 extends SdkNodeRepository {
  private static final long serialVersionUID = 1L;

  /**
   * @param sdkVersion the version of the SDK
   * @param json the content of fields/fields.json of that SDK version, whose xmlStructure lists
   *        the nodes
   * @throws InstantiationException if a node cannot be created for this SDK version
   */
  public SdkNodeRepositoryV1(final SdkVersion sdkVersion, final JsonNode json)
      throws InstantiationException {
    super(sdkVersion, json);
  }

  /**
   * @param sdkVersion the version of the SDK
   * @param sdkFolder the folder of the SDK, which holds its fields, codelists and notice-types
   *        folders
   */
  public SdkNodeRepositoryV1(final SdkVersion sdkVersion, final Path sdkFolder)
      throws InstantiationException {
    super(sdkVersion, sdkFolder.resolve(SdkConstants.SdkResource.FIELDS_JSON.getPath()));
  }
}
