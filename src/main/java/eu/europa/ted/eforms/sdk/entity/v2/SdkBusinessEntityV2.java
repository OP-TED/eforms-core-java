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
package eu.europa.ted.eforms.sdk.entity.v2;

import eu.europa.ted.eforms.sdk.component.SdkComponent;
import eu.europa.ted.eforms.sdk.component.SdkComponentType;
import eu.europa.ted.eforms.sdk.entity.SdkBusinessEntity;
import eu.europa.ted.eforms.sdk.entity.SdkNode;
import eu.europa.ted.eforms.sdk.json.businessentity.BusinessEntity;

/** A business entity declared in the SDK 2 business entity hierarchy. */
@SdkComponent(versions = {"2"}, componentType = SdkComponentType.BUSINESS_ENTITY)
public final class SdkBusinessEntityV2 extends SdkBusinessEntity {

  /** The entity factory links parents, instance identifiers and properties after creating all entities. */
  public SdkBusinessEntityV2(final BusinessEntity declaration, final SdkNode node) {
    super(declaration.id(), declaration.name(), declaration.description(), declaration.labelId(),
        Boolean.TRUE.equals(declaration.repeatable()), node,
        changeIdentification(declaration.changeIdentification()));
  }

  private static ChangeIdentification changeIdentification(final BusinessEntity.ChangeIdentification change) {
    return change == null ? null : new ChangeIdentification(change.identifyInChangeNotice(),
        change.useInstanceIdentifier(), change.changeIdentifier());
  }
}
