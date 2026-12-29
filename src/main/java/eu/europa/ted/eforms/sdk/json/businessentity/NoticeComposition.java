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
package eu.europa.ted.eforms.sdk.json.businessentity;

import java.io.Serializable;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** The Notice composition as published in business-entity-composition.json. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NoticeComposition(String id, List<Element> properties) implements Serializable {
  /** An entity or primitive property in the published Notice composition. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Element(String name, String type, String entityType, String primitiveType,
      String fieldId, String nodeId, String absoluteXpath, List<Element> properties)
      implements Serializable {}
}
