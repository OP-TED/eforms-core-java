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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import eu.europa.ted.eforms.sdk.SdkVersion;
import eu.europa.ted.eforms.sdk.entity.SdkBusinessEntityProperty.ContainedEntity;
import eu.europa.ted.eforms.sdk.entity.SdkBusinessEntityProperty.Primitive;
import eu.europa.ted.eforms.sdk.entity.SdkBusinessEntityProperty.ReferencedEntity;
import eu.europa.ted.eforms.sdk.entity.SdkBusinessEntityProperty.ReferencedSupertype;
import eu.europa.ted.eforms.sdk.entity.SdkEntityFactory;
import eu.europa.ted.eforms.sdk.entity.v2.SdkBusinessEntityV2;
import eu.europa.ted.eforms.sdk.json.businessentity.BusinessEntityHierarchy;
import eu.europa.ted.eforms.sdk.json.businessentity.BusinessEntityProperties;
import eu.europa.ted.eforms.sdk.json.businessentity.NoticeComposition;

class SdkBusinessEntityRepositoryTest {
  private static final SdkVersion SDK = new SdkVersion("2.0");
  private static final Path SDK_ROOT = Path.of("src/test/resources/sdk-business-entities");
  private static final Path FOLDER = SDK_ROOT.resolve("2.0");
  private static final String STREET = "BT-510(a)-Organization-Company";

  private static JsonNode read(final String file) throws IOException {
    return new ObjectMapper().readTree(Files.readString(FOLDER.resolve("fields/fwd").resolve(file)));
  }

  @Test
  void preservesReportedTypesPathsAndDuplicatesBeforeResolution() throws Exception {
    final var mapper = new ObjectMapper();
    final var composition = mapper.readValue("""
        {"id":"Notice","properties":[{"name":"duration","type":"entity",
          "entityType":"LotProcurementScope","absoluteXpath":"/notice/duration"}]}
        """, NoticeComposition.class);
    final var duration = composition.properties().getFirst();
    assertEquals("LotProcurementScope", duration.entityType());
    assertEquals("/notice/duration", duration.absoluteXpath());

    final var properties = mapper.readValue("""
        {"properties":[{"name":"duration","entityId":"Notice","entityType":"LotDuration"},
                       {"name":"duration","entityId":"Notice","entityType":"OtherDuration"}]}
        """, BusinessEntityProperties.class);
    assertEquals(2, properties.properties().size());
    assertEquals("LotDuration", properties.properties().getFirst().entityType());
    assertEquals("OtherDuration", properties.properties().getLast().entityType());
  }

  @Test
  void acceptsAdditionalMetadataInAllThreeBusinessEntityFiles() throws Exception {
    final var mapper = JsonMapper.builderWithJackson2Defaults().build();
    final var hierarchy = mapper.readTree("""
        {"version":2,"hierarchy":[{"id":"Notice","extra":true,
          "instanceIdentifier":{"prefix":"N","extra":true},
          "changeIdentification":{"identifyInChangeNotice":false,"extra":true}}]}
        """);
    final var properties = mapper.readTree("""
        {"id":"properties","properties":[{"entityId":"Notice","name":"title",
          "dataType":"text","description":"The notice title"}]}
        """);
    final var composition = mapper.readTree("""
        {"id":"Notice","version":2,"properties":[{"name":"title","type":"primitive",
          "primitiveType":"text","extra":{"key":"value"}}]}
        """);

    // Applications can also read the published records directly with a strict mapper.
    final var notice = mapper.treeToValue(hierarchy, BusinessEntityHierarchy.class).hierarchy().getFirst();
    assertEquals("N", notice.instanceIdentifier().prefix());
    assertEquals(false, notice.changeIdentification().identifyInChangeNotice());
    final var title = mapper.treeToValue(properties, BusinessEntityProperties.class).properties().getFirst();
    assertEquals("title", title.name());
    assertEquals("text", mapper.treeToValue(composition, NoticeComposition.class)
        .properties().getFirst().primitiveType());

    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var repository = SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromJson(SDK,
        hierarchy, properties, composition, fields, nodes);
    assertEquals(title.name(), repository.getNotice().getProperty("title").getName());
  }

