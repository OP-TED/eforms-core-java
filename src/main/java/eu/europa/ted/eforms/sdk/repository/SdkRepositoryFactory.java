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
import tools.jackson.databind.JsonNode;
import eu.europa.ted.eforms.sdk.SdkConstants;
import eu.europa.ted.eforms.sdk.SdkVersion;
import eu.europa.ted.eforms.sdk.component.SdkComponent;
import eu.europa.ted.eforms.sdk.component.SdkComponentFactory;
import eu.europa.ted.eforms.sdk.component.SdkComponentType;
import eu.europa.ted.eforms.sdk.resource.SdkResourceLoader;

/**
 * Gives the repositories of an SDK version, from the root SDK folder, from the folder of the SDK
 * itself, or, for an application that has no SDK folder but the content of its files, from that
 * content. Where SDK versions keep the same metadata in different files, each version has its own
 * repository, registered with {@link SdkComponent} for its major version.
 *
 * <p>
 * Every method fails with an {@link InstantiationException} when it cannot read what it needs for
 * the SDK version: the version is not supported, a file or folder it reads is missing or cannot be
 * read, or the content it is given is not that of the expected file. The message gives the reason.
 * When another error is the reason, for example the error of the file system, it is kept as the
 * cause. Null arguments are programming errors and are not reported this way.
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
   * Gives the nodes of an SDK version from the content of its file of nodes, as the application has
   * it, instead of from a folder.
   *
   * @param sdkVersion the version of the SDK
   * @param nodesJson the content of the file of the nodes: fields/fields.json for SDK 1, whose
   *        xmlStructure lists the nodes; fields/fwd/nodes.json for SDK 2
   * @return the nodes of that SDK, by identifier
   * @throws InstantiationException if the version is not supported, the content is not that of the
   *         file of the nodes, or a node cannot be created
   */
  public static SdkNodeRepository getSdkNodeRepositoryFromJson(final SdkVersion sdkVersion,
      final JsonNode nodesJson) throws InstantiationException {
    Validate.notNull(nodesJson, "Undefined content of the file of the nodes");
    requireSupport(sdkVersion, SdkComponentType.NODE_REPOSITORY);
    requireKey(sdkVersion, nodesJson, isSdk1(sdkVersion)
        ? SdkConstants.FIELDS_JSON_XML_STRUCTURE_KEY
        : SdkConstants.NODES_JSON_NODES_KEY, "nodes");
    return SdkRepositoryFactory.INSTANCE.getComponentImpl(sdkVersion,
        SdkComponentType.NODE_REPOSITORY, SdkNodeRepository.class, sdkVersion, nodesJson);
  }

  /**
   * Gives the fields of an SDK version from the content of its file of fields, as the application
   * has it, instead of from a folder. The fields are linked to their parent nodes, to their
   * attributes and, for SDK 2, to the fields that hold their disclosure data, as when they are read
   * from a folder.
   *
   * @param sdkVersion the version of the SDK
   * @param fieldsJson the content of the file of the fields: fields/fields.json for SDK 1,
   *        fields/fwd/fields.json for SDK 2
   * @param nodeRepository the nodes of the same SDK, to link each field to its parent node; may be
   *        null to leave the parent nodes unlinked
   * @return the fields of that SDK, by identifier
   * @throws InstantiationException if the version is not supported, the content is not that of the
   *         file of the fields, or a field cannot be created
   */
  public static SdkFieldRepository getSdkFieldRepositoryFromJson(final SdkVersion sdkVersion,
      final JsonNode fieldsJson, final SdkNodeRepository nodeRepository)
      throws InstantiationException {
    Validate.notNull(fieldsJson, "Undefined content of the file of the fields");
    requireSupport(sdkVersion, SdkComponentType.FIELD_REPOSITORY);
    // The repositories also refuse a file of fields in the format of the other major version.
    requireKey(sdkVersion, fieldsJson, SdkConstants.FIELDS_JSON_FIELDS_KEY, "fields");
    return SdkRepositoryFactory.INSTANCE.getComponentImpl(sdkVersion,
        SdkComponentType.FIELD_REPOSITORY, SdkFieldRepository.class, sdkVersion, fieldsJson,
        nodeRepository);
  }

  /**
   * Gives the data types of an SDK version from the content of its file of data types, as the
   * application has it, instead of from a folder. SDK 1 has no file of data types: as from a
   * folder, its data types are the list built into this library, and any content given is ignored.
   *
   * @param sdkVersion the version of the SDK
   * @param dataTypesJson the content of fields/fwd/data-types.json for SDK 2; for SDK 1, ignored,
   *        and may be null
   * @return the data types of that SDK, by identifier
   * @throws InstantiationException if the version is not supported, the content of the data types
   *         of an SDK 2 is missing or is not that of the file of the data types, or the list built
   *         into this library cannot be read
   */
  public static SdkDataTypeRepository getSdkDataTypeRepositoryFromJson(
      final SdkVersion sdkVersion, final JsonNode dataTypesJson) throws InstantiationException {
    requireSupport(sdkVersion, SdkComponentType.DATA_TYPE_REPOSITORY);
    if (isSdk1(sdkVersion)) {
      // The repository of SDK 1 reads the list built into this library.
      return SdkRepositoryFactory.INSTANCE.getComponentImpl(sdkVersion,
          SdkComponentType.DATA_TYPE_REPOSITORY, SdkDataTypeRepository.class, sdkVersion);
    }
    if (dataTypesJson == null) {
      throw new InstantiationException(MessageFormat.format(
          "SDK [{0}] needs its data types: give the content of {1}", sdkVersion,
          SdkConstants.SdkResource.FIELDS_FWD_DATA_TYPES.getPath()));
    }
    requireKey(sdkVersion, dataTypesJson, SdkConstants.DATA_TYPES_JSON_DATA_TYPES_KEY,
        "data types");
    return SdkRepositoryFactory.INSTANCE.getComponentImpl(sdkVersion,
        SdkComponentType.DATA_TYPE_REPOSITORY, SdkDataTypeRepository.class, sdkVersion,
        dataTypesJson);
  }

  /**
   * Loads the business entities for a version under the SDK root.
   * @param sdkVersion the version of the SDK
   * @param sdkRootPath the root holding one folder per SDK version
   * @param fields the fields of the same SDK
   * @param nodes the nodes of the same SDK
   * @return the business entities and the composition rooted at Notice
   * @throws InstantiationException if the version is unsupported or the model cannot be loaded
   */
  public static SdkBusinessEntityRepository getSdkBusinessEntityRepository(
      final SdkVersion sdkVersion, final Path sdkRootPath, final SdkFieldRepository fields,
      final SdkNodeRepository nodes) throws InstantiationException {
    return getSdkBusinessEntityRepositoryFromFolder(sdkVersion,
        SdkResourceLoader.getSdkFolder(sdkVersion, sdkRootPath), fields, nodes);
  }

  /**
   * Loads the three business entity files from the folder of one SDK.
   * @param sdkVersion the version of the SDK
   * @param sdkFolder the folder containing fields/fwd
   * @param fields the fields of the same SDK
   * @param nodes the nodes of the same SDK
   * @return the business entities and the composition rooted at Notice
   * @throws InstantiationException if the version is unsupported or the model cannot be loaded
   */
  public static SdkBusinessEntityRepository getSdkBusinessEntityRepositoryFromFolder(
      final SdkVersion sdkVersion, final Path sdkFolder, final SdkFieldRepository fields,
      final SdkNodeRepository nodes) throws InstantiationException {
    requireSupport(sdkVersion, SdkComponentType.BUSINESS_ENTITY_REPOSITORY, sdkFolder);
    Validate.notNull(fields, "Undefined SDK fields");
    Validate.notNull(nodes, "Undefined SDK nodes");
    return INSTANCE.getComponentImpl(sdkVersion, SdkComponentType.BUSINESS_ENTITY_REPOSITORY,
        SdkBusinessEntityRepository.class, sdkVersion, sdkFolder, fields, nodes);
  }

  /**
   * Loads the same model from the contents of the three SDK files.
   * @param sdkVersion the version of the SDK
   * @param hierarchy the content of business-entity-hierarchy.json
   * @param properties the content of business-entity-properties.json
   * @param composition the content of business-entity-composition.json
   * @param fields the fields of the same SDK
   * @param nodes the nodes of the same SDK
   * @return the business entities and the composition rooted at Notice
   * @throws InstantiationException if the version is unsupported or the model cannot be loaded
   */
  public static SdkBusinessEntityRepository getSdkBusinessEntityRepositoryFromJson(
      final SdkVersion sdkVersion, final JsonNode hierarchy, final JsonNode properties,
      final JsonNode composition, final SdkFieldRepository fields, final SdkNodeRepository nodes)
      throws InstantiationException {
    requireSupport(sdkVersion, SdkComponentType.BUSINESS_ENTITY_REPOSITORY);
    Validate.notNull(hierarchy, "Undefined business entity hierarchy");
    Validate.notNull(properties, "Undefined business entity properties");
    Validate.notNull(composition, "Undefined business entity composition");
    Validate.notNull(fields, "Undefined SDK fields");
    Validate.notNull(nodes, "Undefined SDK nodes");
    return INSTANCE.getComponentImpl(sdkVersion, SdkComponentType.BUSINESS_ENTITY_REPOSITORY,
        SdkBusinessEntityRepository.class, sdkVersion, hierarchy, properties, composition, fields, nodes);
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
   * Gives the notice subtypes of an SDK version from the content of its notice-types.json, as the
   * application has it, instead of from a folder.
   *
   * @param sdkVersion the version of the SDK
   * @param noticeTypesJson the content of notice-types/notice-types.json of that SDK version
   * @return the notice subtypes of that SDK, by identifier
   * @throws InstantiationException if the version is not supported, the content is not that of
   *         notice-types.json, or a notice subtype cannot be created
   */
  public static SdkNoticeTypeRepository getSdkNoticeTypeRepositoryFromJson(
      final SdkVersion sdkVersion, final JsonNode noticeTypesJson) throws InstantiationException {
    Validate.notNull(noticeTypesJson, "Undefined content of the file of the notice types");
    requireSupport(sdkVersion, SdkComponentType.NOTICE_TYPE);
    requireKey(sdkVersion, noticeTypesJson, SdkConstants.NOTICE_TYPES_JSON_SUBTYPES_KEY,
        "notice types");
    try {
      return new SdkNoticeTypeRepository(sdkVersion, noticeTypesJson);
    } catch (final RuntimeException e) {
      final InstantiationException failure = new InstantiationException(MessageFormat.format(
          "Failed to read the notice types of SDK [{0}] from the given content. Error was: {1}",
          sdkVersion, e.getMessage()));
      failure.initCause(e);
      throw failure;
    }
  }

  private static boolean isSdk1(final SdkVersion sdkVersion) {
    return "1".equals(sdkVersion.getMajor());
  }

  /**
   * Checks that the content given for a repository is that of the file it is read from: the
   * content has the array that the repository reads.
   */
  private static void requireKey(final SdkVersion sdkVersion, final JsonNode json,
      final String key, final String what) throws InstantiationException {
    if (!json.path(key).isArray()) {
      throw new InstantiationException(MessageFormat.format(
          "The content given for the {0} of SDK [{1}] has no \"{2}\" array: is it the right file?",
          what, sdkVersion, key));
    }
  }

  /**
   * Checks the arguments, and that this library has the components that the repository needs for
   * the major version of the SDK.
   */
  private static void requireSupport(final SdkVersion sdkVersion,
      final SdkComponentType componentType, final Path sdkFolder) throws InstantiationException {
    Validate.notNull(sdkFolder, "Undefined SDK folder");
    requireSupport(sdkVersion, componentType);
  }

  /**
   * Checks the SDK version, and that this library has the components that the repository needs for
   * its major version.
   */
  private static void requireSupport(final SdkVersion sdkVersion,
      final SdkComponentType componentType) throws InstantiationException {
    Validate.notNull(sdkVersion, "Undefined SDK version");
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
