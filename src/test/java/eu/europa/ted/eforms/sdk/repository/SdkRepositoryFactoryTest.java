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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import eu.europa.ted.eforms.sdk.SdkVersion;
import org.junit.jupiter.api.function.Executable;
import eu.europa.ted.eforms.sdk.entity.v1.SdkCodelistV1;
import eu.europa.ted.eforms.sdk.entity.v1.SdkNoticeSubtypeV1;
import eu.europa.ted.eforms.sdk.entity.v2.SdkCodelistV2;
import eu.europa.ted.eforms.sdk.entity.v2.SdkNoticeSubtypeV2;

/**
 * Verifies that the repositories of each SDK version are read from the folder of that version, found
 * under the root SDK folder or given directly.
 */
class SdkRepositoryFactoryTest {

  private static final SdkVersion SDK_1 = new SdkVersion("1.16");

  private static final SdkVersion SDK_2 = new SdkVersion("2.0");

  /**
   * The root SDK folder, which holds one folder per SDK version. The two hold different code lists
   * and notice types on purpose, so that a test can tell which one was read.
   */
  private static final Path SDK_ROOT = Path.of("src", "test", "resources", "sdk-fixture");

  @Test
  void testTheCodelistsAreReadFromTheFolderOfTheSdkVersion() {
    final SdkCodelistRepository ofSdk1 =
        SdkRepositoryFactory.getSdkCodelistRepository(SDK_1, SDK_ROOT);
    final SdkCodelistRepository ofSdk2 =
        SdkRepositoryFactory.getSdkCodelistRepository(SDK_2, SDK_ROOT);

    assertTrue(ofSdk1.get("accessibility") instanceof SdkCodelistV1);
    assertNull(ofSdk1.get("criterion"));
    assertTrue(ofSdk2.get("criterion") instanceof SdkCodelistV2);
    assertNull(ofSdk2.get("accessibility"));
  }

  @Test
  void testTheNoticeTypesAreReadFromTheFolderOfTheSdkVersion() throws InstantiationException {
    final SdkNoticeTypeRepository ofSdk1 =
        SdkRepositoryFactory.getSdkNoticeTypeRepository(SDK_1, SDK_ROOT);
    final SdkNoticeTypeRepository ofSdk2 =
        SdkRepositoryFactory.getSdkNoticeTypeRepository(SDK_2, SDK_ROOT);

    assertEquals(1, ofSdk1.size());
    assertTrue(ofSdk1.get("1") instanceof SdkNoticeSubtypeV1);
    assertEquals(1, ofSdk2.size());
    assertTrue(ofSdk2.get("16") instanceof SdkNoticeSubtypeV2);
  }

  /** The data types of SDK 1, which publishes none, come from the resource of this library. */
  @Test
  void testTheDataTypesOfSdk1ComeFromTheResource() throws InstantiationException {
    final SdkDataTypeRepository resource =
        new SdkDataTypeRepository(SdkDataTypeRepository.readResource());

    assertEquals(resource, SdkRepositoryFactory.getSdkDataTypeRepository(SDK_1, SDK_ROOT));
  }

  /** A root without the folder of the requested SDK version is an error that names the folder. */
  @Test
  void testAMissingSdkVersionIsAnErrorThatNamesItsFolder() {
    assertNamesTheMissingFolder(SDK_ROOT.resolve("1.99"),
        () -> SdkRepositoryFactory.getSdkNodeRepository(new SdkVersion("1.99"), SDK_ROOT));
    assertNamesTheMissingFolder(SDK_ROOT.resolve("2.99"),
        () -> SdkRepositoryFactory.getSdkFieldRepository(new SdkVersion("2.99"), SDK_ROOT, null));
    assertNamesTheMissingFolder(SDK_ROOT.resolve("2.99"),
        () -> SdkRepositoryFactory.getSdkDataTypeRepository(new SdkVersion("2.99"), SDK_ROOT));
    assertNamesTheMissingFolder(SDK_ROOT.resolve("2.99"),
        () -> SdkRepositoryFactory.getSdkCodelistRepository(new SdkVersion("2.99"), SDK_ROOT));
    assertNamesTheMissingFolder(SDK_ROOT.resolve("2.99"),
        () -> SdkRepositoryFactory.getSdkNoticeTypeRepository(new SdkVersion("2.99"), SDK_ROOT));
  }

