package eu.europa.ted.eforms.sdk.entity;

import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import tools.jackson.databind.JsonNode;

/**
 * Represents a notice subtype from the SDK's notice-types.json file.
 */
public abstract class SdkNoticeSubtype implements Comparable<SdkNoticeSubtype> {
  private static final Pattern ID_PATTERN = Pattern.compile("^([A-Za-z_-]*)(\\d+)([A-Za-z_-][A-Za-z0-9_-]*)?$");

  private final String subTypeId;
  private final String documentType;
  private final String type;
  private final SortKey sortKey;

  protected SdkNoticeSubtype(String subTypeId, String documentType, String type) {
    this.subTypeId = subTypeId;
    this.documentType = documentType;
    this.type = type;

    this.sortKey = SortKey.of(subTypeId);
  }

  protected SdkNoticeSubtype(JsonNode json) {
    this(json.get("subTypeId").asString(null),
        json.get("documentType").asString(null),
        json.get("type").asString(null));
  }

  /**
   * Returns the notice subtype ID (e.g., "1", "3", "CEI", "E1", "X01").
   * This is the primary identifier used for phase generation.
   */
  public String getId() {
    return subTypeId;
  }

  public String getSubTypeId() {
    return subTypeId;
  }

  public String getDocumentType() {
    return documentType;
  }

  public String getType() {
    return type;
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
    SdkNoticeSubtype other = (SdkNoticeSubtype) obj;
    return Objects.equals(subTypeId, other.subTypeId);
  }

  @Override
  public int compareTo(SdkNoticeSubtype o) {
    return this.sortKey.compareTo(o.sortKey);
  }

  /** Compares subtype IDs by prefix, numeric part and suffix, as in {@link #compareTo}. */
  public static int compareIds(String first, String second) {
    return SortKey.of(first).compareTo(SortKey.of(second));
  }

  private record SortKey(String prefix, int number, String suffix) implements Comparable<SortKey> {
    static SortKey of(String id) {
      String text = id != null ? id : "";
      Matcher match = ID_PATTERN.matcher(text);
      if (!match.matches()) {
        return new SortKey(text, 0, "");
      }
      return new SortKey(match.group(1), Integer.parseInt(match.group(2)),
          match.group(3) != null ? match.group(3) : "");
    }

    @Override
    public int compareTo(SortKey other) {
      int cmp = this.prefix.compareTo(other.prefix);
      if (cmp != 0) {
        return cmp;
      }
      cmp = Integer.compare(this.number, other.number);
      return cmp != 0 ? cmp : this.suffix.compareTo(other.suffix);
    }
  }

  @Override
  public int hashCode() {
    return Objects.hash(subTypeId);
  }

  @Override
  public String toString() {
    return subTypeId;
  }
}
