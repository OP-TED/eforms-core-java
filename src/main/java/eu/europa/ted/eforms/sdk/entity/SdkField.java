package eu.europa.ted.eforms.sdk.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonSetter;
import tools.jackson.databind.JsonNode;
import eu.europa.ted.eforms.xpath.XPathInfo;
import eu.europa.ted.eforms.xpath.XPathProcessor;

public abstract class SdkField implements Comparable<SdkField> {
  private final String id;
  private final String xpathAbsolute;
  private final String xpathRelative;
  private List<XsdPosition> xsdSequenceOrder = List.of();
  private final String parentNodeId;
  private final String type;
  private final String codelistId;
  private final List<String> referencedBusinessEntityIds;
  private final boolean repeatable;
  private final String privacyCode;
  // Not final: SDK 2 no longer names the disclosure fields per field, so they are filled in after
  // this field is read, from the stable identifiers of the SDK (TEDEFO-5230).
  private PrivacySettings privacySettings;
  private final String withholdingCondition;
  private final String undisclosedFieldSelector;
  private final List<String> attributes;
  private final String attributeOf;
  private final String attributeName;
  private final String dateFieldId;
  private final String timeFieldId;
  private SdkNode parentNode;
  private List<SdkField> attributeFields;
  private SdkField attributeOfField;
  private SdkField dateField;
  private SdkField timeField;
  private XPathInfo xpathInfo;

  /**
   * Privacy settings for fields that can be withheld from publication.
   */
  public static class PrivacySettings {
    private final String privacyCodeFieldId;
    private final String justificationCodeFieldId;
    private final String justificationDescriptionFieldId;
    private final String publicationDateFieldId;
    private SdkField privacyCodeField;
    private SdkField justificationCodeField;
    private SdkField justificationDescriptionField;
    private SdkField publicationDateField;

    public PrivacySettings(final String privacyCodeFieldId,
        final String justificationCodeFieldId, final String justificationDescriptionFieldId,
        final String publicationDateFieldId) {
      this.privacyCodeFieldId = privacyCodeFieldId;
      this.justificationCodeFieldId = justificationCodeFieldId;
      this.justificationDescriptionFieldId = justificationDescriptionFieldId;
      this.publicationDateFieldId = publicationDateFieldId;
    }

    public String getPrivacyCodeFieldId() {
      return this.privacyCodeFieldId;
    }

    public String getJustificationCodeFieldId() {
      return this.justificationCodeFieldId;
    }

    public String getJustificationDescriptionFieldId() {
      return this.justificationDescriptionFieldId;
    }

    public String getPublicationDateFieldId() {
      return this.publicationDateFieldId;
    }

    public SdkField getPrivacyCodeField() {
      return this.privacyCodeField;
    }

    public void setPrivacyCodeField(SdkField privacyCodeField) {
      this.privacyCodeField = privacyCodeField;
    }

    public SdkField getJustificationCodeField() {
      return this.justificationCodeField;
    }

    public void setJustificationCodeField(SdkField justificationCodeField) {
      this.justificationCodeField = justificationCodeField;
    }

    public SdkField getJustificationDescriptionField() {
      return this.justificationDescriptionField;
    }

    public void setJustificationDescriptionField(SdkField justificationDescriptionField) {
      this.justificationDescriptionField = justificationDescriptionField;
    }

    public SdkField getPublicationDateField() {
      return this.publicationDateField;
    }

    public void setPublicationDateField(SdkField publicationDateField) {
      this.publicationDateField = publicationDateField;
    }
  }

  @SuppressWarnings("unused")
  private SdkField() {
    throw new UnsupportedOperationException();
  }

  protected SdkField(final String id, final String type, final String parentNodeId,
      final String xpathAbsolute, final String xpathRelative, final String codelistId) {
    this(id, type, parentNodeId, xpathAbsolute, xpathRelative, codelistId, false);
  }

  protected SdkField(final String id, final String type, final String parentNodeId,
      final String xpathAbsolute, final String xpathRelative, final String codelistId,
      final boolean repeatable) {
    this(id, type, parentNodeId, xpathAbsolute, xpathRelative, codelistId, repeatable, List.of());
  }

