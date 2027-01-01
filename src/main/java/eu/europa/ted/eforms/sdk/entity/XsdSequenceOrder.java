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

import java.util.ArrayList;
import java.util.List;
import tools.jackson.databind.JsonNode;

/** The SDK records one element name and its position for each step below the parent node. */
final class XsdSequenceOrder {
  private XsdSequenceOrder() {}

  static List<XsdPosition> read(JsonNode entries) {
    if (entries == null || !entries.isArray()) {
      return List.of();
    }
    var order = new ArrayList<XsdPosition>(entries.size());
    for (var entry : entries) {
      var step = XsdPosition.fromJson(entry);
      // A partial sequence would give the remaining steps the wrong parents.
      if (step == null) {
        return List.of();
      }
      order.add(step);
    }
    return List.copyOf(order);
  }
}
