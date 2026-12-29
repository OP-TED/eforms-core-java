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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;
import eu.europa.ted.eforms.sdk.SdkVersion;
import eu.europa.ted.eforms.sdk.entity.SdkField;
import eu.europa.ted.eforms.sdk.entity.v1.SdkFieldV1;
import eu.europa.ted.eforms.sdk.entity.v2.SdkFieldV2;

/**
 * Verifies where the fields of each SDK version are read from (TEDEFO-5229): fields/fields.json for
 * SDK 1, fields/fwd/fields.json for SDK 2, and the properties whose structure differs between the
 * two.
 */
class SdkFieldRepositoryTest {

  /** SDK 1 publishes its fields in fields/fields.json. */
  private static final SdkVersion SDK_1 = new SdkVersion("1.16");

  /** SDK 2 publishes its fields in fields/fwd/fields.json. */
  private static final SdkVersion SDK_2 = new SdkVersion("2.0");

  /**
   * The root SDK folder, which holds one folder per SDK version. The two hold different fields on purpose, so that a
   * test can tell which one was read.
   */
  private static final Path SDK_ROOT = Path.of("src", "test", "resources", "sdk-fixture");

  /** Only fields/fwd/fields.json holds this field. */
  private static final String FIELD_OF_THE_FWD_FILE = "BT-Fwd-Only";

  /**
   * The root of an SDK 2 whose fields come without their map of stable identifiers, as in an SDK
   * exported without it, such as 2.0.0-alpha.5.
   */
  private static final Path SDK_ROOT_WITHOUT_STABLE_IDS =
      Path.of("src", "test", "resources", "sdk-fixture-without-stable-ids");

  private static SdkFieldRepository ofSdk1() throws InstantiationException {
    return SdkRepositoryFactory.getSdkFieldRepository(SDK_1, SDK_ROOT,
        SdkRepositoryFactory.getSdkNodeRepository(SDK_1, SDK_ROOT));
  }

  private static SdkFieldRepository ofSdk2() throws InstantiationException {
    return SdkRepositoryFactory.getSdkFieldRepository(SDK_2, SDK_ROOT,
        SdkRepositoryFactory.getSdkNodeRepository(SDK_2, SDK_ROOT));
  }

  @Test
  void readsAllReferencedBusinessEntitiesInPublishedOrder() throws InstantiationException {
    final ObjectMapper mapper = new ObjectMapper();
    final String json = """
        {"fields":[
          {"id":"BT-13714-Tender","type":"id-ref","parentNodeId":"ND-LotTender",
           "xpathAbsolute":"/*/LotTender/TenderLot/ID","xpathRelative":"TenderLot/ID",
           "referencedBusinessEntityIds":["LotsGroup","Lot"]},
          {"id":"BT-13713-LotResult","type":"id-ref","parentNodeId":"ND-LotResult",
           "xpathAbsolute":"/*/LotResult/TenderLot/ID","xpathRelative":"TenderLot/ID",
           "referencedBusinessEntityIds":["Lot"]}
        ]}
        """;
    for (final SdkVersion version : List.of(SDK_1, SDK_2)) {
      final ObjectNode content = (ObjectNode) mapper.readTree(json);
      if (version.equals(SDK_1)) {
        content.putArray("xmlStructure");
      }
      final SdkFieldRepository fields =
          SdkRepositoryFactory.getSdkFieldRepositoryFromJson(version, content, null);
      final List<String> targets = fields.get("BT-13714-Tender").getReferencedBusinessEntityIds();
      assertEquals(List.of("LotsGroup", "Lot"), targets);
      assertThrows(UnsupportedOperationException.class, () -> targets.add("Part"));
      assertEquals(List.of("Lot"), fields.get("BT-13713-LotResult").getReferencedBusinessEntityIds());
    }
  }

