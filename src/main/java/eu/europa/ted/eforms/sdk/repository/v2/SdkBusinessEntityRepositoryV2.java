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

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import eu.europa.ted.eforms.sdk.SdkConstants.SdkResource;
import eu.europa.ted.eforms.sdk.SdkVersion;
import eu.europa.ted.eforms.sdk.component.SdkComponent;
import eu.europa.ted.eforms.sdk.component.SdkComponentType;
import eu.europa.ted.eforms.sdk.json.businessentity.BusinessEntityHierarchy;
import eu.europa.ted.eforms.sdk.json.businessentity.BusinessEntityProperties;
import eu.europa.ted.eforms.sdk.json.businessentity.NoticeComposition;
import eu.europa.ted.eforms.sdk.repository.SdkBusinessEntityRepository;
import eu.europa.ted.eforms.sdk.repository.SdkFieldRepository;
import eu.europa.ted.eforms.sdk.repository.SdkNodeRepository;

/** The SDK 2 business entity model published in the three files under fields/fwd. */
@SdkComponent(versions = {"2"}, componentType = SdkComponentType.BUSINESS_ENTITY_REPOSITORY)
public final class SdkBusinessEntityRepositoryV2 extends SdkBusinessEntityRepository {
  private static final JsonMapper MAPPER = JsonMapper.builderWithJackson2Defaults().build();

  /**
   * @param sdkVersion the version of the SDK
   * @param sdkFolder the folder of the SDK
   * @param fields the fields of the same SDK
   * @param nodes the nodes of the same SDK
   * @throws IOException if a business entity file cannot be read
   * @throws InstantiationException if a business entity cannot be created
   */
  public SdkBusinessEntityRepositoryV2(final SdkVersion sdkVersion, final Path sdkFolder,
      final SdkFieldRepository fields, final SdkNodeRepository nodes)
      throws IOException, InstantiationException {
    this(sdkVersion, read(sdkFolder, SdkResource.FIELDS_FWD_BUSINESS_ENTITY_HIERARCHY),
        read(sdkFolder, SdkResource.FIELDS_FWD_BUSINESS_ENTITY_PROPERTIES),
        read(sdkFolder, SdkResource.FIELDS_FWD_BUSINESS_ENTITY_COMPOSITION), fields, nodes);
  }

  /**
   * @param sdkVersion the version of the SDK
   * @param hierarchy the content of business-entity-hierarchy.json
   * @param properties the content of business-entity-properties.json
   * @param composition the content of business-entity-composition.json
   * @param fields the fields of the same SDK
   * @param nodes the nodes of the same SDK
   * @throws InstantiationException if a business entity cannot be created
   */
  public SdkBusinessEntityRepositoryV2(final SdkVersion sdkVersion, final JsonNode hierarchy,
      final JsonNode properties, final JsonNode composition, final SdkFieldRepository fields,
      final SdkNodeRepository nodes) throws InstantiationException {
    super(sdkVersion, MAPPER.treeToValue(hierarchy, BusinessEntityHierarchy.class),
        MAPPER.treeToValue(properties, BusinessEntityProperties.class),
        MAPPER.treeToValue(composition, NoticeComposition.class), fields, nodes);
  }

  private static JsonNode read(final Path sdkFolder, final SdkResource resource) throws IOException {
    final Path file = sdkFolder.resolve(resource.getPath());
    try (InputStream input = Files.newInputStream(file)) {
      return MAPPER.readTree(input);
    } catch (JacksonException e) {
      throw new IOException("Cannot read " + file, e);
    }
  }
}
