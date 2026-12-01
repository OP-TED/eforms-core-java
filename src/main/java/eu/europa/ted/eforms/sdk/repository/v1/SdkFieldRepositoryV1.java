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
import eu.europa.ted.eforms.sdk.SdkConstants;
import eu.europa.ted.eforms.sdk.component.SdkComponent;
import eu.europa.ted.eforms.sdk.component.SdkComponentType;
import eu.europa.ted.eforms.sdk.repository.SdkFieldRepository;
import eu.europa.ted.eforms.sdk.repository.SdkNodeRepository;
import eu.europa.ted.eforms.sdk.resource.SdkResourceLoader;

/**
 * The fields of an SDK 1, read from its fields/fields.json.
 */
@SdkComponent(versions = {"1"}, componentType = SdkComponentType.FIELD_REPOSITORY)
public class SdkFieldRepositoryV1 extends SdkFieldRepository {
  private static final long serialVersionUID = 1L;

  /**
   * @param sdkVersion the version of the SDK
   * @param sdkRootPath the root SDK folder, which holds one folder per SDK version
   * @param nodeRepository the nodes of the same SDK, to link each field to its parent node; may be
   *        null to leave the parent nodes unlinked
   */
  // The constructor of the base class is deprecated because applications should not choose the
  // file to read. They use SdkRepositoryFactory, which creates this class, and this class passes
  // the file of its own SDK version.
  @SuppressWarnings("removal")
  public SdkFieldRepositoryV1(final String sdkVersion, final Path sdkRootPath,
      final SdkNodeRepository nodeRepository) throws InstantiationException {
    super(sdkVersion, SdkResourceLoader.getResourceAsPath(sdkVersion,
        SdkConstants.SdkResource.FIELDS_JSON, sdkRootPath), nodeRepository);
  }
}
