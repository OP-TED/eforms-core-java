package eu.europa.ted.eforms.sdk.entity.v2;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.databind.JsonNode;
import eu.europa.ted.eforms.sdk.component.SdkComponent;
import eu.europa.ted.eforms.sdk.component.SdkComponentType;
import eu.europa.ted.eforms.sdk.entity.v1.SdkFieldV1;

/**
 * A field of SDK 2, read only from the SDK 2 format, the JSON format of fields/fwd/fields.json
 * (TEDEFO-5229).
 *
 * <p>
 * Compared with the SDK 1 format of fields/fields.json, the properties this entity reads differ as
 * follows: repeatable is a plain boolean instead of an object with a value; the code list is given
 * as codelist instead of codeList; the privacy block is replaced by disclosureControl, whose
 * groupId is the privacy code and which also carries the two EFX expressions of the fields that
 * are withheld only for some of their instances; and the four fields that held the disclosure data
 * are no longer given per field, so they are not read here (TEDEFO-5230 links them to each field
 * instead). A field in the SDK 1 format is not read: its repeatable, code list and privacy data
 * are missing.
 * </p>
 */
@SdkComponent(versions = {"2"}, componentType = SdkComponentType.FIELD)
public class SdkFieldV2 extends SdkFieldV1 {

  /**
   * Replaces the privacy block of the SDK 1 format (TEDEFO-5128).
   */
  private static final String DISCLOSURE_CONTROL = "disclosureControl";

  public SdkFieldV2(String id, String type, String parentNodeId, String xpathAbsolute,
      String xpathRelative, String rootCodelistId, boolean repeatable) {
    super(id, type, parentNodeId, xpathAbsolute, xpathRelative, rootCodelistId, repeatable);
  }

  /**
   * Reads a field in the SDK 2 format. Jackson uses this constructor too, so that
   * {@code ObjectMapper.readValue(json, SdkFieldV2.class)} reads a field exactly as the ECL does.
   *
   * @param fieldNode a field in the SDK 2 format, as in fields/fwd/fields.json
   */
  @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
  public SdkFieldV2(JsonNode fieldNode) {
    super(fieldNode);
  }

  /**
   * The SDK 2 format gives repeatable as a plain boolean.
   */
  @Override
  protected boolean extractRepeatable(final JsonNode fieldNode) {
    final JsonNode repeatableNode = fieldNode.get("repeatable");
    return repeatableNode != null && repeatableNode.isBoolean() && repeatableNode.booleanValue();
  }

  /**
   * The SDK 2 format gives the code list as codelist (TEDEFO-5240).
   */
  @Override
  protected String extractCodelistId(final JsonNode fieldNode) {
    final JsonNode codelistNode = fieldNode.get("codelist");
    if (codelistNode == null) {
      return null;
    }
    final JsonNode valueNode = codelistNode.get("value");
    if (valueNode == null) {
      return null;
    }
    return valueNode.get("id").asText(null);
  }

  /**
   * The SDK 2 format gives the identifier of the disclosure group as the groupId of the
   * disclosureControl block.
   */
  @Override
  protected String extractDisclosureGroupId(final JsonNode fieldNode) {
    return textOfDisclosureControl(fieldNode, "groupId");
  }

  /**
   * The SDK 2 format does not give the fields that hold the disclosure data per field: they are the
   * same for every field, and TEDEFO-5230 links them to each field instead.
   */
  @Override
  protected PrivacySettings extractDisclosureControlFields(final JsonNode fieldNode) {
    return null;
  }

  @Override
  protected String extractWithholdingCondition(final JsonNode fieldNode) {
    return textOfDisclosureControl(fieldNode, "withholdingCondition");
  }

  @Override
  protected String extractUndisclosedFieldSelector(final JsonNode fieldNode) {
    return textOfDisclosureControl(fieldNode, "undisclosedFieldSelector");
  }

  /**
   * SDK 2 separates duration from measure, so the mapping of measure onto duration that
   * {@link SdkFieldV1} applies for SDK 1 must not apply here.
   */
  @Override
  public String getType() {
    return this.getDeclaredType();
  }

  private static JsonNode disclosureControlOf(final JsonNode fieldNode) {
    return fieldNode.get(DISCLOSURE_CONTROL);
  }

  private static String textOfDisclosureControl(final JsonNode fieldNode, final String property) {
    final JsonNode disclosureControl = disclosureControlOf(fieldNode);
    if (disclosureControl == null || !disclosureControl.hasNonNull(property)) {
      return null;
    }
    return disclosureControl.get(property).asText(null);
  }
}
