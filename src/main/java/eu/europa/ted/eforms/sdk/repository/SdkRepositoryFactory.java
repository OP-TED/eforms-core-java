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

import java.nio.file.Path;
import java.text.MessageFormat;
import org.apache.commons.lang3.Validate;
import eu.europa.ted.eforms.sdk.SdkConstants;
import eu.europa.ted.eforms.sdk.SdkVersion;
import eu.europa.ted.eforms.sdk.component.SdkComponent;
import eu.europa.ted.eforms.sdk.component.SdkComponentFactory;
import eu.europa.ted.eforms.sdk.component.SdkComponentType;
import eu.europa.ted.eforms.sdk.resource.SdkResourceLoader;

/**
 * Gives the repositories of an SDK version, from the root SDK folder or from the folder of the SDK
 * itself. Where SDK versions keep the same metadata in different files, each version has its own
 * repository, registered with {@link SdkComponent} for its major version.
 *
 * <p>
 * Every method fails with an {@link InstantiationException} when it cannot read what it needs for
 * the SDK version: the version is not supported, or a file or folder it reads is missing or cannot
 * be read. The message gives the reason. When another error is the reason, for example the error
 * of the file system, it is kept as the cause. Null arguments are programming errors and are not
 * reported this way.
 * </p>
 */
public class SdkRepositoryFactory extends SdkComponentFactory {
  public static final SdkRepositoryFactory INSTANCE = new SdkRepositoryFactory();

  private SdkRepositoryFactory() {
    super();
  }

  /**
   * @param sdkVersion the version of the SDK
   * @param sdkRootPath the root SDK folder, which holds one folder per SDK version
   * @return the nodes of that SDK, by identifier
   * @throws InstantiationException if the nodes cannot be read for this SDK version
   */
  public static SdkNodeRepository getSdkNodeRepository(final SdkVersion sdkVersion,
      final Path sdkRootPath) throws InstantiationException {
    return getSdkNodeRepositoryFromFolder(sdkVersion,
        SdkResourceLoader.getSdkFolder(sdkVersion, sdkRootPath));
  }

  /**
   * @param sdkVersion the version of the SDK
   * @param sdkFolder the folder of the SDK, which holds its fields, codelists and notice-types
   *        folders
   * @return the nodes of that SDK, by identifier
   * @throws InstantiationException if the nodes cannot be read for this SDK version
   */
  public static SdkNodeRepository getSdkNodeRepositoryFromFolder(final SdkVersion sdkVersion,
      final Path sdkFolder) throws InstantiationException {
    requireSupport(sdkVersion, SdkComponentType.NODE_REPOSITORY, sdkFolder);
    return SdkRepositoryFactory.INSTANCE.getComponentImpl(sdkVersion,
        SdkComponentType.NODE_REPOSITORY, SdkNodeRepository.class, sdkVersion, sdkFolder);
  }

  /**
   * @param sdkVersion the version of the SDK
   * @param sdkRootPath the root SDK folder, which holds one folder per SDK version
   * @param nodeRepository the nodes of the same SDK, to link each field to its parent node; may be
   *        null to leave the parent nodes unlinked
   * @return the fields of that SDK, by identifier
   * @throws InstantiationException if the fields cannot be read for this SDK version
   */
  public static SdkFieldRepository getSdkFieldRepository(final SdkVersion sdkVersion,
      final Path sdkRootPath, final SdkNodeRepository nodeRepository)
      throws InstantiationException {
    return getSdkFieldRepositoryFromFolder(sdkVersion,
        SdkResourceLoader.getSdkFolder(sdkVersion, sdkRootPath), nodeRepository);
  }

  /**
   * @param sdkVersion the version of the SDK
   * @param sdkFolder the folder of the SDK, which holds its fields, codelists and notice-types
   *        folders
   * @param nodeRepository the nodes of the same SDK, to link each field to its parent node; may be
   *        null to leave the parent nodes unlinked
   * @return the fields of that SDK, by identifier
   * @throws InstantiationException if the fields cannot be read for this SDK version
   */
  public static SdkFieldRepository getSdkFieldRepositoryFromFolder(final SdkVersion sdkVersion,
      final Path sdkFolder, final SdkNodeRepository nodeRepository)
      throws InstantiationException {
    requireSupport(sdkVersion, SdkComponentType.FIELD_REPOSITORY, sdkFolder);
    return SdkRepositoryFactory.INSTANCE.getComponentImpl(sdkVersion,
        SdkComponentType.FIELD_REPOSITORY, SdkFieldRepository.class, sdkVersion, sdkFolder,
        nodeRepository);
  }

  /**
   * @param sdkVersion the version of the SDK
   * @param sdkRootPath the root SDK folder, which holds one folder per SDK version
   * @return the data types of that SDK, by identifier
   * @throws InstantiationException if the data types cannot be read for this SDK version
   */
  public static SdkDataTypeRepository getSdkDataTypeRepository(final SdkVersion sdkVersion,
      final Path sdkRootPath) throws InstantiationException {
    return getSdkDataTypeRepositoryFromFolder(sdkVersion,
        SdkResourceLoader.getSdkFolder(sdkVersion, sdkRootPath));
  }

