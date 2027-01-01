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
package eu.europa.ted.eforms.sdk.repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.Validate;
import eu.europa.ted.eforms.sdk.SdkVersion;
import eu.europa.ted.eforms.sdk.entity.SdkBusinessEntity;
import eu.europa.ted.eforms.sdk.entity.SdkBusinessEntityProperty;
import eu.europa.ted.eforms.sdk.entity.SdkBusinessEntityProperty.ContainedEntity;
import eu.europa.ted.eforms.sdk.entity.SdkBusinessEntityProperty.EntityValued;
import eu.europa.ted.eforms.sdk.entity.SdkBusinessEntityProperty.Primitive;
import eu.europa.ted.eforms.sdk.entity.SdkBusinessEntityProperty.ReferencedEntity;
import eu.europa.ted.eforms.sdk.entity.SdkBusinessEntityProperty.ReferencedSupertype;
import eu.europa.ted.eforms.sdk.entity.SdkEntityFactory;
import eu.europa.ted.eforms.sdk.entity.SdkField;
import eu.europa.ted.eforms.sdk.entity.SdkNode;
import eu.europa.ted.eforms.sdk.json.businessentity.BusinessEntityHierarchy;
import eu.europa.ted.eforms.sdk.json.businessentity.BusinessEntityProperties;
import eu.europa.ted.eforms.sdk.json.businessentity.NoticeComposition;

/**
 * The business entities and Notice composition of one SDK. Use {@link #getBusinessEntities()}
 * for declarations and {@link #getNoticeComposition()} for properties at their paths in the Notice.
 */
public class SdkBusinessEntityRepository {
  private final Map<String, SdkBusinessEntity> entities;
  private final Map<String, SdkBusinessEntityProperty> noticeComposition;
  private final Map<String, List<SdkBusinessEntityProperty>> propertiesByField = new HashMap<>();
  private final Map<String, List<EntityValued>> propertiesByNode = new HashMap<>();
  private final Map<String, SdkField> targetIdentifierFields = new HashMap<>();

  /** Resolves the declarations and indexes the composition rooted at the Notice business entity. */
  protected SdkBusinessEntityRepository(final SdkVersion sdkVersion,
      final BusinessEntityHierarchy hierarchy, final BusinessEntityProperties properties,
      final NoticeComposition composition, final SdkFieldRepository fields,
      final SdkNodeRepository nodes) throws InstantiationException {
    this.entities = SdkEntityFactory.getSdkBusinessEntities(sdkVersion,
        Validate.notNull(hierarchy, "Missing business entity hierarchy").hierarchy(),
        Validate.notNull(properties, "Missing business entity property declarations").properties(),
        fields, nodes);
    this.noticeComposition = SdkEntityFactory.getSdkNoticeComposition(sdkVersion, composition,
        this.entities, fields, nodes);
    final var roleFields = new HashMap<SdkBusinessEntity, SdkField>();
    this.noticeComposition.values().forEach(property -> this.index(property, roleFields));
    this.propertiesByField.replaceAll((id, matches) -> List.copyOf(matches));
    this.propertiesByNode.replaceAll((id, matches) -> List.copyOf(matches));

    // A reference can precede the definition of its target in the composition.
    for (final var entity : this.entities.values()) {
      final var field = targetField(entity, roleFields);
      // A lookup can supply a node even when the target type declares none.
      if (field != null && (entity.getNode() == null
          || isWithin(nodes.get(field.getParentNodeId()), entity.getNode()))) {
        this.targetIdentifierFields.put(entity.getId(), field);
      }
    }
  }

  private void index(final SdkBusinessEntityProperty property,
      final Map<SdkBusinessEntity, SdkField> roleFields) {
    final var field = switch (property) {
      case Primitive primitive -> primitive.getField();
      case ReferencedEntity reference -> reference.getReferenceField();
      case ContainedEntity entity -> null;
    };
    if (field != null) {
      this.propertiesByField.computeIfAbsent(field.getId(), id -> new ArrayList<>()).add(property);
      if (property instanceof ReferencedSupertype self) {
        this.indexRoleField(self, roleFields);
      }
    }
    if (property instanceof EntityValued entity && entity.getNode() != null) {
      this.propertiesByNode.computeIfAbsent(entity.getNode().getId(), id -> new ArrayList<>()).add(entity);
    }
    if (property instanceof ContainedEntity container) {
      container.getProperties().values().forEach(child -> this.index(child, roleFields));
    }
  }