  @Test
  void nullFlagsDoNotPreventResolution() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var mapper = new ObjectMapper();
    final var repository = SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromJson(SDK,
        mapper.readTree("""
            {"hierarchy":[{"id":"Notice","repeatable":null,
             "changeIdentification":{"identifyInChangeNotice":null,"useInstanceIdentifier":null}}]}
            """),
        mapper.readTree("""
            {"properties":[{"entityId":"Notice","name":"title","dataType":"text","repeatable":null}]}
            """),
        mapper.readTree("""
            {"id":"Notice","properties":[{"name":"title","type":"primitive","primitiveType":"text"}]}
            """), fields, nodes);
    final var notice = repository.getNotice();
    assertEquals(false, notice.isRepeatable());
    assertNull(notice.getChangeIdentification().useInstanceIdentifier());
    assertEquals(false, notice.getProperty("title").isRepeatable());
  }

  @Test
  void entityFactoryUsesTheSdkMajorVersionAndLinksTheWholeHierarchy() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var mapper = new ObjectMapper();
    final var hierarchy = mapper.treeToValue(read("business-entity-hierarchy.json"), BusinessEntityHierarchy.class);
    final var properties = mapper.treeToValue(read("business-entity-properties.json"), BusinessEntityProperties.class);
    final var composition = mapper.treeToValue(read("business-entity-composition.json"), NoticeComposition.class);
    final var version = new SdkVersion("2.0.0-alpha.7");
    final var entities = SdkEntityFactory.getSdkBusinessEntities(version, hierarchy.hierarchy(),
        properties.properties(), fields, nodes);

    assertTrue(entities.values().stream().allMatch(SdkBusinessEntityV2.class::isInstance));
    final var buyer = entities.get("Buyer");
    assertEquals("Buyer", buyer.getName());
    assertEquals("business-entity|name|Buyer", buyer.getLabelId());
    assertTrue(buyer.isRepeatable());
    assertEquals("BUYER", buyer.getChangeIdentification().changeIdentifier());
    assertSame(entities.get("BuyerOrganisation"), buyer.getBaseEntity());
    assertSame(nodes.get("ND-ContractingParty"), buyer.getNode());
    assertSame(fields.get("OPT-300-Procedure-Buyer"), buyer.getInstanceIdentifier().identifierField());
    final var declaration = (ContainedEntity) entities.get("Notice").getProperty("buyers");
    assertSame(buyer, declaration.getEntityType());
    final var propertiesInNotice = SdkEntityFactory.getSdkNoticeComposition(version, composition,
        entities, fields, nodes);
    final var buyers = (ContainedEntity) propertiesInNotice.get("buyers");
    assertSame(buyer, buyers.getEntityType());
    assertSame(nodes.get("ND-ContractingParty"), buyers.getNode());
    assertSame(declaration, entities.get("Notice").getProperty("buyers"));
    assertTrue(declaration.getProperties().isEmpty());
    assertSame(buyers, buyers.getProperty("_self_").getEnclosingProperty());
    assertNull(declaration.getNode());
  }

  @Test
  void entityFactoryRejectsUnsupportedVersionsBeforeReadingDeclarations() {
    for (final var version : List.of(new SdkVersion("1.16"), new SdkVersion("3.0"))) {
      final var failure = assertThrows(IllegalArgumentException.class,
          () -> SdkEntityFactory.getSdkBusinessEntities(version, List.of(), List.of(), Map.of(), Map.of()));
      assertTrue(failure.getMessage().contains(version.toString()), failure.getMessage());
      assertTrue(failure.getMessage().contains("business entities"), failure.getMessage());
      final var compositionFailure = assertThrows(IllegalArgumentException.class, () -> SdkEntityFactory.getSdkNoticeComposition(
          version, new NoticeComposition("Notice", List.of()), Map.of(), Map.of(), Map.of()));
      assertEquals(failure.getMessage(), compositionFailure.getMessage());
    }
  }

  @Test
  void allLoadingRoutesLinkTheSameFieldsAndNodesUnderEveryPath() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var fromRoot =
        SdkRepositoryFactory.getSdkBusinessEntityRepository(SDK, SDK_ROOT, fields, nodes);
    final var fromFolder = SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromFolder(SDK, FOLDER,
        fields, nodes);
    final var fromJson = SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromJson(SDK,
        read("business-entity-hierarchy.json"), read("business-entity-properties.json"),
        read("business-entity-composition.json"), fields, nodes);

    for (final var repository : List.of(fromRoot, fromFolder, fromJson)) {
      final var root = repository.getNotice();
      assertTrue(root instanceof SdkBusinessEntityV2);
      assertSame(repository.getBusinessEntities().get("Notice"), root);
      assertSame(nodes.get("ND-Root"), root.getNode());
      assertTrue(repository.getPropertiesForNode("ND-Root").isEmpty());
      assertNull(repository.getNoticeProperty());

      final var buyer = (ContainedEntity) repository.getNoticeProperty("buyers");
      assertSame(buyer, repository.getNoticeComposition().get("buyers"));
      assertNull(root.getProperty("buyers").getPath());
      final var street = (Primitive) repository.getNoticeProperty("buyers", "address", "addressLine1");
      assertSame(fields.get(STREET), street.getField());
      assertSame(buyer.getProperty("address"), street.getEnclosingProperty());
      assertSame(nodes.get("ND-CompanyAddress"), street.getEnclosingProperty().getNode());
      assertEquals(List.of("buyers", "address", "addressLine1"), street.getPath());
      assertSame(street, repository.getNoticeProperty(street.getPath()));
      assertEquals(List.of(street, repository.getNoticeProperty("organisations", "address", "addressLine1")),
          repository.getPropertiesForField(STREET));
      assertEquals(List.of(buyer.getProperty("_self_"), repository.getNoticeProperty("organisations"),
          repository.getNoticeProperty("result", "tenderingParties", "subContractors", "mainContractors")),
          repository.getPropertiesForNode("ND-Organization"));
    }
  }

  @Test
  void preservesLogicalTypesPolymorphicCompositionAndUnboundProperties() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var repository = SdkRepositoryFactory.getSdkBusinessEntityRepository(SDK, SDK_ROOT,
        fields, nodes);
    final var buyer = (ContainedEntity) repository.getNoticeProperty("buyers");
    // The buyer holds an ID reference. The lookup is an entity with no inline children.
    assertSame(repository.getBusinessEntities().get("BuyerOrganisation"), buyer.getEntityType().getBaseEntity());
    final var key = buyer.getEntityType().getInstanceIdentifier();
    assertSame(fields.get("OPT-300-Procedure-Buyer"), key.identifierField());
    assertSame(fields.get("BT-500-Organization-Company"), key.captionField());
    assertSame(repository.getBusinessEntities().get("Organisation"), key.referencedBusinessEntity());
    final var self = (ReferencedSupertype) buyer.getProperty("_self_");
    assertSame(buyer.getEntityType().getBaseEntity(), self.getEntityType());
    assertNull(buyer.getEnclosingProperty());
    assertSame(buyer, self.getEnclosingProperty());
    assertSame(fields.get("OPT-300-Procedure-Buyer"), self.getReferenceField());
    assertSame(nodes.get("ND-Organization"), self.getNode());
    assertNull(repository.getNoticeProperty("buyers", "_self_", "name"));
    assertNull(buyer.getProperty("_lookup_self_"));
    assertNull(repository.getNoticeProperty("organisations", "_self_"));
    final var address = (ContainedEntity) buyer.getProperty("address");
    assertSame(repository.getBusinessEntities().get("Organisation"), address.getDeclaringEntity());
    final var declaration = (ContainedEntity) buyer.getEntityType().getProperty("address");
    assertSame(declaration.getDeclaringEntity(), address.getDeclaringEntity());
    assertSame(declaration.getEntityType(), address.getEntityType());
    assertNull(declaration.getNode());
    assertSame(nodes.get("ND-CompanyAddress"), address.getNode());

    // The composition reports the host type for duration and a physical type for its value.
    final var duration = (ContainedEntity) repository.getNoticeProperty("lots", "procurementScope", "duration");
    assertSame(repository.getBusinessEntities().get("LotDuration"), duration.getEntityType());
    assertSame(nodes.get("ND-LotDuration"), duration.getNode());
    final var number = (Primitive) duration.getProperty("periodNumber");
    assertEquals("number", number.getDeclaredDataType());
    assertEquals("duration", number.getDataType());
    assertSame(fields.get("BT-36-Lot"), number.getField());

    final var privacy = (ContainedEntity) repository.getNoticeProperty("_privacy_crossBorderLawDescription_");
    assertNull(privacy.getNode());
    assertNull(((Primitive) privacy.getProperty("privacyCode")).getField());
    assertNull(privacy.getProperty("absent"));
    assertTrue(repository.getPropertiesForField("BT-500-Organization-Company").isEmpty());
  }

  @Test
  void pairsReferentialCompositionInEitherPropertyOrder() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var repository = SdkRepositoryFactory.getSdkBusinessEntityRepository(SDK, SDK_ROOT, fields, nodes);

    final var lotResult = (ContainedEntity) repository.getNoticeProperty("result", "lotResults");
    final var lotReference = (ReferencedEntity) lotResult.getProperty("lotReference");
    assertSame(fields.get("BT-13713-LotResult"), lotReference.getReferenceField());
    assertSame(repository.getBusinessEntities().get("Lot"), lotReference.getEntityType());
    assertSame(nodes.get("ND-Lot"), lotReference.getNode());
    assertSame(lotReference, repository.getPropertiesForField("BT-13713-LotResult").getFirst());
    assertTrue(repository.getPropertiesForNode("ND-Lot").contains(lotReference));
    assertNull(lotResult.getProperty("_lookup_lotReference_"));
    assertNull(repository.getNoticeProperty("result", "lotResults", "lotReference", "identifier"));

    final var contractors = (ReferencedEntity) repository.getNoticeProperty(
        "result", "tenderingParties", "subContractors", "mainContractors");
    assertEquals("Tenderer", contractors.getDeclaredEntityType().getId());
    assertEquals("Organisation", contractors.getEntityType().getId());
    assertSame(nodes.get("ND-Organization"), contractors.getNode());
    assertSame(fields.get("OPT-301-Tenderer-MainCont"), contractors.getReferenceField());
  }

  @Test
  void supertypeReferenceBelongsToTheDerivedEntity() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var repository = SdkRepositoryFactory.getSdkBusinessEntityRepository(SDK, SDK_ROOT, fields, nodes);
    final var buyer = repository.getBusinessEntities().get("Buyer");
    final var reference = (ReferencedSupertype) buyer.getProperty("_self_");
    assertSame(buyer, reference.getDeclaringEntity());
    assertNull(reference.getEnclosingProperty());
    assertSame(buyer.getBaseEntity(), reference.getEntityType());
    assertNull(reference.getReferenceField());
    assertNull(reference.getNode());
    assertNull(buyer.getProperty("_lookup_self_"));
    assertEquals(ContainedEntity.class, repository.getNoticeProperty("buyers").getClass());
    assertSame(repository.getNoticeProperty("buyers", "_self_"),
        repository.getPropertiesForField("OPT-300-Procedure-Buyer").getFirst());
  }

  @Test
  void matchesAnInstanceAtTheTargetNodeEvenWhenItsIdentifierIsInherited() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var repository = SdkRepositoryFactory.getSdkBusinessEntityRepository(SDK, SDK_ROOT, fields, nodes);
    assertSame(fields.get("BT-137-Lot"), repository.getTargetIdentifierField("Lot"));
    assertSame(fields.get("OPT-200-Organization-Company"), repository.getTargetIdentifierField("BuyerOrganisation"));
    assertSame(fields.get("OPT-300-Procedure-Buyer"), repository.getTargetIdentifierField("Buyer"));
    assertEquals("BUYER", repository.getBusinessEntities().get("Buyer").getChangeIdentification().changeIdentifier());
    // This extract has no local tenderer reference. The organisation's field is elsewhere.
    assertNull(repository.getTargetIdentifierField("Tenderer"));
    assertNull(repository.getTargetIdentifierField("Section"));
    assertNull(repository.getTargetIdentifierField("NoticeResult"));
    assertNull(repository.getTargetIdentifierField("Unknown"));
  }

  @Test
  void theCompositionCanIdentifyARoleEvenWhenItsTypeHasNoAnchor() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var hierarchy = read("business-entity-hierarchy.json");
    final var buyer = hierarchy.get("hierarchy").valueStream().filter(e -> "Buyer".equals(e.get("id").asString()))
        .findFirst().orElseThrow().asObject();
    buyer.remove("nodeId");
    buyer.remove("instanceIdentifier");
    final var repository = SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromJson(SDK,
        hierarchy, read("business-entity-properties.json"), read("business-entity-composition.json"), fields, nodes);
    assertSame(fields.get("OPT-300-Procedure-Buyer"), repository.getTargetIdentifierField("Buyer"));
  }

  @Test
  void repeatedRoleDefinitionsMustAgreeOnTheLocalReferenceField() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var hierarchy = read("business-entity-hierarchy.json");
    hierarchy.get("hierarchy").valueStream().filter(e -> "Buyer".equals(e.get("id").asString()))
        .findFirst().orElseThrow().asObject().remove("instanceIdentifier");
    final var properties = read("business-entity-properties.json");
    final var composition = read("business-entity-composition.json");
    for (final var file : List.of(properties, composition)) {
      final var list = file.get("properties").asArray();
      final var buyers = list.valueStream().filter(p -> "buyers".equals(p.get("name").asString()))
          .findFirst().orElseThrow();
      list.add(buyers.asObject().deepCopy().put("name", "otherBuyers"));
    }
    final var repository = SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromJson(SDK,
        hierarchy, properties, composition, fields, nodes);
    assertNull(repository.getBusinessEntities().get("Buyer").getInstanceIdentifier());
    assertSame(fields.get("OPT-300-Procedure-Buyer"), repository.getTargetIdentifierField("Buyer"));

    composition.get("properties").valueStream().filter(p -> "otherBuyers".equals(p.get("name").asString()))
        .findFirst().orElseThrow().get("properties").valueStream().filter(p -> "_self_".equals(p.get("name").asString()))
        .findFirst().orElseThrow().asObject().put("fieldId", "OPT-301-Tenderer-MainCont");
    final var failure = assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromJson(SDK,
            hierarchy, properties, composition, fields, nodes));
    assertTrue(failure.getMessage().contains("Conflicting target identifier fields for Buyer"), failure.getMessage());
  }

  @Test
  void preservesTheStoredIdentifierWhenTheTargetHasNoNode() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var mapper = new ObjectMapper();
    final var repository = SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromJson(SDK,
        mapper.readTree("""
            {"hierarchy":[{"id":"Notice"},{"id":"Section"}]}
            """),
        mapper.readTree("""
            {"properties":[{"entityId":"Notice","name":"section","dataType":"id-ref"},
                           {"entityId":"Notice","name":"_lookup_section_","entityType":"Section"},
                           {"entityId":"Notice","name":"code","dataType":"id-ref"}]}
            """),
        mapper.readTree("""
            {"id":"Notice","properties":[
              {"name":"section","type":"primitive","primitiveType":"id-ref","fieldId":"BT-13713-LotResult"},
              {"name":"_lookup_section_","type":"entity"},
              {"name":"code","type":"primitive","primitiveType":"id-ref"}]}
            """), fields, nodes);
    final var reference = (ReferencedEntity) repository.getNoticeProperty("section");
    final var declaration = (ReferencedEntity) repository.getNotice().getProperty("section");
    assertNull(declaration.getReferenceField());
    assertSame(declaration.getEntityType(), reference.getEntityType());
    assertSame(fields.get("BT-13713-LotResult"), reference.getReferenceField());
    assertNull(reference.getNode());
    assertNull(reference.getDeclaredEntityType());
    assertEquals("Section", reference.getEntityType().getId());
    final var code = (Primitive) repository.getNoticeProperty("code");
    assertEquals("id-ref", code.getDataType());
    assertNull(code.getField());
  }

  @Test
  void rejectsAPrimitiveLookupTarget() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var mapper = new ObjectMapper();
    final var failure = assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromJson(SDK,
            mapper.readTree("""
                {"hierarchy":[{"id":"Notice"}]}
                """),
            mapper.readTree("""
                {"properties":[{"entityId":"Notice","name":"section","dataType":"id-ref"},
                               {"entityId":"Notice","name":"_lookup_section_","dataType":"text"}]}
                """),
            mapper.readTree("""
                {"id":"Notice","properties":[]}
                """), fields, nodes));
    assertTrue(failure.getMessage().contains("Notice._lookup_section_"), failure.getMessage());
  }

  @Test
  void rejectsASupertypeReferenceToAnUnrelatedEntity() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var properties = read("business-entity-properties.json");
    properties.get("properties").valueStream()
        .filter(p -> "_lookup_self_".equals(p.get("name").asString())).findFirst().orElseThrow()
        .asObject().put("entityType", "Lot");
    final var failure = assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromJson(SDK,
            read("business-entity-hierarchy.json"), properties,
            read("business-entity-composition.json"), fields, nodes));
    assertTrue(failure.getMessage().contains("supertype of Buyer"), failure.getMessage());
    assertTrue(failure.getMessage().contains("Lot"), failure.getMessage());
  }

  @Test
  void resolvesTheSamePropertyToDifferentFieldsInDifferentPartsOfTheNotice() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var mapper = new ObjectMapper();
    final var repository = SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromJson(SDK,
        mapper.readTree("""
            {"hierarchy":[{"id":"Notice"},{"id":"Address"}]}
            """),
        mapper.readTree("""
            {"properties":[{"entityId":"Notice","name":"home","entityType":"Address"},
                           {"entityId":"Notice","name":"work","entityType":"Address"},
                           {"entityId":"Address","name":"street","dataType":"text"}]}
            """),
        mapper.readTree("""
            {"id":"Notice","properties":[
              {"name":"home","type":"entity","properties":[
                {"name":"street","type":"primitive","primitiveType":"text","fieldId":"%s"}]},
              {"name":"work","type":"entity","properties":[
                {"name":"street","type":"primitive","primitiveType":"text","fieldId":"%s"}]}]}
            """.formatted(STREET, "BT-500-Organization-Company")), fields, nodes);
    final var address = repository.getBusinessEntities().get("Address");
    final var home = (Primitive) repository.getNoticeProperty("home", "street");
    final var work = (Primitive) repository.getNoticeProperty("work", "street");
    assertNull(((Primitive) address.getProperty("street")).getField());
    assertNull(address.getProperty("street").getPath());
    assertSame(address, home.getDeclaringEntity());
    assertSame(address, work.getDeclaringEntity());
    assertSame(fields.get(STREET), home.getField());
    assertSame(fields.get("BT-500-Organization-Company"), work.getField());
    assertNull(repository.getNoticeProperty("home", "street", "unknown"));
    assertSame(home, repository.getPropertiesForField(STREET).getFirst());
    assertEquals(List.of(home), repository.getPropertiesForField(STREET));
    assertEquals(List.of(work), repository.getPropertiesForField("BT-500-Organization-Company"));
  }

  @Test
  void keepsNoticeDeclarationsSeparateFromTheirUsesInTheComposition() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var repository = SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromJson(SDK,
        read("business-entity-hierarchy.json"), read("business-entity-properties.json"),
        new ObjectMapper().readTree("""
            {"id":"Notice","properties":[
              {"name":"lots","type":"entity","nodeId":"ND-Lot"},
              {"name":"buyers","type":"entity","nodeId":"ND-ContractingParty"}]}
            """), fields, nodes);

    final var notice = repository.getNotice();
    final var declaration = (ContainedEntity) notice.getProperty("lots");
    final var lots = (ContainedEntity) repository.getNoticeProperty("lots");
    assertEquals(List.of("lots", "buyers"), List.copyOf(repository.getNoticeComposition().keySet()));
    assertSame(lots, repository.getNoticeComposition().get("lots"));
    assertThrows(UnsupportedOperationException.class, () -> repository.getNoticeComposition().clear());
    assertNull(declaration.getPath());
    assertNull(declaration.getNode());
    assertSame(notice, lots.getDeclaringEntity());
    assertSame(declaration.getEntityType(), lots.getEntityType());
    assertEquals(List.of("lots"), lots.getPath());
    assertSame(nodes.get("ND-Lot"), lots.getNode());
    assertEquals(List.of(lots), repository.getPropertiesForNode("ND-Lot"));
    assertSame(repository.getBusinessEntities().get("Organisation"),
        ((ContainedEntity) notice.getProperty("organisations")).getEntityType());
    assertNull(repository.getNoticeProperty("organisations"));
  }

  @Test
  void preservesAllDeclarationsWithAnEmptyNoticeComposition() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var repository = SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromJson(SDK,
        read("business-entity-hierarchy.json"), read("business-entity-properties.json"),
        new ObjectMapper().readTree("""
            {"id":"Notice","properties":[]}
            """), fields, nodes);
    final var buyers = (ContainedEntity) repository.getNotice().getProperty("buyers");
    assertTrue(repository.getNoticeComposition().isEmpty());
    assertSame(repository.getBusinessEntities().get("Buyer"), buyers.getEntityType());
    assertNull(buyers.getNode());
    assertNull(repository.getNoticeProperty("buyers"));
    assertTrue(repository.getPropertiesForNode("ND-ContractingParty").isEmpty());
  }

  @Test
  void rejectsAnUnknownCaptionFieldEvenWhenTheCompositionDoesNotUseIt() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    fields.remove("BT-500-Organization-Company");
    final var failure = assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromFolder(SDK, FOLDER, fields, nodes));
    assertTrue(failure.getMessage().contains("BT-500-Organization-Company referenced by Buyer"), failure.getMessage());
  }

  @Test
  void rejectsALookupDeclaredForANonReference() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var mapper = new ObjectMapper();
    final var failure = assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromJson(SDK,
            mapper.readTree("""
                {"hierarchy":[{"id":"Notice"},{"id":"Lot"}]}
                """),
            mapper.readTree("""
                {"properties":[{"entityId":"Notice","name":"title","dataType":"text"},
                               {"entityId":"Notice","name":"_lookup_title_","entityType":"Lot"}]}
                """),
            mapper.readTree("""
                {"id":"Notice","properties":[]}
                """), fields, nodes));
    assertTrue(failure.getMessage().contains("Notice._lookup_title_"), failure.getMessage());
    assertTrue(failure.getMessage().contains("id-ref"), failure.getMessage());
  }

  @Test
  void rejectsALookupWithoutItsReferenceInTheSameBranch() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var composition = new ObjectMapper().readTree("""
        {"id":"Notice","properties":[{"name":"buyers","type":"entity","properties":[
          {"name":"_lookup_self_","type":"entity"}]}]}
        """);
    final var failure = assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromJson(SDK,
            read("business-entity-hierarchy.json"), read("business-entity-properties.json"),
            composition, fields, nodes));
    assertTrue(failure.getMessage().contains("buyers._lookup_self_"), failure.getMessage());
    assertTrue(failure.getMessage().contains("buyers._self_"), failure.getMessage());
  }

  @Test
  void rejectsACompositionLookupForAStandaloneIdentifierReference() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var mapper = new ObjectMapper();
    final var failure = assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromJson(SDK,
            mapper.readTree("""
                {"hierarchy":[{"id":"Notice"}]}
                """),
            mapper.readTree("""
                {"properties":[{"entityId":"Notice","name":"section","dataType":"id-ref"}]}
                """),
            mapper.readTree("""
                {"id":"Notice","properties":[
                  {"name":"section","type":"primitive","primitiveType":"id-ref"},
                  {"name":"_lookup_section_","type":"entity","nodeId":"ND-Lot"}]}
                """), fields, nodes));
    assertTrue(failure.getMessage().contains("_lookup_section_"), failure.getMessage());
  }

  @Test
  void rejectsChildrenOnLookupElements() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var hierarchy = read("business-entity-hierarchy.json");
    final var properties = read("business-entity-properties.json");
    final var composition = read("business-entity-composition.json");
    final var lookup = composition.get("properties").valueStream()
        .filter(element -> "buyers".equals(element.get("name").asString())).findFirst().orElseThrow()
        .get("properties").valueStream()
        .filter(element -> "_lookup_self_".equals(element.get("name").asString())).findFirst().orElseThrow()
        .asObject();
    lookup.putArray("properties").addObject().put("name", "name").put("type", "primitive");
    final var failure = assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromJson(SDK, hierarchy, properties,
            composition, fields, nodes));
    assertTrue(failure.getMessage().contains("_lookup_self_.name"), failure.getMessage());
  }

  @Test
  void reportsMissingFilesAndUnsupportedVersions(@TempDir final Path empty) throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var missing = assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromFolder(SDK, empty, fields, nodes));
    assertTrue(missing.getMessage().contains("business-entity-hierarchy.json"), missing.getMessage());
    final var unsupported = assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromFolder(
            new SdkVersion("1.16"), empty, fields, nodes));
    assertTrue(unsupported.getMessage().contains("not supported"), unsupported.getMessage());
  }

  @Test
  void rejectsCompositionSuppliedAsPropertyDeclarations() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final JsonNode composition = read("business-entity-composition.json");
    final var failure = assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromJson(SDK,
            read("business-entity-hierarchy.json"), composition, composition, fields, nodes));
    assertTrue(failure.getMessage().contains("Missing entityId"), failure.getMessage());
  }

  @Test
  void rejectsAPropertyWithNoOwnerEvenAfterValidDeclarations() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var properties = new ObjectMapper().readTree("""
        {"properties":[{"entityId":"Notice","name":"title","dataType":"text"},
                       {"name":"town","dataType":"text"}]}
        """);
    final var failure = assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromJson(SDK,
            read("business-entity-hierarchy.json"), properties,
            read("business-entity-composition.json"), fields, nodes));
    assertTrue(failure.getMessage().contains("Missing entityId"), failure.getMessage());
    assertTrue(failure.getMessage().contains("town"), failure.getMessage());
  }

  @Test
  void rejectsCyclesInTheBusinessEntityHierarchy() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var mapper = new ObjectMapper();
    for (final String parent : List.of("Notice", "Child")) {
      final var hierarchy = mapper.readTree("""
          {"hierarchy": [{"id":"Notice","parentId":"%s"}, {"id":"Child","parentId":"Notice"}]}
          """.formatted(parent));
      final var failure = assertThrows(InstantiationException.class,
          () -> SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromJson(SDK, hierarchy,
              mapper.readTree("{\"properties\":[]}"), mapper.readTree("{\"id\":\"Notice\",\"properties\":[]}"),
              fields, nodes));
      assertTrue(failure.getMessage().contains("Cyclic business entity hierarchy"), failure.getMessage());
    }
  }

  @Test
  void distinguishesAnAbsentBindingFromAnUnknownIdentifier() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    fields.remove(STREET);
    final var failure = assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromFolder(SDK, FOLDER, fields, nodes));
    assertTrue(failure.getCause() instanceof IllegalArgumentException, failure::getMessage);
    assertTrue(failure.getMessage().contains("Unknown field " + STREET), failure.getMessage());
    assertTrue(failure.getMessage().contains("buyers.address.addressLine1"), failure.getMessage());
  }

  @Test
  void reportsThePropertyPathForAnUnknownNode() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var composition = new ObjectMapper().readTree("""
        {"id":"Notice","properties":[{"name":"buyers","type":"entity","properties":[
          {"name":"address","type":"entity","nodeId":"ND-Unknown"}]}]}
        """);
    final var failure = assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromJson(SDK,
            read("business-entity-hierarchy.json"), read("business-entity-properties.json"),
            composition, fields, nodes));
    assertTrue(failure.getCause() instanceof IllegalArgumentException, failure::getMessage);
    assertTrue(failure.getMessage().contains("Unknown node ND-Unknown"), failure.getMessage());
    assertTrue(failure.getMessage().contains("buyers.address"), failure.getMessage());
  }

  @Test
  void reportsMissingNoticeBeforeBuildingIndexes() throws Exception {
    final var nodes = SdkRepositoryFactory.getSdkNodeRepository(SDK, SDK_ROOT);
    final var fields = SdkRepositoryFactory.getSdkFieldRepository(SDK, SDK_ROOT, nodes);
    final var mapper = new ObjectMapper();
    final var failure = assertThrows(InstantiationException.class,
        () -> SdkRepositoryFactory.getSdkBusinessEntityRepositoryFromJson(SDK,
            mapper.readTree("{\"hierarchy\":[]}"), mapper.readTree("{\"properties\":[]}"),
            mapper.readTree("{\"id\":\"Notice\",\"properties\":[]}"), fields, nodes));
    assertTrue(failure.getMessage().contains("Missing Notice business entity"), failure.getMessage());
  }
}