  /**
   * @param sdkVersion the version of the SDK
   * @param sdkFolder the folder of the SDK, which holds its fields, codelists and notice-types
   *        folders
   * @return the data types of that SDK, by identifier
   * @throws InstantiationException if the data types cannot be read for this SDK version
   */
  public static SdkDataTypeRepository getSdkDataTypeRepositoryFromFolder(
      final SdkVersion sdkVersion, final Path sdkFolder) throws InstantiationException {
    requireSupport(sdkVersion, SdkComponentType.DATA_TYPE_REPOSITORY, sdkFolder);
    return SdkRepositoryFactory.INSTANCE.getComponentImpl(sdkVersion,
        SdkComponentType.DATA_TYPE_REPOSITORY, SdkDataTypeRepository.class, sdkVersion,
        sdkFolder);
  }

  /**
   * @param sdkVersion the version of the SDK
   * @param sdkRootPath the root SDK folder, which holds one folder per SDK version
   * @return the code lists of that SDK, by identifier
   * @throws InstantiationException if the code lists cannot be read for this SDK version
   */
  public static SdkCodelistRepository getSdkCodelistRepository(final SdkVersion sdkVersion,
      final Path sdkRootPath) throws InstantiationException {
    return getSdkCodelistRepositoryFromFolder(sdkVersion,
        SdkResourceLoader.getSdkFolder(sdkVersion, sdkRootPath));
  }

  /**
   * @param sdkVersion the version of the SDK
   * @param sdkFolder the folder of the SDK, which holds its fields, codelists and notice-types
   *        folders
   * @return the code lists of that SDK, by identifier
   * @throws InstantiationException if the code lists cannot be read for this SDK version
   */
  public static SdkCodelistRepository getSdkCodelistRepositoryFromFolder(
      final SdkVersion sdkVersion, final Path sdkFolder) throws InstantiationException {
    requireSupport(sdkVersion, SdkComponentType.CODELIST, sdkFolder);
    final Path codelistsFolder = sdkFolder.resolve(SdkConstants.SdkResource.CODELISTS.getPath());
    try {
      return new SdkCodelistRepository(sdkVersion, codelistsFolder);
    } catch (final RuntimeException e) {
      throw cannotRead("code lists", sdkVersion, codelistsFolder, e);
    }
  }

  /**
   * @param sdkVersion the version of the SDK
   * @param sdkRootPath the root SDK folder, which holds one folder per SDK version
   * @return the notice subtypes of that SDK, by identifier
   * @throws InstantiationException if the notice types cannot be read for this SDK version
   */
  public static SdkNoticeTypeRepository getSdkNoticeTypeRepository(final SdkVersion sdkVersion,
      final Path sdkRootPath) throws InstantiationException {
    return getSdkNoticeTypeRepositoryFromFolder(sdkVersion,
        SdkResourceLoader.getSdkFolder(sdkVersion, sdkRootPath));
  }

  /**
   * @param sdkVersion the version of the SDK
   * @param sdkFolder the folder of the SDK, which holds its fields, codelists and notice-types
   *        folders
   * @return the notice subtypes of that SDK, by identifier
   * @throws InstantiationException if the notice types cannot be read for this SDK version
   */
  public static SdkNoticeTypeRepository getSdkNoticeTypeRepositoryFromFolder(
      final SdkVersion sdkVersion, final Path sdkFolder) throws InstantiationException {
    requireSupport(sdkVersion, SdkComponentType.NOTICE_TYPE, sdkFolder);
    final Path noticeTypesFile =
        sdkFolder.resolve(SdkConstants.SdkResource.NOTICE_TYPES_JSON.getPath());
    try {
      return new SdkNoticeTypeRepository(sdkVersion, noticeTypesFile);
    } catch (final RuntimeException e) {
      throw cannotRead("notice types", sdkVersion, noticeTypesFile, e);
    }
  }

  /**
   * Checks the arguments, and that this library has the components that the repository needs for
   * the major version of the SDK.
   */
  private static void requireSupport(final SdkVersion sdkVersion,
      final SdkComponentType componentType, final Path sdkFolder) throws InstantiationException {
    Validate.notNull(sdkVersion, "Undefined SDK version");
    Validate.notNull(sdkFolder, "Undefined SDK folder");
    if (!SdkRepositoryFactory.INSTANCE.isSupported(sdkVersion, componentType)) {
      throw new InstantiationException(
          MessageFormat.format("SDK [{0}] is not supported: there is no [{1}] for it",
              sdkVersion, componentType));
    }
  }

  private static InstantiationException cannotRead(final String what,
      final SdkVersion sdkVersion, final Path path, final Exception reason) {
    final InstantiationException failure = new InstantiationException(
        MessageFormat.format("Failed to read the {0} of SDK [{1}] from [{2}]. Error was: {3}",
            what, sdkVersion, path, reason.getMessage()));
    failure.initCause(reason);
    return failure;
  }
}
