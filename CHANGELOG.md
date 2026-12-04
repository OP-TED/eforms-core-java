# Changes since 2.0.0-alpha.1

These changes are on the `develop` branch and will be part of the next pre-release.

## What you need to change

- **`SdkRepositoryFactory` takes the SDK version and the root SDK folder**: `getSdkNodeRepository`, `getSdkFieldRepository` and `getSdkDataTypeRepository` now take an `SdkVersion` and the root SDK folder, like `SdkResourceLoader`. If you passed the version as text and the folder of one SDK version, pass `new SdkVersion(...)` and the root SDK folder instead.
- Every method of `SdkRepositoryFactory` throws `InstantiationException` when it cannot create the repository: a missing folder or file, or an SDK version this library does not support. Its message gives the reason; when another error is the reason, for example the error of the file system, it is kept as the cause. `getSdkDataTypeRepository` now declares it too. The data types of SDK 1 come from this library and need nothing from the folder, so they are always returned. The code lists read each code list file only when it is first asked for, so a code list file that is missing or cannot be read is not reported when the repository is created.
- `SdkComponentFactory.getComponentImpl` and the methods of `SdkEntityFactory` now have forms that take an `SdkVersion`. The forms that take the SDK version as text are deprecated.
- The public constructors of `SdkNodeRepository`, `SdkFieldRepository`, `SdkDataTypeRepository`, `SdkCodelistRepository` and `SdkNoticeTypeRepository`, and `SdkDataTypeRepository.createDefault()`, are removed. Obtain these repositories from `SdkRepositoryFactory`, which reads SDK 2 only from `fields/fwd`. An application that has the content of the SDK files but no SDK folder gets them from that content (see below). Instead of `createDefault()`, call `getSdkDataTypeRepositoryFromJson(sdkVersion, null)` for SDK 1, which gives the list built into this library, or give the content of `fields/fwd/data-types.json` for SDK 2.
- The public constructors of `SdkNodeRepositoryV1`, `SdkNodeRepositoryV2`, `SdkFieldRepositoryV1` and `SdkFieldRepositoryV2` now take an `SdkVersion` instead of text. Use `SdkRepositoryFactory` instead of these constructors.
- If you extend `MapFromJson`: its protected `sdkVersion` field and its constructors now use an `SdkVersion` instead of text.
- `SdkVersion` is now final.
- `SdkFieldV2`, the field of SDK 2, reads only the SDK 2 format (the JSON format of `fields/fwd/fields.json`). It no longer reads the SDK 1 format (the JSON format of `fields/fields.json`): if you build SDK 2 fields from JSON yourself, write it in the SDK 2 format. Its constructor that took the `codeList` and `repeatable` objects of the SDK 1 format is removed. Jackson now creates an `SdkFieldV2` with `SdkFieldV2(JsonNode)`, so it reads a field exactly as this library does.
- **Jackson 3**: the library now uses Jackson 3 (`tools.jackson`) instead of Jackson 2. The public methods and constructors that take a `JsonNode`, such as `SdkEntityFactory.getSdkField`, `SdkEntityFactory.getSdkNode` and the `JsonNode` constructors of the SDK entities, now take a `tools.jackson.databind.JsonNode`. If you build that JSON yourself, build it with Jackson 3. Jackson 3 can be used side by side with Jackson 2. If you keep Jackson 2, make sure your build resolves the shared `com.fasterxml.jackson.core:jackson-annotations` dependency to 2.23 or later, which Jackson 3 needs. If you extend an SDK entity or repository, update the `JsonNode` and `ArrayNode` parameters of your overrides, such as `MapFromJson.populateMap(JsonNode)` and `SdkFieldRepository.addFields(ArrayNode, …)`, to the Jackson 3 types and recompile.
- `XPathProcessor.join(String, String)`, deprecated since 1.9.0, is removed. Use `join(String, String, Simplification)` and say which simplification you want; `Simplification.PRESERVE_PREDICATES` gives the same result.
- `XPathStep.isSimilarTo(XPathStep)`, deprecated since 1.3.0, is removed. Use `isSameAsOrNarrowerThan(XPathStep)`, which gives the same result.

## Improvements

