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
import eu.europa.ted.eforms.sdk.SdkVersion;
import eu.europa.ted.eforms.sdk.component.SdkComponent;
import eu.europa.ted.eforms.sdk.component.SdkComponentType;
import eu.europa.ted.eforms.sdk.repository.SdkDataTypeRepository;

/**
 * The data types of an SDK 1. SDK 1 publishes none, so they are read from the data-types.json
 * resource of this library.
 */
@SdkComponent(versions = {"1"}, componentType = SdkComponentType.DATA_TYPE_REPOSITORY)
public class SdkDataTypeRepositoryV1 extends SdkDataTypeRepository {
  private static final long serialVersionUID = 1L;

  /**
   * The list built into this library: SDK 1 has no file of data types.
   *
   * @param sdkVersion the version of the SDK
   */
  // The parameter is unused. It is declared because SdkRepositoryFactory creates its components
  // with the version of the SDK.
  public SdkDataTypeRepositoryV1(final SdkVersion sdkVersion) {
    super(readResource());
  }

  /**
   * @param sdkVersion the version of the SDK
   * @param sdkFolder the folder of the SDK, which holds its fields, codelists and notice-types
   *        folders
   */
  // Both parameters are unused: SDK 1 has no file of data types. They are declared because
  // SdkRepositoryFactory creates the data types of every SDK version with the same arguments.
  public SdkDataTypeRepositoryV1(final SdkVersion sdkVersion, final Path sdkFolder) {
    this(sdkVersion);
  }
}