  @Test
  void directJacksonReadsKeepTheTargetsAndAllowOlderFieldsWithoutThem() {
    final ObjectMapper mapper = new ObjectMapper();
    final String field = """
        {"id":"OPT-301-Lot-DocProvider","type":"id-ref","parentNodeId":"ND-LotTenderingTerms",
         "xpathAbsolute":"/*/DocumentProviderParty/ID","xpathRelative":"DocumentProviderParty/ID"}
        """;
    final ObjectNode content = (ObjectNode) mapper.readTree(field);
    content.putArray("referencedBusinessEntityIds").add("Organisation").add("Touchpoint");
    for (final Class<? extends SdkField> type : List.of(SdkFieldV1.class, SdkFieldV2.class)) {
      assertEquals(List.of("Organisation", "Touchpoint"),
          mapper.readValue(content.toString(), type).getReferencedBusinessEntityIds());
      assertEquals(List.of(), mapper.readValue(field, type).getReferencedBusinessEntityIds());
    }
  }

  @Test
  void testSdk1ReadsTheFieldsFromFieldsJson() throws InstantiationException {
    SdkFieldRepository fields = ofSdk1();

    assertEquals(8, fields.size());
    assertNull(fields.get(FIELD_OF_THE_FWD_FILE),
        "the field of fields/fwd/fields.json must not reach SDK 1");
  }

  /**
   * The point of TEDEFO-5229: with SDK 2 the fields come from fields/fwd/fields.json. The fwd file
   * holds a field that fields/fields.json does not, so only it can be the source.
   */
  @Test
  void testSdk2ReadsTheFieldsFromTheFwdFile() throws InstantiationException {
    SdkFieldRepository fields = ofSdk2();

    assertEquals(14, fields.size());
    assertNotNull(fields.get(FIELD_OF_THE_FWD_FILE),
        "the fields of SDK 2 must come from fields/fwd/fields.json");
  }

  /** SDK 2 gives repeatable as a plain boolean, SDK 1 as an object with a value. */
  @Test
  void testRepeatableIsReadFromBothShapes() throws InstantiationException {
    SdkFieldRepository ofSdk1 = ofSdk1();
    SdkFieldRepository ofSdk2 = ofSdk2();

    assertTrue(ofSdk1.get("BT-Plain").isRepeatable(), "SDK 1 gives an object with a value");
    assertFalse(ofSdk1.get("BT-NotRepeatable").isRepeatable());

    assertTrue(ofSdk2.get("BT-Plain").isRepeatable(), "SDK 2 gives a plain boolean");
    assertFalse(ofSdk2.get("BT-NotRepeatable").isRepeatable());
  }

  /** fields/fwd/fields.json names the code list of a field codelist instead of codeList. */
  @Test
  void testSdk2ReadsTheCodelistOfTheFwdFile() throws InstantiationException {
    assertEquals("non-publication-justification",
        ofSdk2().get("BT-197-notice").getCodelistId());
    assertNull(ofSdk2().get("BT-Plain").getCodelistId(), "a field without a code list has none");
  }

  /** SDK 2 gives the disclosure group as the groupId of the disclosureControl block. */
  @Test
  void testTheDisclosureGroupIdComesFromTheDisclosureControlForSdk2()
      throws InstantiationException {
    assertEquals("con-esti", ofSdk1().get("BT-Withheld").getPrivacyCode(),
        "SDK 1 gives it as privacy.code");
    assertEquals("con-esti", ofSdk2().get("BT-Withheld").getPrivacyCode(),
        "SDK 2 gives it as disclosureControl.groupId");
    assertNull(ofSdk2().get("BT-Plain").getPrivacyCode(), "a field that is not withheld has none");
  }

  /**
   * The two EFX expressions are present on the fields that are withheld only for some of their
   * instances, and are loaded as they are, without being translated.
   */
  @Test
  void testTheExpressionsOfTheConditionallyWithheldFields() throws InstantiationException {
    SdkField withheldSometimes = ofSdk2().get("BT-WithheldSometimes");

    assertEquals("cro-bor-law", withheldSometimes.getPrivacyCode());
    assertEquals("{BT-WithheldSometimes} ${BT-Plain == 'x'}",
        withheldSometimes.getWithholdingCondition());
    assertEquals("{ND-Root} &{/BT-WithheldSometimes[BT-Plain == 'x']}",
        withheldSometimes.getUndisclosedFieldSelector());
  }

