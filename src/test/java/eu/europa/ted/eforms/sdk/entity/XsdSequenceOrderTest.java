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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import eu.europa.ted.eforms.sdk.SdkVersion;
import eu.europa.ted.eforms.sdk.entity.v1.SdkFieldV1;
import eu.europa.ted.eforms.sdk.entity.v1.SdkNodeV1;
import eu.europa.ted.eforms.sdk.entity.v2.SdkFieldV2;
import eu.europa.ted.eforms.sdk.entity.v2.SdkNodeV2;

class XsdSequenceOrderTest {
  private final ObjectMapper mapper = new ObjectMapper();

  @Test
  void namedPositionsKeepTheirOrderThroughBothLoadingRoutes() throws Exception {
    var field = mapper.readTree("""
        {"id":"BT-720-Tender","type":"amount","parentNodeId":"ND-LotTender",
         "xpathAbsolute":"/*/cac:LegalMonetaryTotal/cbc:PayableAmount",
         "xpathRelative":"cac:LegalMonetaryTotal/cbc:PayableAmount",
         "xsdSequenceOrder":[{"cac:LegalMonetaryTotal":9},{"cbc:PayableAmount":10}]}
        """);
    var node = mapper.readTree("""
        {"id":"ND-RegistrarAddress","parentId":"ND-Root",
         "xpathAbsolute":"/*/cac:CorporateRegistrationScheme/cac:JurisdictionRegionAddress",
         "xpathRelative":"cac:CorporateRegistrationScheme/cac:JurisdictionRegionAddress",
         "xsdSequenceOrder":[{"cac:CorporateRegistrationScheme":13},{"cac:JurisdictionRegionAddress":5}]}
        """);
    var fieldOrder = List.of(new XsdPosition("cac:LegalMonetaryTotal", 9),
        new XsdPosition("cbc:PayableAmount", 10));
    var nodeOrder = List.of(new XsdPosition("cac:CorporateRegistrationScheme", 13),
        new XsdPosition("cac:JurisdictionRegionAddress", 5));
    for (var version : List.of(new SdkVersion("1.16"), new SdkVersion("2.0"))) {
      var readField = SdkEntityFactory.getSdkField(version, field);
      var readNode = SdkEntityFactory.getSdkNode(version, node);
      assertEquals(fieldOrder, readField.getXsdSequenceOrder());
      assertEquals(nodeOrder, readNode.getXsdSequenceOrder());
      assertEquals(field.get("xsdSequenceOrder"), mapper.valueToTree(readField.getXsdSequenceOrder()));
      assertEquals(node.get("xsdSequenceOrder"), mapper.valueToTree(readNode.getXsdSequenceOrder()));
      assertThrows(UnsupportedOperationException.class, () -> readField.getXsdSequenceOrder().clear());
      assertThrows(UnsupportedOperationException.class, () -> readNode.getXsdSequenceOrder().clear());
    }
    for (var type : List.of(SdkFieldV1.class, SdkFieldV2.class)) {
      assertEquals(fieldOrder, mapper.treeToValue(field, type).getXsdSequenceOrder());
    }
    for (var type : List.of(SdkNodeV1.class, SdkNodeV2.class)) {
      assertEquals(nodeOrder, mapper.treeToValue(node, type).getXsdSequenceOrder());
    }
  }

  @Test
  void aPositionKeepsTheSdkSpellingWhenReadAndWritten() {
    var entry = mapper.readTree("{\"cbc:PayableAmount\":10}");
    var step = mapper.treeToValue(entry, XsdPosition.class);
    assertEquals("cbc:PayableAmount", step.elementName());
    assertEquals(10, step.position());
    assertEquals(entry, mapper.valueToTree(step));
  }

  @Test
  void aPositionRequiresANameAndAPositiveNumber() {
    assertThrows(IllegalArgumentException.class, () -> new XsdPosition(null, 1));
    assertThrows(IllegalArgumentException.class, () -> new XsdPosition(" ", 1));
    assertThrows(IllegalArgumentException.class, () -> new XsdPosition("cbc:ID", 0));
  }

  @Test
  void anIncompleteOrderCannotSupplyAPartialRoute() {
    assertEquals(List.of(), XsdSequenceOrder.read(null));
    for (String json : List.of("null", "[]", "{}", "[{}]", "[null]", "[{\"a\":1,\"b\":2}]",
      "[{\"a\":1},{\"b\":0}]", "[{\" \":1}]", "[{\"a\":-1}]", "[{\"a\":1.5}]", "[{\"a\":2147483648}]")) {
      assertEquals(List.of(), XsdSequenceOrder.read(mapper.readTree(json)), json);
    }
  }
}
