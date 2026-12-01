package eu.europa.ted.eforms.sdk.entity;

import java.util.List;
import java.util.Optional;
import com.fasterxml.jackson.databind.JsonNode;
import eu.europa.ted.eforms.sdk.SdkVersion;
import eu.europa.ted.eforms.sdk.component.SdkComponentFactory;
import eu.europa.ted.eforms.sdk.component.SdkComponentType;

public class SdkEntityFactory extends SdkComponentFactory {
  public static final SdkEntityFactory INSTANCE = new SdkEntityFactory();

  private SdkEntityFactory() {
    super();
  }

  public static SdkCodelist getSdkCodelist(final SdkVersion sdkVersion, final String codelistId,
      final String codelistVersion, final List<String> codes, final Optional<String> parentId)
      throws InstantiationException {
    return SdkEntityFactory.INSTANCE.getComponentImpl(sdkVersion, SdkComponentType.CODELIST,
        SdkCodelist.class, codelistId, codelistVersion, codes, parentId);
  }

  public static SdkField getSdkField(final SdkVersion sdkVersion, final JsonNode field)
      throws InstantiationException {
    return SdkEntityFactory.INSTANCE.getComponentImpl(sdkVersion, SdkComponentType.FIELD,
        SdkField.class, field);
  }

  public static SdkNode getSdkNode(final SdkVersion sdkVersion, final JsonNode node)
      throws InstantiationException {
    return SdkEntityFactory.INSTANCE.getComponentImpl(sdkVersion, SdkComponentType.NODE,
        SdkNode.class, node);
  }

  public static SdkNoticeSubtype getSdkNoticeSubtype(final SdkVersion sdkVersion,
      final JsonNode json) throws InstantiationException {
    return SdkEntityFactory.INSTANCE.getComponentImpl(sdkVersion, SdkComponentType.NOTICE_TYPE,
        SdkNoticeSubtype.class, json);
  }

  /**
   * @deprecated Use {@link #getSdkCodelist(SdkVersion, String, String, List, Optional)}.
   */
  @Deprecated(since = "2.0.0", forRemoval = true)
  public static SdkCodelist getSdkCodelist(final String sdkVersion, final String codelistId,
      final String codelistVersion, final List<String> codes, final Optional<String> parentId)
      throws InstantiationException {
    return getSdkCodelist(new SdkVersion(sdkVersion), codelistId, codelistVersion, codes,
        parentId);
  }

  /**
   * @deprecated Use {@link #getSdkField(SdkVersion, JsonNode)}.
   */
  @Deprecated(since = "2.0.0", forRemoval = true)
  public static SdkField getSdkField(String sdkVersion, JsonNode field)
      throws InstantiationException {
    return getSdkField(new SdkVersion(sdkVersion), field);
  }

  /**
   * @deprecated Use {@link #getSdkNode(SdkVersion, JsonNode)}.
   */
  @Deprecated(since = "2.0.0", forRemoval = true)
  public static SdkNode getSdkNode(String sdkVersion, JsonNode node) throws InstantiationException {
    return getSdkNode(new SdkVersion(sdkVersion), node);
  }

  /**
   * @deprecated Use {@link #getSdkNoticeSubtype(SdkVersion, JsonNode)}.
   */
  @Deprecated(since = "2.0.0", forRemoval = true)
  public static SdkNoticeSubtype getSdkNoticeSubtype(final String sdkVersion, final JsonNode json)
      throws InstantiationException {
    return getSdkNoticeSubtype(new SdkVersion(sdkVersion), json);
  }
}