  /** A field withheld for all of its instances carries no expression. */
  @Test
  void testTheFieldsWithoutExpressions() throws InstantiationException {
    SdkFieldRepository ofSdk2 = ofSdk2();

    assertNull(ofSdk2.get("BT-Withheld").getWithholdingCondition());
    assertNull(ofSdk2.get("BT-Withheld").getUndisclosedFieldSelector());
    assertNull(ofSdk2.get("BT-Plain").getWithholdingCondition());
    assertNull(ofSdk2.get("BT-Plain").getUndisclosedFieldSelector());
  }

  /**
   * SDK 1 names the four disclosure fields in the privacy block of every withheld field.
   */
  @Test
  void testSdk1NamesTheDisclosureFieldsPerField() throws InstantiationException {
    SdkField.PrivacySettings ofSdk1 = ofSdk1().get("BT-Withheld").getPrivacySettings();

    assertNotNull(ofSdk1, "SDK 1 names them in the privacy block");
    assertEquals("BT-195(BT-Withheld)-Lot", ofSdk1.getPrivacyCodeFieldId());
    assertEquals("BT-197(BT-Withheld)-Lot", ofSdk1.getJustificationCodeFieldId());
    assertEquals("BT-196(BT-Withheld)-Lot", ofSdk1.getJustificationDescriptionFieldId());
    assertEquals("BT-198(BT-Withheld)-Lot", ofSdk1.getPublicationDateFieldId());
  }

  /**
   * SDK 2 names them once, by their stable identifiers, so every field that can be withheld gets
   * them from there instead (TEDEFO-5230). The EFX Toolkit resolves the privacy properties of
   * EFX 2 through these, so they must stay available per field.
   */
  @Test
  void testSdk2TakesTheDisclosureFieldsFromTheStableIds() throws InstantiationException {
    SdkField.PrivacySettings ofSdk2 = ofSdk2().get("BT-Withheld").getPrivacySettings();

    assertNotNull(ofSdk2, "a withheld field must still have its disclosure fields");
    assertEquals("BT-195-notice", ofSdk2.getPrivacyCodeFieldId());
    assertEquals("BT-197-notice", ofSdk2.getJustificationCodeFieldId());
    assertEquals("BT-196-notice", ofSdk2.getJustificationDescriptionFieldId());
    assertEquals("BT-198-notice", ofSdk2.getPublicationDateFieldId());
  }

  /** The identifiers are resolved to the fields themselves, as they are for SDK 1. */
  @Test
  void testTheDisclosureFieldsAreResolvedToFields() throws InstantiationException {
    SdkField.PrivacySettings ofSdk2 = ofSdk2().get("BT-Withheld").getPrivacySettings();

    assertEquals("BT-195-notice", ofSdk2.getPrivacyCodeField().getId());
    assertEquals("BT-197-notice", ofSdk2.getJustificationCodeField().getId());
    assertEquals("BT-196-notice", ofSdk2.getJustificationDescriptionField().getId());
    assertEquals("BT-198-notice", ofSdk2.getPublicationDateField().getId());
  }

  /** Only the fields that can be withheld get them. */
  @Test
  void testAFieldThatCannotBeWithheldHasNoDisclosureFields() throws InstantiationException {
    assertNull(ofSdk2().get("BT-Plain").getPrivacySettings(),
        "a field that is not withheld has no disclosure fields");
  }

  /** The stable identifiers of the fields are read in full, and each gives its field. */
  @Test
  void testTheStableIdsOfTheFieldsAreLoaded() throws InstantiationException {
    SdkFieldRepository ofSdk2 = ofSdk2();

    assertEquals(5, ofSdk2.getStableIds().size());
    assertEquals("BT-198-notice", ofSdk2.getFieldIdByStableId("disclosureDate"));
    assertEquals("OPP-070-notice", ofSdk2.getFieldIdByStableId("noticeSubType"));
  }