  protected SdkField(final String id, final String type, final String parentNodeId,
      final String xpathAbsolute, final String xpathRelative, final String codelistId,
      final boolean repeatable, final List<String> referencedBusinessEntityIds) {
    this.id = id;
    this.parentNodeId = parentNodeId;
    this.xpathAbsolute = xpathAbsolute;
    this.xpathRelative = xpathRelative;
    this.type = type;
    this.codelistId = codelistId;
    this.referencedBusinessEntityIds = List.copyOf(referencedBusinessEntityIds);
    this.repeatable = repeatable;
    this.privacyCode = null;
    this.privacySettings = null;
    this.withholdingCondition = null;
    this.undisclosedFieldSelector = null;
    this.attributes = Collections.emptyList();
    this.attributeOf = null;
    this.attributeName = null;
    this.dateFieldId = null;
    this.timeFieldId = null;
  }

  protected SdkField(final JsonNode fieldNode) {
    this.id = fieldNode.get("id").asString(null);
    this.parentNodeId = fieldNode.get("parentNodeId").asString(null);
    this.xpathAbsolute = fieldNode.get("xpathAbsolute").asString(null);
    this.xpathRelative = fieldNode.get("xpathRelative").asString(null);
    this.readSequenceOrder(fieldNode.get("xsdSequenceOrder"));
    this.type = fieldNode.get("type").asString(null);
    this.codelistId = extractCodelistId(fieldNode);
    final JsonNode targets = fieldNode.path("referencedBusinessEntityIds");
    this.referencedBusinessEntityIds = targets.isArray()
        ? targets.values().stream().map(JsonNode::asString).toList() : List.of();
    this.repeatable = extractRepeatable(fieldNode);
    this.privacyCode = this.extractDisclosureGroupId(fieldNode);
    this.privacySettings = this.extractDisclosureControlFields(fieldNode);
    this.withholdingCondition = this.extractWithholdingCondition(fieldNode);
    this.undisclosedFieldSelector = this.extractUndisclosedFieldSelector(fieldNode);
    this.attributes = extractAttributes(fieldNode);
    this.attributeOf = fieldNode.has("attributeOf") ? fieldNode.get("attributeOf").asString(null) : null;
    this.attributeName = fieldNode.has("attributeName") ? fieldNode.get("attributeName").asString(null) : null;
    this.dateFieldId = fieldNode.has("dateFieldId") ? fieldNode.get("dateFieldId").asString(null) : null;
    this.timeFieldId = fieldNode.has("timeFieldId") ? fieldNode.get("timeFieldId").asString(null) : null;
  }

  protected List<String> extractAttributes(final JsonNode fieldNode) {
    final JsonNode attributesNode = fieldNode.get("attributes");
    if (attributesNode == null || !attributesNode.isArray()) {
      return Collections.emptyList();
    }
    List<String> result = new ArrayList<>();
    for (JsonNode attr : attributesNode) {
      // As Jackson 2 read it: "null" for a JSON null, an empty string for an object or array.
      result.add(attr.isNull() ? "null" : attr.asString(""));
    }
    return Collections.unmodifiableList(result);
  }

  protected String extractCodelistId(final JsonNode fieldNode) {
    final JsonNode codelistNode = fieldNode.get("codeList");
    if (codelistNode == null) {
      return null;
    }

    final JsonNode valueNode = codelistNode.get("value");
    if (valueNode == null) {
      return null;
    }

    return valueNode.get("id").asString(null);
  }

  protected boolean extractRepeatable(final JsonNode fieldNode) {
    final JsonNode repeatableNode = fieldNode.get("repeatable");
    if (repeatableNode == null) {
      return false;
    }

    final JsonNode valueNode = repeatableNode.get("value");
    if (valueNode == null) {
      return false;
    }

    return valueNode.asBoolean(false);
  }

  /**
   * Returns the identifier of the disclosure group of the field, from the code of the privacy block
   * of fields/fields.json. SDK 2 gives it as the groupId of the disclosureControl block instead
   * (TEDEFO-5229).
   *
   * <p>
   * Called while this field is being constructed, so an override must read the given node only,
   * and no state of its own.
   * </p>
   */
  protected String extractDisclosureGroupId(final JsonNode fieldNode) {
    final JsonNode privacyNode = fieldNode.get("privacy");
    return privacyNode != null ? privacyNode.get("code").asString(null) : null;
  }

