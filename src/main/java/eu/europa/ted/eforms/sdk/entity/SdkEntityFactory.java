package eu.europa.ted.eforms.sdk.entity;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.apache.commons.lang3.Validate;
import tools.jackson.databind.JsonNode;
import eu.europa.ted.eforms.sdk.SdkVersion;
import eu.europa.ted.eforms.sdk.component.SdkComponentFactory;
import eu.europa.ted.eforms.sdk.component.SdkComponentType;
import eu.europa.ted.eforms.sdk.entity.SdkBusinessEntity.InstanceIdentifier;
import eu.europa.ted.eforms.sdk.entity.SdkBusinessEntityProperty.ContainedEntity;
import eu.europa.ted.eforms.sdk.entity.SdkBusinessEntityProperty.Primitive;
import eu.europa.ted.eforms.sdk.entity.SdkBusinessEntityProperty.ReferencedEntity;
import eu.europa.ted.eforms.sdk.entity.SdkBusinessEntityProperty.ReferencedSupertype;
import eu.europa.ted.eforms.sdk.json.businessentity.BusinessEntity;
import eu.europa.ted.eforms.sdk.json.businessentity.BusinessEntityProperty;
import eu.europa.ted.eforms.sdk.json.businessentity.NoticeComposition;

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

  static <T> T binding(final Map<String, T> repository, final String id, final String kind,
      final String owner) {
    if (id == null) {
      return null;
    }
    final T value = repository.get(id);
    Validate.isTrue(value != null, "Unknown %s %s referenced by %s", kind, id, owner);
    return value;
  }

  private static void requireBusinessEntitySupport(final SdkVersion sdkVersion) {
    Validate.notNull(sdkVersion, "Undefined SDK version");
    Validate.isTrue(INSTANCE.isSupported(sdkVersion, SdkComponentType.BUSINESS_ENTITY),
        "ECL does not support loading business entities for SDK [%s]", sdkVersion);
  }

  /**
   * Builds the business entities from their hierarchy and property declarations.
   * The fields and nodes supply instance identifiers, captions and anchors.
   *
   * @param sdkVersion the version of the SDK that supplied the declarations
   * @param hierarchy the business entity declarations
   * @param declarations the property declarations
   * @param fields the fields of the same SDK by ID
   * @param nodes the nodes of the same SDK by ID
   * @return the connected business entities by ID, in declaration order
   * @throws IllegalArgumentException if ECL has no business entity implementation for this SDK
   * @throws InstantiationException if a business entity cannot be created
   */
  public static Map<String, SdkBusinessEntity> getSdkBusinessEntities(final SdkVersion sdkVersion,
      final List<BusinessEntity> hierarchy, final List<BusinessEntityProperty> declarations,
      final Map<String, SdkField> fields, final Map<String, SdkNode> nodes) throws InstantiationException {
    requireBusinessEntitySupport(sdkVersion);
    Validate.notNull(hierarchy, "Missing business entity hierarchy");
    Validate.notNull(declarations, "Missing business entity property declarations");
    Validate.notNull(fields, "Missing SDK fields");
    Validate.notNull(nodes, "Missing SDK nodes");
    final Map<String, SdkBusinessEntity> entities = new LinkedHashMap<>();
    for (final var declaration : hierarchy) {
      Validate.notNull(declaration, "Null business entity in hierarchy");
      final String id = Validate.notNull(declaration.id(), "Missing business entity ID");
      final var entity = INSTANCE.getComponentImpl(sdkVersion, SdkComponentType.BUSINESS_ENTITY,
          SdkBusinessEntity.class, declaration, binding(nodes, declaration.nodeId(), "node", id));
      Validate.isTrue(entities.putIfAbsent(id, entity) == null, "Duplicate business entity: %s", id);
    }
    for (final var declaration : hierarchy) {
      final String id = declaration.id();
      final var identifier = declaration.instanceIdentifier();
      final var baseEntity = binding(entities, declaration.parentId(), "parent business entity", id);
      entities.get(id).link(baseEntity, identifier == null ? null : new InstanceIdentifier(
          identifier.prefix(), identifier.schemeName(),
          binding(entities, identifier.referencedBusinessEntityId(), "business entity", id),
          binding(fields, identifier.identifierFieldId(), "identifier field", id),
          binding(fields, identifier.captionFieldId(), "caption field", id)));
    }
    checkHierarchy(entities);
    final var members = new LinkedHashMap<String, Map<String, BusinessEntityProperty>>();
    for (final var property : declarations) {
      Validate.notNull(property, "Null business entity property declaration");
      final String owner = Validate.notNull(property.entityId(),
          "Missing entityId in property declaration for %s", property.name());
      final String name = Validate.notNull(property.name(), "Missing property name on %s", owner);
      Validate.isTrue(entities.containsKey(owner), "Unknown owner of property %s: %s", name, owner);
      final var properties = members.computeIfAbsent(owner, key -> new LinkedHashMap<>());
      Validate.isTrue(properties.putIfAbsent(name, property) == null, "Duplicate property: %s.%s", owner, name);
    }
    members.forEach((id, properties) -> declare(entities.get(id), properties, entities));
    return Collections.unmodifiableMap(entities);
  }

  /**
   * Resolves the fields and nodes of the properties at each path in the Notice composition.
   *
   * @param sdkVersion the version of the SDK that supplied the composition
   * @param composition the published composition rooted at Notice
   * @param entities the business entities of the same SDK by ID
   * @param fields the fields of the same SDK by ID
   * @param nodes the nodes of the same SDK by ID
   * @return the top-level properties in composition order, with their nested properties
   * @throws IllegalArgumentException if ECL has no business entity implementation for this SDK
   */
  public static Map<String, SdkBusinessEntityProperty> getSdkNoticeComposition(
      final SdkVersion sdkVersion, final NoticeComposition composition,
      final Map<String, SdkBusinessEntity> entities, final Map<String, SdkField> fields,
      final Map<String, SdkNode> nodes) {
    requireBusinessEntitySupport(sdkVersion);
    Validate.notNull(composition, "Missing Notice composition");
    Validate.notNull(entities, "Missing business entities");
    Validate.notNull(fields, "Missing SDK fields");
    Validate.notNull(nodes, "Missing SDK nodes");
    Validate.isTrue("Notice".equals(composition.id()),
        "Expected Notice as composition root, found %s", composition.id());
    final var notice = Validate.notNull(entities.get(composition.id()), "Missing Notice business entity");
    return compose(notice, null,
        Validate.notNull(composition.properties(), "Missing notice properties"), fields, nodes);
  }

  // The two SDK files encode each reference as two siblings, in either order.
  private static final String SELF = "_self_";
  private static final String LOOKUP_PREFIX = "_lookup_";

  private static String referenceName(final String name) {
    if (!name.startsWith(LOOKUP_PREFIX) || !name.endsWith("_") || name.length() <= LOOKUP_PREFIX.length() + 1) {
      return null;
    }
    final String member = name.substring(LOOKUP_PREFIX.length(), name.length() - 1);
    return "self".equals(member) ? SELF : member;
  }

  private static void declare(final SdkBusinessEntity owner, final Map<String, BusinessEntityProperty> members,
      final Map<String, SdkBusinessEntity> entities) {
    final var targets = new LinkedHashMap<String, SdkBusinessEntity>();
    for (final var property : members.values()) {
      final String source = referenceName(property.name());
      if (source != null) {
        final String path = owner.getId() + "." + property.name();
        final var reference = members.get(source);
        Validate.isTrue(reference != null, "Missing reference property for %s", path);
        Validate.isTrue("id-ref".equals(reference.dataType()),
            "Lookup %s requires an id-ref property named %s", path, source);
        Validate.isTrue(property.dataType() == null && property.entityType() != null,
            "Expected an entity lookup at %s", path);
        targets.put(source, binding(entities, property.entityType(), "business entity", path));
      }
    }
    for (final var property : members.values()) {
      final String name = property.name();
      if (referenceName(name) != null) {
        continue;
      }
      final String path = owner.getId() + "." + name;
      final var declaring = property.inherits() == null ? owner
          : binding(entities, property.inherits(), "declaring business entity", path);
      final var declaredType = binding(entities, property.entityType(), "business entity", path);
      final var target = targets.get(name);
      if (target != null) {
        owner.declare(SELF.equals(name)
            ? new ReferencedSupertype(property, declaring, declaredType, target)
            : new ReferencedEntity(property, declaring, declaredType, target));
      } else if (property.dataType() == null && declaredType != null) {
        owner.declare(new ContainedEntity(property, declaring, declaredType));
      } else {
        owner.declare(new Primitive(property, declaring));
      }
    }
  }

  static Map<String, SdkBusinessEntityProperty> compose(final SdkBusinessEntity owner,
      final ContainedEntity parent, final List<NoticeComposition.Element> elements,
      final Map<String, SdkField> fields, final Map<String, SdkNode> nodes) {
    final var entries = new LinkedHashMap<String, NoticeComposition.Element>();
    final var lookups = new LinkedHashMap<String, NoticeComposition.Element>();
    final String prefix = parent == null ? "" : String.join(".", parent.getPath()) + ".";
    for (final var entry : elements) {
      Validate.notNull(entry, "Null composition property on %s", owner.getId());
      final String name = Validate.notNull(entry.name(), "Missing property name on %s", owner.getId());
      final String source = referenceName(name);
      if (source == null) {
        Validate.isTrue(entries.putIfAbsent(name, entry) == null, "Duplicate composition property: %s%s", prefix, name);
      } else {
        final String path = prefix + name;
        Validate.isTrue(lookups.putIfAbsent(source, entry) == null, "Duplicate composition property: %s", path);
        Validate.isTrue("entity".equals(entry.type()), "Expected an entity lookup at %s", path);
        if (entry.properties() != null && !entry.properties().isEmpty()) {
          throw new IllegalArgumentException("A lookup is a leaf in the published composition: "
              + path + "." + entry.properties().getFirst().name());
        }
      }
    }
    final var properties = new LinkedHashMap<String, SdkBusinessEntityProperty>();
    for (final var entry : entries.values()) {
      final String name = entry.name();
      final String path = prefix + name;
      final var declaration = Validate.notNull(owner.getProperty(name), "Unknown property: %s", path);
      switch (entry.type()) {
        case "primitive" -> {
          Validate.notNull(entry.primitiveType(), "Missing primitive type for %s", path);
          final var field = binding(fields, entry.fieldId(), "field", path);
          if (declaration instanceof ReferencedEntity reference) {
            final var lookup = lookups.remove(name);
            final var target = lookup == null ? null : binding(nodes, lookup.nodeId(), "node", prefix + lookup.name());
            properties.put(name, reference.bind(parent, field, target));
          } else {
            properties.put(name, new Primitive(declaration, parent, field));
          }
        }
        case "entity" -> {
          if (!(declaration instanceof ContainedEntity entity)) {
            throw new IllegalArgumentException("Expected a structural entity property at " + path);
          }
          final var node = binding(nodes, entry.nodeId(), "node", path);
          properties.put(name, new ContainedEntity(entity, parent, node, entry, fields, nodes));
        }
        case null, default -> throw new IllegalArgumentException(
            "Unknown composition property type " + entry.type() + " at " + path);
      }
    }
    if (!lookups.isEmpty()) {
      final var unpaired = lookups.firstEntry();
      throw new IllegalArgumentException("Lookup " + prefix + unpaired.getValue().name()
          + " has no matching reference property " + prefix + unpaired.getKey());
    }
    return Collections.unmodifiableMap(properties);
  }

  private static void checkHierarchy(final Map<String, SdkBusinessEntity> entities) {
    final var checked = new HashSet<SdkBusinessEntity>();
    final var chain = new HashSet<SdkBusinessEntity>();
    for (final var entity : entities.values()) {
      for (var ancestor = entity; ancestor != null && !checked.contains(ancestor);
          ancestor = ancestor.getBaseEntity()) {
        Validate.isTrue(chain.add(ancestor), "Cyclic business entity hierarchy at %s", ancestor.getId());
      }
      checked.addAll(chain);
      chain.clear();
    }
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