  /**
   * An SDK 2 that gives no map of stable identifiers still gets the disclosure fields, from their
   * defaults, and nothing else.
   */
  @Test
  void testTheDisclosureFieldsDefaultWhenTheSdkGivesNoStableIds() throws InstantiationException {
    final SdkFieldRepository fields = SdkRepositoryFactory.getSdkFieldRepository(SDK_2,
        SDK_ROOT_WITHOUT_STABLE_IDS, null);

    assertEquals("BT-198-notice", fields.getFieldIdByStableId("disclosureDate"));
    assertNull(fields.getFieldIdByStableId("noticeSubType"),
        "only the disclosure fields have a default");
    final SdkField.PrivacySettings disclosureFields =
        fields.get("BT-Withheld").getPrivacySettings();
    assertEquals("BT-195-notice", disclosureFields.getPrivacyCodeField().getId());
    assertEquals("BT-197-notice", disclosureFields.getJustificationCodeField().getId());
    assertEquals("BT-196-notice", disclosureFields.getJustificationDescriptionField().getId());
    assertEquals("BT-198-notice", disclosureFields.getPublicationDateField().getId());
  }

  /** An unknown key gives no result, and is not an error. */
  @Test
  void testAnUnknownStableIdGivesNothing() throws InstantiationException {
    assertNull(ofSdk2().getFieldIdByStableId("thereIsNoSuchKey"));
  }

  /** SDK 1 has no such map, so the lookup gives no result. */
  @Test
  void testSdk1HasNoStableIds() throws InstantiationException {
    SdkFieldRepository ofSdk1 = ofSdk1();

    assertTrue(ofSdk1.getStableIds().isEmpty());
    assertNull(ofSdk1.getFieldIdByStableId("disclosureDate"));
  }

  /** The fields are linked to the nodes loaded from the file of the same SDK version. */
  @Test
  void testTheFieldsAreLinkedToTheirParentNode() throws InstantiationException {
    assertEquals("ND-Lot", ofSdk1().get("BT-Plain").getParentNode().getId());
    assertEquals("ND-Lot", ofSdk2().get("BT-Plain").getParentNode().getId());
  }

  /**
   * The nodes are optional: without them, the fields are read without their parent node, and the
   * disclosure fields of SDK 2 are still attached and resolved.
   */
  @Test
  void testWithoutTheNodesTheFieldsHaveNoParentNode() throws InstantiationException {
    final SdkFieldRepository ofSdk1 =
        SdkRepositoryFactory.getSdkFieldRepository(SDK_1, SDK_ROOT, null);
    final SdkFieldRepository ofSdk2 =
        SdkRepositoryFactory.getSdkFieldRepository(SDK_2, SDK_ROOT, null);

    assertNull(ofSdk1.get("BT-Plain").getParentNode());
    assertNull(ofSdk2.get("BT-Plain").getParentNode());
    assertEquals("BT-198-notice",
        ofSdk2.get("BT-Withheld").getPrivacySettings().getPublicationDateField().getId());
  }

  /**
   * SDK 1 maps measure onto duration, because it had no duration type. SDK 2 separates the two, so
   * it must report the type the SDK declares.
   */
  @Test
  void testMeasureIsOnlyMappedOntoDurationForSdk1() throws InstantiationException {
    assertEquals("duration", ofSdk1().get("BT-Measure").getType(),
        "SDK 1 has no duration type, so measure means duration");
    assertEquals("measure", ofSdk2().get("BT-Measure").getType(),
        "SDK 2 separates duration from measure");
  }

  /** Each SDK version gets its own field implementation, as before. */
  @Test
  void testEachSdkVersionGetsItsOwnFields() throws InstantiationException {
    SdkField ofSdk1 = ofSdk1().get("BT-Plain");
    SdkField ofSdk2 = ofSdk2().get("BT-Plain");

    assertTrue(ofSdk1 instanceof SdkFieldV1, "SDK 1 gives " + ofSdk1.getClass());
    assertTrue(ofSdk2 instanceof SdkFieldV2, "SDK 2 gives " + ofSdk2.getClass());
  }
}
