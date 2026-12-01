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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import eu.europa.ted.eforms.sdk.SdkVersion;
import org.junit.jupiter.api.function.Executable;
import eu.europa.ted.eforms.sdk.entity.v1.SdkCodelistV1;
import eu.europa.ted.eforms.sdk.entity.v1.SdkNoticeSubtypeV1;
import eu.europa.ted.eforms.sdk.entity.v2.SdkCodelistV2;
import eu.europa.ted.eforms.sdk.entity.v2.SdkNoticeSubtypeV2;

/**
 * Verifies that the code lists and the notice types of each SDK version are read from the folder of
 * that version under the root SDK folder.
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
    @SuppressWarnings("removal")
    final SdkDataTypeRepository resource = new SdkDataTypeRepository();

    assertEquals(resource, SdkRepositoryFactory.getSdkDataTypeRepository(SDK_1, SDK_ROOT));
  }

  /**
   * A repository that cannot be read is an error that names the missing file, and keeps the reason
   * as its cause.
   */
  @Test
  void testAMissingFileIsAnErrorThatNamesIt() {
    assertNamesTheMissingFile(Path.of("1.99", "fields", "fields.json"),
        () -> SdkRepositoryFactory.getSdkNodeRepository(new SdkVersion("1.99"), SDK_ROOT));
    assertNamesTheMissingFile(Path.of("1.99", "fields", "fields.json"),
        () -> SdkRepositoryFactory.getSdkFieldRepository(new SdkVersion("1.99"), SDK_ROOT, null));
    assertNamesTheMissingFile(Path.of("2.99", "fields", "fwd", "nodes.json"),
        () -> SdkRepositoryFactory.getSdkNodeRepository(new SdkVersion("2.99"), SDK_ROOT));
    assertNamesTheMissingFile(Path.of("2.99", "fields", "fwd", "fields.json"),
        () -> SdkRepositoryFactory.getSdkFieldRepository(new SdkVersion("2.99"), SDK_ROOT, null));
    assertNamesTheMissingFile(Path.of("2.99", "fields", "fwd", "data-types.json"),
        () -> SdkRepositoryFactory.getSdkDataTypeRepository(new SdkVersion("2.99"), SDK_ROOT));
  }

  private static void assertNamesTheMissingFile(final Path missingFile, final Executable loading) {
    final InstantiationException e = assertThrows(InstantiationException.class, loading);
    final String missingPath = SDK_ROOT.resolve(missingFile).toAbsolutePath().toString();

    assertTrue(e.getMessage().contains(missingPath), e.getMessage());
    assertTrue(e.getCause() instanceof IllegalArgumentException, String.valueOf(e.getCause()));
    assertTrue(e.getCause().getMessage().contains(missingPath), e.getCause().getMessage());
  }
}
