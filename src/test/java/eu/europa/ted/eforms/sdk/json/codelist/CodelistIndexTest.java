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
package eu.europa.ted.eforms.sdk.json.codelist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class CodelistIndexTest {
  @Test
  void readsThePublishedIndexAndLabel() {
    var index = new ObjectMapper().readValue("""
        {"codelists":[{"id":"child","parentId":"parent","filename":"child.gc",
                       "description":"Child list","_label":"codelist|name|child"}]}
        """, CodelistIndex.class);
    CodelistIndexEntry entry = index.getCodelists().getFirst();
    assertEquals("child", entry.getId());
    assertEquals("parent", entry.getParentId());
    assertEquals("child.gc", entry.getFilename());
    assertEquals("Child list", entry.getDescription());
    assertEquals("codelist|name|child", entry.getLabel());
  }
}
