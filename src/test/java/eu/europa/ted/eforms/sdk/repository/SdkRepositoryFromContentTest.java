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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import eu.europa.ted.eforms.sdk.SdkVersion;
import eu.europa.ted.eforms.sdk.entity.SdkDataType;
import eu.europa.ted.eforms.sdk.entity.SdkField;
import eu.europa.ted.eforms.sdk.entity.SdkNode;
import eu.europa.ted.eforms.sdk.entity.v1.SdkFieldV1;
import eu.europa.ted.eforms.sdk.entity.v2.SdkFieldV2;
import eu.europa.ted.eforms.sdk.repository.v1.SdkFieldRepositoryV1;
import eu.europa.ted.eforms.sdk.repository.v2.SdkFieldRepositoryV2;

/**
 * An application that has the content of the files of an SDK, but no SDK folder, gets the same
 * repositories from that content as from the folder.
 */
class SdkRepositoryFromContentTest {

  private static final SdkVersion SDK_1 = new SdkVersion("1.16");

  private static final SdkVersion SDK_2 = new SdkVersion("2.0");

  private static final Path SDK_1_FOLDER =
      Path.of("src", "test", "resources", "sdk-fixture", "1.16");

  private static final Path SDK_2_FOLDER =
      Path.of("src", "test", "resources", "sdk-fixture", "2.0");

  private static JsonNode read(final Path file) throws IOException {
    return new ObjectMapper().readTree(Files.readString(file));
  }

  @Test
  void testTheNodesAndFieldsOfSdk1_AreTheSameAsFromTheFolder() throws Exception {
    final JsonNode fieldsJson = read(SDK_1_FOLDER.resolve("fields/fields.json"));
    final SdkNodeRepository nodes =
        SdkRepositoryFactory.getSdkNodeRepositoryFromJson(SDK_1, fieldsJson);
    final SdkFieldRepository fields =
        SdkRepositoryFactory.getSdkFieldRepositoryFromJson(SDK_1, fieldsJson, nodes);

    final SdkNodeRepository nodesFromFolder =
        SdkRepositoryFactory.getSdkNodeRepositoryFromFolder(SDK_1, SDK_1_FOLDER);
    final SdkFieldRepository fieldsFromFolder =
        SdkRepositoryFactory.getSdkFieldRepositoryFromFolder(SDK_1, SDK_1_FOLDER, nodesFromFolder);

    assertEquals(nodesFromFolder.keySet(), nodes.keySet());
    assertEquals(fieldsFromFolder.keySet(), fields.keySet());
    for (final SdkField field : fields.values()) {
      assertTrue(field instanceof SdkFieldV1, field.getId());
      assertEquals(fieldsFromFolder.get(field.getId()).getParentNodeId(), field.getParentNodeId());
      if (field.getParentNodeId() != null) {
        // Linked to the node of the same repository.
        assertSame(nodes.get(field.getParentNodeId()), field.getParentNode(), field.getId());
      }
    }
  }

  @Test
  void testTheNodesAndFieldsOfSdk2_AreTheSameAsFromTheFolder_WithTheirDisclosureFields()
      throws Exception {
    final SdkNodeRepository nodes = SdkRepositoryFactory.getSdkNodeRepositoryFromJson(SDK_2,
        read(SDK_2_FOLDER.resolve("fields/fwd/nodes.json")));
    final SdkFieldRepository fields = SdkRepositoryFactory.getSdkFieldRepositoryFromJson(SDK_2,
        read(SDK_2_FOLDER.resolve("fields/fwd/fields.json")), nodes);

    final SdkNodeRepository nodesFromFolder =
        SdkRepositoryFactory.getSdkNodeRepositoryFromFolder(SDK_2, SDK_2_FOLDER);
    final SdkFieldRepository fieldsFromFolder =
        SdkRepositoryFactory.getSdkFieldRepositoryFromFolder(SDK_2, SDK_2_FOLDER, nodesFromFolder);

    assertEquals(nodesFromFolder.keySet(), nodes.keySet());
    assertEquals(nodesFromFolder.getStableIds(), nodes.getStableIds());
    assertEquals(fieldsFromFolder.keySet(), fields.keySet());
    assertEquals(fieldsFromFolder.getStableIds(), fields.getStableIds());

    // A withheld field is linked to the fields that hold its disclosure data, as from the folder.
    final SdkField withheld = fields.get("BT-Withheld");
    assertTrue(withheld instanceof SdkFieldV2);
    final SdkField.PrivacySettings privacy = withheld.getPrivacySettings();
    final SdkField.PrivacySettings privacyFromFolder =
        fieldsFromFolder.get("BT-Withheld").getPrivacySettings();
    assertEquals(privacyFromFolder.getPrivacyCodeFieldId(), privacy.getPrivacyCodeFieldId());
    assertSame(fields.get("BT-195-notice"), privacy.getPrivacyCodeField());
    assertSame(fields.get("BT-196-notice"), privacy.getJustificationDescriptionField());
    assertSame(fields.get("BT-197-notice"), privacy.getJustificationCodeField());
    assertSame(fields.get("BT-198-notice"), privacy.getPublicationDateField());
    for (final SdkNode node : nodes.values()) {
      if (node.getParentId() != null) {
        assertSame(nodes.get(node.getParentId()), node.getParent(), node.getId());
      }
    }
  }

