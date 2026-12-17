# Changes since 2.0.0-alpha.2

These changes are on the `develop` branch and will be part of the next pre-release.

## Improvements

- **Date and time fields are paired**: a field reads `dateFieldId` and `timeFieldId` from the fields file, for SDK 1 and SDK 2. `SdkField.getDateFieldId()` gives the date field that the SDK pairs a time field with, and `getTimeFieldId()` the time field paired with a date field, or null. `getDateField()` and `getTimeField()` give the field itself, linked when the repository is built, or null when the SDK does not have it. The EFX Toolkit uses the pair to join a date with its time.

# eForms Core Library 2.0.0-alpha.2 Release Notes

The eForms Core Library is a collection of utilities used by the EFX Toolkit for Java Developers and other eForms applications.

## In this release

This is the second pre-release of version 2.0.0. It reads SDK 2 from its `fields/fwd` folder, moves to Jackson 3, and changes how applications obtain the SDK repositories. Most applications must adapt their code, as described below.

### What you need to change

The SDK repositories are now obtained only through `SdkRepositoryFactory`. The public constructors of `SdkNodeRepository`, `SdkFieldRepository`, `SdkDataTypeRepository`, `SdkCodelistRepository` and `SdkNoticeTypeRepository`, and `SdkDataTypeRepository.createDefault()`, are removed. The methods of the factory take an `SdkVersion` and the root SDK folder, as `SdkResourceLoader` does, instead of the version as text and the folder of one SDK version. When a repository cannot be created, for example because a file is missing, they throw an `InstantiationException` that gives the reason.

For SDK 2, the nodes, the fields and the data types are read from the `fields/fwd` folder. `SdkFieldV2` reads only this format, so JSON that you build yourself for an SDK 2 field must follow `fields/fwd/fields.json`.

The library now uses Jackson 3 (`tools.jackson`) instead of Jackson 2. The constructors and methods that take a `JsonNode` now take a `tools.jackson.databind.JsonNode`. Jackson 2 and Jackson 3 can be used side by side. If your application keeps Jackson 2, make sure that its build resolves `com.fasterxml.jackson.core:jackson-annotations` to version 2.23 or later, which Jackson 3 needs.

The forms of `SdkComponentFactory.getComponentImpl` and of `SdkEntityFactory` that take the SDK version as text are deprecated; use the forms that take an `SdkVersion`. Two methods deprecated long ago are removed: `XPathProcessor.join(String, String)` and `XPathStep.isSimilarTo(XPathStep)`. `SdkVersion` is now final.

### What is new

`SdkRepositoryFactory` can also read the repositories of an SDK from the folder of that SDK, wherever it is, with the `…FromFolder` methods. It can also build them from the content of the SDK files, with the `…FromJson` methods, for an application that receives this content instead of an SDK folder. It now also gives the code lists and the notice types.

### Corrections

`SdkDownloader` no longer unpacks an SDK again at every call when the `VERSION` file of the package is wrong, as in SDK 1.16.0 and 2.0.0-alpha.6.

## Download

You can download the latest eForms Core library from Maven Central.

[![Maven Central](https://img.shields.io/maven-central/v/eu.europa.ted.eforms/eforms-core-java?label=Download%20&style=flat-square)](https://central.sonatype.com/artifact/eu.europa.ted.eforms/eforms-core-java)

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
