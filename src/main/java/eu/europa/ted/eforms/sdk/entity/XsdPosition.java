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
package eu.europa.ted.eforms.sdk.entity;

import java.util.Map;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import tools.jackson.databind.JsonNode;

/**
 * One step in the schema order of a field or node.
 *
 * @param elementName the XML element name, including its namespace prefix
 * @param position the one-based position among the children of its immediate parent in the schema
 */
public record XsdPosition(String elementName, int position) {

  public XsdPosition {
    if (elementName == null || elementName.isBlank() || position < 1) {
      throw new IllegalArgumentException("Expected an element name and a positive schema position");
    }
  }

  // The SDK represents a step as a single property, for example {"cbc:PayableAmount":10}.
  @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
  static XsdPosition fromJson(JsonNode entry) {
    if (entry == null || !entry.isObject() || entry.size() != 1) {
      return null;
    }
    var step = entry.properties().iterator().next();
    var value = step.getValue();
    if (step.getKey().isBlank() || !value.isIntegralNumber() || !value.canConvertToInt()
        || value.intValue() < 1) {
      return null;
    }
    return new XsdPosition(step.getKey(), value.intValue());
  }

  @JsonValue
  Map<String, Integer> asJson() {
    return Map.of(elementName, position);
  }
}