  @Test
  void testTheDataTypesOfSdk2_AreTheSameAsFromTheFolder() throws Exception {
    final SdkDataTypeRepository fromFolder =
        SdkRepositoryFactory.getSdkDataTypeRepositoryFromFolder(SDK_2, SDK_2_FOLDER);
    final SdkDataTypeRepository fromContent = SdkRepositoryFactory.getSdkDataTypeRepositoryFromJson(
        SDK_2, read(SDK_2_FOLDER.resolve("fields/fwd/data-types.json")));
    assertEquals(fromFolder.keySet(), fromContent.keySet());
    // SdkDataType.equals compares the identifiers only.
    for (final SdkDataType dataType : fromContent.values()) {
      final SdkDataType expected = fromFolder.get(dataType.getId());
      assertEquals(expected.getPrivacyMask(), dataType.getPrivacyMask(), dataType.getId());
      assertEquals(expected.getAttributeName(), dataType.getAttributeName(), dataType.getId());
      assertEquals(expected.getAttributeType(), dataType.getAttributeType(), dataType.getId());
      assertEquals(expected.getListName(), dataType.getListName(), dataType.getId());
    }
  }

  /** SDK 1 has no file of data types: without content, the list built into this library. */
  @Test
  void testTheDataTypesOfSdk1_WithoutContent_AreTheBuiltInList() throws Exception {
    assertEquals(SdkRepositoryFactory.getSdkDataTypeRepositoryFromFolder(SDK_1, SDK_1_FOLDER),
        SdkRepositoryFactory.getSdkDataTypeRepositoryFromJson(SDK_1, null));
  }

  /** As from a folder, the data types of SDK 1 are the built-in list, whatever content is given. */
  @Test
  void testTheDataTypesOfSdk1_IgnoreTheContentGiven() throws Exception {
    final SdkDataTypeRepository dataTypes = SdkRepositoryFactory.getSdkDataTypeRepositoryFromJson(
        SDK_1, new ObjectMapper().readTree("{\"dataTypes\": [{\"type\": \"invented\"}]}"));
    assertEquals(SdkRepositoryFactory.getSdkDataTypeRepositoryFromJson(SDK_1, null).keySet(),
        dataTypes.keySet());
  }

