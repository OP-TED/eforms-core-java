package eu.europa.ted.eforms.sdk.entity.v2;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ted.eforms.sdk.entity.SdkField;

/**
 * Jackson builds a field of SDK 2 from the SDK 2 format, the JSON format of fields/fwd/fields.json,
 * exactly as the ECL does with {@link SdkFieldV2#SdkFieldV2(JsonNode)}.
 */
class SdkFieldV2Test {

  private static final Path FIELDS_JSON =
      Path.of("src", "test", "resources", "sdk-fixture", "2.0", "fields", "fwd", "fields.json");

  private static final ObjectMapper MAPPER = new ObjectMapper();

  @Test
  void testJacksonReadsAFieldAsTheEclDoes() throws IOException {
    for (final JsonNode json : MAPPER.readTree(FIELDS_JSON.toFile()).get("fields")) {
      final SdkFieldV2 read = MAPPER.readValue(json.toString(), SdkFieldV2.class);

      assertEquals(gettersOf(new SdkFieldV2(json)), gettersOf(read), json.toString());
    }
  }

  /** The fixture has the cases this test is about; it fails if they are removed. */
  @Test
  void testTheFixtureHasAFieldWithEachPropertyOfTheSdk2Format() throws IOException {
    final JsonNode fields = MAPPER.readTree(FIELDS_JSON.toFile()).get("fields");

    assertEquals(List.of(true, true, true), Arrays.asList(
        has(fields, "codelist"), has(fields, "disclosureControl"), repeatableIn(fields)));
  }

  private static boolean has(final JsonNode fields, final String property) {
    for (final JsonNode field : fields) {
      if (field.has(property)) {
        return true;
      }
    }
    return false;
  }

  private static boolean repeatableIn(final JsonNode fields) {
    for (final JsonNode field : fields) {
      if (field.path("repeatable").asBoolean(false)) {
        return true;
      }
    }
    return false;
  }

  private static List<Object> gettersOf(final SdkField field) {
    return Arrays.asList(field.getId(), field.getType(), field.getParentNodeId(),
        field.getXpathAbsolute(), field.getXpathRelative(), field.getCodelistId(),
        field.isRepeatable(), field.getPrivacyCode(), field.getPrivacySettings(),
        field.getWithholdingCondition(), field.getUndisclosedFieldSelector(),
        field.getAttributes(), field.getAttributeOf(), field.getAttributeName());
  }
}