- `SdkRepositoryFactory` also gives the repositories of an SDK from the folder of that SDK, wherever it is and whatever its name: `getSdkNodeRepositoryFromFolder`, `getSdkFieldRepositoryFromFolder`, `getSdkDataTypeRepositoryFromFolder`, `getSdkCodelistRepositoryFromFolder` and `getSdkNoticeTypeRepositoryFromFolder`.
- `SdkResourceLoader.getSdkFolder` gives the folder of an SDK version under the root SDK folder.
- `SdkRepositoryFactory` also gives the code lists and the notice types of an SDK (`getSdkCodelistRepository`, `getSdkNoticeTypeRepository`).
- `SdkRepositoryFactory` also gives the nodes, the fields, the data types and the notice subtypes of an SDK from the content of its files, for an application that receives that content instead of an SDK folder: `getSdkNodeRepositoryFromJson` from `fields/fields.json` (SDK 1) or `fields/fwd/nodes.json` (SDK 2), `getSdkFieldRepositoryFromJson` from `fields/fields.json` (SDK 1) or `fields/fwd/fields.json` (SDK 2), `getSdkDataTypeRepositoryFromJson` from `fields/fwd/data-types.json` (SDK 2; SDK 1 always has the list built into this library, so its content may be null), and `getSdkNoticeTypeRepositoryFromJson` from `notice-types/notice-types.json`. The repositories are the same as those read from a folder: the fields are linked to their parent nodes, to their attributes and, in SDK 2, to the fields that hold their disclosure data. Content that is not that of the expected file is refused with an `InstantiationException` that says so. For this, `SdkNodeRepositoryV1/V2`, `SdkFieldRepositoryV1/V2` and `SdkDataTypeRepositoryV2` have public constructors that take the content as a `JsonNode`, `SdkDataTypeRepositoryV1` has one that takes only the SDK version, and `MapFromJson` has a protected constructor `(SdkVersion, JsonNode, Object...)`.
- When an SDK cannot be loaded, for example because a file is missing, the error now names the reason.
- The data types of SDK 2 come from its `fields/fwd/data-types.json`. SDK 1 has no such file, so its data types still come from this library.
- `SdkVersion` is serialisable.
- For classes that extend this library: `SdkComponentType.DATA_TYPE_REPOSITORY` and the classes `SdkDataTypeRepositoryV1` and `SdkDataTypeRepositoryV2` give the data types of each major version; `SdkDataTypeRepository` has a protected constructor that takes the content of a data-types file, and protected `readResource()` and `readSdkFile(Path)` that read it; `SdkComponentFactory` has a protected `isSupported(SdkVersion, SdkComponentType)`.

## Corrections

- `SdkDownloader` no longer unpacks an SDK again at every call when the `VERSION` file of its package is wrong. Some published SDK packages, such as 1.16.0 and 2.0.0-alpha.6, contain `${project.version}` in that file instead of their version. The library now writes the version it unpacked into the file, so a folder that holds such an SDK is unpacked once more and then reused. A snapshot is still unpacked again at every call, so that you always get its latest build.

# eForms Core Library 2.0.0-alpha.1 Release Notes

The eForms Core Library is a collection of utilities used by the EFX Toolkit for Java Developers and other eForms applications.

## In this release

This is the first pre-release of version 2.0.0. It contains all the changes of version 1.10.0, together with the following changes.

Version 1.10.0 is the final release of the 1.x line, which will not receive further updates. Although version 2.0.0 is still in pre-release, it is the version that the EFX Toolkit and our production deployments use. The final release of version 2.0.0 will be published together with the final release of the eForms SDK 2.0.0.

The library now requires Java 21 or later.

The alias of fields and nodes has been removed, as EFX 2 no longer uses aliases. `SdkFieldV2` and `SdkNodeV2` no longer provide `getAlias()`, and their constructors no longer take an alias parameter. Applications that call these constructors or this method must be adapted. JSON that is deserialised directly into these classes must no longer contain an `alias` property, as it is now rejected.

## Download

You can download the latest eForms Core library from Maven Central.

[![Maven Central](https://img.shields.io/maven-central/v/eu.europa.ted.eforms/eforms-core-java?label=Download%20&style=flat-square)](https://central.sonatype.com/artifact/eu.europa.ted.eforms/eforms-core-java)