  /**
   * Returns the fields that hold the disclosure data of this field, from the privacy block of
   * fields/fields.json. SDK 2 no longer gives them per field: they are the same for every field,
   * and are linked to each field in TEDEFO-5230.
   *
   * <p>
   * Called while this field is being constructed, so an override must read the given node only,
   * and no state of its own.
   * </p>
   */
  protected PrivacySettings extractDisclosureControlFields(final JsonNode fieldNode) {
    return this.extractPrivacy(fieldNode.get("privacy"));
  }

  /**
   * Returns the EFX condition under which this field is withheld, for the fields that are withheld
   * only for some of their instances, or null for every other field. Only SDK 2 gives it, in the
   * disclosureControl block (TEDEFO-5229). It is not translated.
   *
   * <p>
   * Called while this field is being constructed, so an override must read the given node only,
   * and no state of its own.
   * </p>
   */
  protected String extractWithholdingCondition(final JsonNode fieldNode) {
    return null;
  }

  /**
   * Returns the EFX selector locating this field when it is withheld, for the fields that are
   * withheld only for some of their instances, or null for every other field. Only SDK 2 gives it,
   * in the disclosureControl block (TEDEFO-5229). It is not translated.
   *
   * <p>
   * Called while this field is being constructed, so an override must read the given node only,
   * and no state of its own.
   * </p>
   */
  protected String extractUndisclosedFieldSelector(final JsonNode fieldNode) {
    return null;
  }

  protected PrivacySettings extractPrivacy(final JsonNode privacyNode) {
    if (privacyNode == null) {
      return null;
    }

    final String privacyCodeFieldId = privacyNode.get("unpublishedFieldId").asString(null);
    final String justificationCodeFieldId = privacyNode.get("reasonCodeFieldId").asString(null);
    final String justificationDescriptionFieldId =
        privacyNode.get("reasonDescriptionFieldId").asString(null);
    final String publicationDateFieldId = privacyNode.get("publicationDateFieldId").asString(null);

    return new PrivacySettings(privacyCodeFieldId, justificationCodeFieldId,
        justificationDescriptionFieldId, publicationDateFieldId);
  }

  public String getId() {
    return this.id;
  }

  public String getParentNodeId() {
    return this.parentNodeId;
  }

  // The property-based Jackson constructors and the repository's JsonNode constructor
  // both use the same representation.
  @JsonSetter("xsdSequenceOrder")
  private void readSequenceOrder(JsonNode entries) {
    this.xsdSequenceOrder = XsdSequenceOrder.read(entries);
  }

  /**
   * @return the immutable sequence of schema positions from the declared parent node,
   *         including intermediate elements. An absent or incomplete sequence gives an empty list.
   */
  public List<XsdPosition> getXsdSequenceOrder() {
    return this.xsdSequenceOrder;
  }

  public String getXpathAbsolute() {
    return this.xpathAbsolute;
  }

  public String getXpathRelative() {
    return this.xpathRelative;
  }

  public String getType() {
    return this.type;
  }

  /**
   * Returns the type as the SDK declares it, without any version-specific mapping. Lets a version
   * that must not inherit such a mapping bypass it (see SdkFieldV1's measure/duration mapping,
   * which applies to SDK 1 only).
   */
  protected final String getDeclaredType() {
    return this.type;
  }

  public String getCodelistId() {
    return this.codelistId;
  }

  /**
   * @return the IDs of the business entities this field can reference, in SDK order.
   *         The list is unmodifiable and empty when the SDK supplies no IDs.
   */
  public List<String> getReferencedBusinessEntityIds() {
    return this.referencedBusinessEntityIds;
  }

  public List<String> getAttributes() {
    return this.attributes;
  }

  public String getAttributeOf() {
    return this.attributeOf;
  }

  public String getAttributeName() {
    return this.attributeName;
  }

  public List<SdkField> getAttributeFields() {
    return this.attributeFields;
  }

  public void setAttributeFields(List<SdkField> attributeFields) {
    this.attributeFields = Collections.unmodifiableList(attributeFields);
  }