  /**
   * A repository whose file is missing from the folder of the SDK is an error that names the file,
   * and keeps the reason as its cause. SDK 2 is read only from fields/fwd.
   */
  @Test
  void testAMissingFileIsAnErrorThatNamesIt(@TempDir final Path emptySdkFolder) {
    assertNamesTheMissingFile(emptySdkFolder.resolve(Path.of("fields", "fields.json")),
        () -> SdkRepositoryFactory.getSdkNodeRepositoryFromFolder(SDK_1, emptySdkFolder));
    assertNamesTheMissingFile(emptySdkFolder.resolve(Path.of("fields", "fields.json")),
        () -> SdkRepositoryFactory.getSdkFieldRepositoryFromFolder(SDK_1, emptySdkFolder, null));
    assertNamesTheMissingFile(emptySdkFolder.resolve(Path.of("fields", "fwd", "nodes.json")),
        () -> SdkRepositoryFactory.getSdkNodeRepositoryFromFolder(SDK_2, emptySdkFolder));
    assertNamesTheMissingFile(emptySdkFolder.resolve(Path.of("fields", "fwd", "fields.json")),
        () -> SdkRepositoryFactory.getSdkFieldRepositoryFromFolder(SDK_2, emptySdkFolder, null));
    assertNamesTheMissingFile(emptySdkFolder.resolve(Path.of("fields", "fwd", "data-types.json")),
        () -> SdkRepositoryFactory.getSdkDataTypeRepositoryFromFolder(SDK_2, emptySdkFolder));
  }

  /**
   * The folder of an SDK can be anywhere and have any name: the repositories read from it are the
   * same as those read from the root SDK folder.
   */
  @Test
  void testTheRepositoriesAreReadFromAFolderOfAnyName(@TempDir final Path anywhere)
      throws IOException, InstantiationException {
    for (final SdkVersion sdkVersion : new SdkVersion[] {SDK_1, SDK_2}) {
      final Path sdkFolder = anywhere.resolve("any-name-" + sdkVersion.getMajor());
      copyFolder(SDK_ROOT.resolve(sdkVersion.toString()), sdkFolder);

      final SdkNodeRepository nodes =
          SdkRepositoryFactory.getSdkNodeRepositoryFromFolder(sdkVersion, sdkFolder);
      assertEquals(SdkRepositoryFactory.getSdkNodeRepository(sdkVersion, SDK_ROOT).keySet(),
          nodes.keySet());
      assertEquals(
          SdkRepositoryFactory.getSdkFieldRepository(sdkVersion, SDK_ROOT, null).keySet(),
          SdkRepositoryFactory.getSdkFieldRepositoryFromFolder(sdkVersion, sdkFolder, nodes)
              .keySet());
      assertEquals(SdkRepositoryFactory.getSdkDataTypeRepository(sdkVersion, SDK_ROOT),
          SdkRepositoryFactory.getSdkDataTypeRepositoryFromFolder(sdkVersion, sdkFolder));
      assertEquals(
          SdkRepositoryFactory.getSdkNoticeTypeRepository(sdkVersion, SDK_ROOT).keySet(),
          SdkRepositoryFactory.getSdkNoticeTypeRepositoryFromFolder(sdkVersion, sdkFolder)
              .keySet());
      assertNotNull(SdkRepositoryFactory.getSdkCodelistRepositoryFromFolder(sdkVersion, sdkFolder)
          .get(SDK_1.equals(sdkVersion) ? "accessibility" : "criterion"));
    }
  }

  private static void assertNamesTheMissingFolder(final Path missingFolder,
      final Executable loading) {
    final IllegalArgumentException e = assertThrows(IllegalArgumentException.class, loading);

    assertTrue(e.getMessage().contains(missingFolder.toAbsolutePath().toString()), e.getMessage());
  }

  private static void assertNamesTheMissingFile(final Path missingFile, final Executable loading) {
    final InstantiationException e = assertThrows(InstantiationException.class, loading);

    assertTrue(e.getMessage().contains(missingFile.toString()), e.getMessage());
    assertNotNull(e.getCause());
  }

  private static void copyFolder(final Path from, final Path to) throws IOException {
    try (Stream<Path> paths = Files.walk(from)) {
      for (final Path path : (Iterable<Path>) paths::iterator) {
        Files.copy(path, to.resolve(from.relativize(path).toString()));
      }
    }
  }
}