  private void indexRoleField(final ReferencedSupertype self,
      final Map<SdkBusinessEntity, SdkField> roleFields) {
    final var definition = self.getEnclosingProperty();
    final var role = definition == null ? this.entities.get("Notice") : definition.getEntityType();
    if (definition != null && role.getNode() != null && role.getNode() != definition.getNode()) {
      return;
    }
    final var field = self.getReferenceField();
    final var previous = roleFields.putIfAbsent(role, field);
    if (previous != null && previous != field) {
      throw new IllegalArgumentException("Conflicting target identifier fields for " + role.getId()
          + ": " + previous.getId() + " and " + field.getId());
    }
  }

  private static boolean isWithin(SdkNode node, final SdkNode anchor) {
    final var visited = new HashSet<SdkNode>();
    for (; node != null; node = node.getParent()) {
      if (node == anchor) {
        return true;
      }
      Validate.isTrue(visited.add(node), "Cyclic parent declaration at node %s", node.getId());
    }
    return false;
  }

  private static SdkField targetField(final SdkBusinessEntity entity,
      final Map<SdkBusinessEntity, SdkField> roleFields) {
    for (var type = entity; type != null; type = type.getBaseEntity()) {
      // A role stores its identifier in its own reference to the base entity.
      final var local = roleFields.get(type);
      if (local != null && type.getNode() == entity.getNode()) {
        return local;
      }
      final var identifier = type.getInstanceIdentifier();
      if (identifier != null && identifier.identifierField() != null) {
        return identifier.identifierField();
      }
    }
    return null;
  }

  /**
   * The field whose value on a candidate instance must match the stored reference.
   * For a role such as Tenderer this is its own reference to the organisation.
   * Otherwise the identifier can be declared by the entity or a base entity.
   * If the entity has no node of its own, check the field against the lookup node.
   * A fixed change identifier identifies a section and is handled separately by
   * {@link SdkBusinessEntity#getChangeIdentification()}.
   *
   * @param targetEntity SDK identifier of the concrete entity being selected
   * @return the matching field, or null if the entity is unknown or has no local identifier
   */
  public SdkField getTargetIdentifierField(final String targetEntity) {
    return this.targetIdentifierFields.get(targetEntity);
  }

  /** @return the business entities keyed by their SDK identifiers */
  public Map<String, SdkBusinessEntity> getBusinessEntities() {
    return this.entities;
  }

  /** @return the Notice business entity with its property declarations */
  public SdkBusinessEntity getNotice() {
    return this.entities.get("Notice");
  }

  /** @return the top-level properties of the Notice composition by name, in SDK order */
  public Map<String, SdkBusinessEntityProperty> getNoticeComposition() {
    return this.noticeComposition;
  }

  /**
   * @param path successive property names starting at Notice
   * @return the property in the Notice composition, or null for an empty or unknown path
   */
  public SdkBusinessEntityProperty getNoticeProperty(final List<String> path) {
    if (path.isEmpty()) {
      return null;
    }
    SdkBusinessEntityProperty property = this.noticeComposition.get(path.getFirst());
    for (int i = 1; i < path.size(); i++) {
      if (!(property instanceof ContainedEntity entity)) {
        return null;
      }
      property = entity.getProperty(path.get(i));
    }
    return property;
  }

  public SdkBusinessEntityProperty getNoticeProperty(final String... path) {
    return this.getNoticeProperty(List.of(path));
  }

  /**
   * @param fieldId an SDK field ID
   * @return primitive and referenced properties using this field, in notice composition order
   */
  public List<SdkBusinessEntityProperty> getPropertiesForField(final String fieldId) {
    return this.propertiesByField.getOrDefault(fieldId, List.of());
  }

  /**
   * @param nodeId an SDK node ID
   * @return all properties bound to that node in notice composition order, including references targeting it.
   *         The root node belongs to the Notice entity itself
   */
  public List<EntityValued> getPropertiesForNode(final String nodeId) {
    return this.propertiesByNode.getOrDefault(nodeId, List.of());
  }
}