  public SdkField getAttributeOfField() {
    return this.attributeOfField;
  }

  public void setAttributeOfField(SdkField attributeOfField) {
    this.attributeOfField = attributeOfField;
  }

  /**
   * @return the identifier of the date field that goes with this time field, as the SDK gives it
   *         ({@code dateFieldId}), or null when this field is not a time field paired with a date
   */
  public String getDateFieldId() {
    return this.dateFieldId;
  }

  /**
   * @return the identifier of the time field that goes with this date field, as the SDK gives it
   *         ({@code timeFieldId}), or null when this field is not a date field paired with a time
   */
  public String getTimeFieldId() {
    return this.timeFieldId;
  }

  /**
   * @return the date field that goes with this time field, or null when there is none
   */
  public SdkField getDateField() {
    return this.dateField;
  }

  public void setDateField(SdkField dateField) {
    this.dateField = dateField;
  }

  /**
   * @return the time field that goes with this date field, or null when there is none
   */
  public SdkField getTimeField() {
    return this.timeField;
  }

  public void setTimeField(SdkField timeField) {
    this.timeField = timeField;
  }

  /**
   * Returns the attribute field with the given XML attribute name (e.g. "unitCode", "listName"),
   * or null if this field has no such attribute.
   */
  public SdkField getAttributeField(String attrName) {
    if (this.attributeFields == null) {
      return null;
    }
    for (SdkField attrField : this.attributeFields) {
      if (attrName.equals(attrField.getAttributeName())) {
        return attrField;
      }
    }
    return null;
  }

  public boolean isRepeatable() {
    return this.repeatable;
  }

  public String getPrivacyCode() {
    return this.privacyCode;
  }

  public PrivacySettings getPrivacySettings() {
    return this.privacySettings;
  }

  /**
   * Sets the fields that hold the disclosure data of this field. SDK 1 names them in the privacy
   * block of each withheld field, so they are read with the field; SDK 2 names them once, by their
   * stable identifiers in fields/fwd/fields.json, so they are filled in afterwards (TEDEFO-5230).
   */
  public void setDisclosureControlFields(final PrivacySettings disclosureControlFields) {
    this.privacySettings = disclosureControlFields;
  }

  /**
   * @return the EFX condition ({@code {fieldId} ${conditionEfx}}) under which this field is
   *         withheld, as the SDK gives it and untranslated, or null when this field is not withheld
   *         or is withheld for all of its instances. Only SDK 2 gives it (TEDEFO-5229).
   */
  public String getWithholdingCondition() {
    return this.withholdingCondition;
  }

  /**
   * @return the EFX selector ({@code {ND-Root} &{/fieldId[conditionEfx]}}) locating this field
   *         when it is withheld, as the SDK gives it and untranslated, or null when this field is not
   *         withheld or is withheld for all of its instances. Only SDK 2 gives it (TEDEFO-5229).
   */
  public String getUndisclosedFieldSelector() {
    return this.undisclosedFieldSelector;
  }

  public SdkNode getParentNode() {
    return this.parentNode;
  }

  public void setParentNode(SdkNode parentNode) {
    this.parentNode = parentNode;
  }

  /**
   * Returns parsed XPath information for this field.
   * Provides access to attribute info, path decomposition, and predicate checks.
   * Lazily initialized on first access.
   */
  public XPathInfo getXpathInfo() {
    if (this.xpathInfo == null) {
      this.xpathInfo = XPathProcessor.parse(this.xpathAbsolute);
    }
    return this.xpathInfo;
  }

  /**
   * Helps with hash maps collisions. Should be consistent with equals.
   */
  @Override
  public int compareTo(SdkField o) {
    return this.getId().compareTo(o.getId());
  }

  @Override
  public boolean equals(Object obj) {
    if (this == obj) {
      return true;
    }
    if (obj == null) {
      return false;
    }
    if (getClass() != obj.getClass()) {
      return false;
    }
    SdkField other = (SdkField) obj;
    return Objects.equals(this.id, other.id);
  }

  @Override
  public int hashCode() {
    return Objects.hash(this.id);
  }

  @Override
  public String toString() {
    return this.id;
  }
}