  @Test
  void testTheDataTypesOfSdk2_WithoutContent_AreRefused() {
    final InstantiationException e = assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkDataTypeRepositoryFromJson(SDK_2, null));
    assertTrue(e.getMessage().contains("data-types.json"), e.getMessage());
  }

  /** A field is linked to its attribute fields, and an attribute field to its field. */
  @Test
  void testTheFieldsOfSdk1_AreLinkedToTheirAttributes() throws Exception {
    final SdkFieldRepository fields = SdkRepositoryFactory.getSdkFieldRepositoryFromJson(SDK_1,
        read(SDK_1_FOLDER.resolve("fields/fields.json")), null);
    final SdkField amount = fields.get("BT-Amount");
    final SdkField currency = fields.get("BT-Amount-Currency");
    assertEquals(List.of(currency), amount.getAttributeFields());
    assertSame(amount, currency.getAttributeOfField());
    assertNull(amount.getParentNode(), "without nodes, a field has no parent");
  }

  @Test
  void testTheFieldsOfSdk2_AreLinkedToTheirAttributes() throws Exception {
    final SdkFieldRepository fields = SdkRepositoryFactory.getSdkFieldRepositoryFromJson(SDK_2,
        read(SDK_2_FOLDER.resolve("fields/fwd/fields.json")), null);
    final SdkField amount = fields.get("BT-Amount");
    final SdkField currency = fields.get("BT-Amount-Currency");
    assertEquals(List.of(currency), amount.getAttributeFields());
    assertSame(amount, currency.getAttributeOfField());
  }

  /** A date field and its time field are linked to each other; any other field to neither. */
  @Test
  void testTheDateAndTimeFieldsOfSdk1_AreLinkedToEachOther() throws Exception {
    final SdkFieldRepository fields = SdkRepositoryFactory.getSdkFieldRepositoryFromJson(SDK_1,
        read(SDK_1_FOLDER.resolve("fields/fields.json")), null);
    final SdkField date = fields.get("BT-Date");
    final SdkField time = fields.get("BT-Time");
    assertEquals("BT-Time", date.getTimeFieldId());
    assertSame(time, date.getTimeField());
    assertNull(date.getDateField());
    assertEquals("BT-Date", time.getDateFieldId());
    assertSame(date, time.getDateField());
    assertNull(time.getTimeField());
    assertNull(fields.get("BT-Plain").getDateField());
    assertNull(fields.get("BT-Plain").getTimeField());
  }

  @Test
  void testTheDateAndTimeFieldsOfSdk2_AreLinkedToEachOther() throws Exception {
    final SdkFieldRepository fields = SdkRepositoryFactory.getSdkFieldRepositoryFromJson(SDK_2,
        read(SDK_2_FOLDER.resolve("fields/fwd/fields.json")), null);
    final SdkField date = fields.get("BT-Date");
    final SdkField time = fields.get("BT-Time");
    assertEquals("BT-Time", date.getTimeFieldId());
    assertSame(time, date.getTimeField());
    assertEquals("BT-Date", time.getDateFieldId());
    assertSame(date, time.getDateField());
    assertNull(fields.get("BT-Plain").getDateField());
    assertNull(fields.get("BT-Plain").getTimeField());
  }

  /** SDK 2 also publishes fields/fields.json, in the format of SDK 1, without disclosure data. */
  @Test
  void testTheFieldsOfSdk2_InTheFormatOfSdk1_AreRefused() throws Exception {
    final InstantiationException e = assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkFieldRepositoryFromJson(SDK_2,
            read(SDK_2_FOLDER.resolve("fields/fields.json")), null));
    assertTrue(e.getMessage().contains("fwd"), e.getMessage());
  }

  /** The fields/fwd/fields.json of an SDK 2 has a "fields" array too, but no nodes. */
  @Test
  void testTheFieldsOfSdk1_InTheFormatOfSdk2_AreRefused() throws Exception {
    final InstantiationException e = assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkFieldRepositoryFromJson(SDK_1,
            read(SDK_2_FOLDER.resolve("fields/fwd/fields.json")), null));
    assertTrue(e.getMessage().contains("xmlStructure"), e.getMessage());
    assertThrows(InstantiationException.class,
        () -> new SdkFieldRepositoryV1(SDK_1, read(SDK_2_FOLDER.resolve("fields/fwd/fields.json")),
            null));
    assertThrows(InstantiationException.class,
        () -> new SdkFieldRepositoryV2(SDK_2, read(SDK_2_FOLDER.resolve("fields/fields.json")),
            null));
  }

  @Test
  void testTheNoticeSubtypes_AreTheSameAsFromTheFolder() throws Exception {
    assertEquals(
        SdkRepositoryFactory.getSdkNoticeTypeRepositoryFromFolder(SDK_2, SDK_2_FOLDER).keySet(),
        SdkRepositoryFactory.getSdkNoticeTypeRepositoryFromJson(SDK_2,
            read(SDK_2_FOLDER.resolve("notice-types/notice-types.json"))).keySet());
  }

  /**
   * A file given for another: the error says which array is missing, not a NullPointerException.
   */
  @Test
  void testTheContentOfAnotherFile_IsRefused() throws Exception {
    final JsonNode nodesJson = read(SDK_2_FOLDER.resolve("fields/fwd/nodes.json"));
    final InstantiationException e = assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkFieldRepositoryFromJson(SDK_2, nodesJson, null));
    assertTrue(e.getMessage().contains("\"fields\""), e.getMessage());
    assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkNodeRepositoryFromJson(SDK_2,
            read(SDK_2_FOLDER.resolve("fields/fwd/fields.json"))));
    assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkDataTypeRepositoryFromJson(SDK_2, nodesJson));
  }

  @Test
  void testMissingContent_IsAProgrammingError() {
    assertThrows(NullPointerException.class,
        () -> SdkRepositoryFactory.getSdkNodeRepositoryFromJson(SDK_2, null));
    assertThrows(NullPointerException.class,
        () -> SdkRepositoryFactory.getSdkFieldRepositoryFromJson(SDK_2, null, null));
  }

  @Test
  void testAnUnsupportedVersion_IsRefused() throws Exception {
    final JsonNode fieldsJson = read(SDK_1_FOLDER.resolve("fields/fields.json"));
    assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkNodeRepositoryFromJson(new SdkVersion("9.0"), fieldsJson));
    assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkFieldRepositoryFromJson(new SdkVersion("9.0"), fieldsJson,
            null));
    assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkDataTypeRepositoryFromJson(new SdkVersion("9.0"), null));
  }
}
