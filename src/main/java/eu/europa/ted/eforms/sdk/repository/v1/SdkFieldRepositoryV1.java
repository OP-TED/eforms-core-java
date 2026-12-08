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
import java.text.MessageFormat;
import tools.jackson.databind.JsonNode;
import eu.europa.ted.eforms.sdk.SdkConstants;
import eu.europa.ted.eforms.sdk.SdkVersion;
import eu.europa.ted.eforms.sdk.component.SdkComponent;
import eu.europa.ted.eforms.sdk.component.SdkComponentType;
import eu.europa.ted.eforms.sdk.repository.SdkFieldRepository;
import eu.europa.ted.eforms.sdk.repository.SdkNodeRepository;

/**
 * The fields of an SDK 1, read from its fields/fields.json.
 */
@SdkComponent(versions = {"1"}, componentType = SdkComponentType.FIELD_REPOSITORY)
public class SdkFieldRepositoryV1 extends SdkFieldRepository {
  private static final long serialVersionUID = 1L;

  /**
   * @param sdkVersion the version of the SDK
   * @param json the content of fields/fields.json of that SDK version
   * @param nodeRepository the nodes of the same SDK, to link each field to its parent node; may be
   *        null to leave the parent nodes unlinked
   * @throws InstantiationException if a field cannot be created for this SDK version
   */
  public SdkFieldRepositoryV1(final SdkVersion sdkVersion, final JsonNode json,
      final SdkNodeRepository nodeRepository) throws InstantiationException {
    super(sdkVersion, json, nodeRepository);
  }

  /**
   * @param sdkVersion the version of the SDK
   * @param sdkFolder the folder of the SDK, which holds its fields, codelists and notice-types
   *        folders
   * @param nodeRepository the nodes of the same SDK, to link each field to its parent node; may be
   *        null to leave the parent nodes unlinked
   */
  public SdkFieldRepositoryV1(final SdkVersion sdkVersion, final Path sdkFolder,
      final SdkNodeRepository nodeRepository) throws InstantiationException {
    super(sdkVersion, sdkFolder.resolve(SdkConstants.SdkResource.FIELDS_JSON.getPath()),
        nodeRepository);
  }

  @Override
  protected void populateMap(final JsonNode json, final Object... context)
      throws InstantiationException {
    if (!json.path(SdkConstants.FIELDS_JSON_XML_STRUCTURE_KEY).isArray()) {
      // The fields/fwd/fields.json of an SDK 2 has a "fields" array too, in another format.
      throw new InstantiationException(MessageFormat.format(
          "The content given for the fields of SDK [{0}] has no \"{1}\" array: give the content of"
              + " {2}",
          this.sdkVersion, SdkConstants.FIELDS_JSON_XML_STRUCTURE_KEY,
          SdkConstants.SdkResource.FIELDS_JSON.getPath()));
    }
    super.populateMap(json, context);
  }
}
