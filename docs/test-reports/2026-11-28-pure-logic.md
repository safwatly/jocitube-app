# Pure-logic unit tests — 28 Nov 2026

Ran on the box from `feat/sd-manager` (727077e), which already contains steps 1–4. No Android SDK and no Gradle app build.

## Toolchain

- Temurin JDK 17.0.21.1+2
- kotlinc 1.9.25
- JUnit 4.13.2 + Hamcrest 1.3 + Kotlin stdlib (from the kotlinc distribution)

Sources were compiled with kotlinc; tests were run with `org.junit.runner.JUnitCore`.

## Result

**29 tests run, 29 passed, 0 failed, 0 fixed.**

A first JUnit launch reported 29 failures because `kotlin-stdlib` was missing from the `java` classpath. That was a harness mistake, not an app bug. After adding the stdlib jar, the same 29 tests passed in 0.035s.

### PlaylistPrefixingTest — 11 passed

- `noneLeavesBasenamesUnchanged`
- `twoDigitPrefixesUseDashAndPadToTwo`
- `threeDigitPrefixesPadToThree`
- `renumberAfterReorderUsesNewOrder`
- `renumberStripsPreviousPrefixesSoTheyDoNotStack`
- `stripExistingPrefixAcceptsDashUnderscoreAndSpaceSchemes`
- `exportFileNameUsesBasenameOnly`
- `twoDigitModeDoesNotForceThreeDigitsAtOneHundred`
- `threeDigitModePadsTheHundredthTrack`
- `emptyListStaysEmpty`
- `fromIdMapsAndFallsBackToNone`

### LowEndPlayerCheckTest — 18 passed

Includes the MP3 header parser (`Mp3FileHeader`), which is also pure Kotlin (`java.text.Normalizer` only).

- `cleanMp3HasNoFlags`
- `flagsNonMp3`
- `flagsVbr`
- `flagsBitrateOutside128to192`
- `unknownBitrateIsNotFlagged`
- `flagsSampleRateOtherThan44100`
- `flagsId3OtherThanV23WhenKnown`
- `flagsNamesLongerThan64Characters`
- `flagsArabicAndSuggestsLatin`
- `flagsNonAsciiAndSuggestsLatin`
- `flagsFolderFileCountWhenOverTheLimit`
- `inspectUsesExtensionAndHeader`
- `parserReadsId3v23AndCbr128At44100`
- `parserReadsId3v24AndVbrXing`
- `parserFlags48000HzFromHeader`
- `parserReadsId3v1FromTail`
- `parserReturnsNullForEmptyOrUnknownBytes`
- `inspectPlusCheckFromHeaderBytes`

## Skipped

- **JociTubeLookTest** (5 tests: default Ember, canonical ids, trim/case, aliases, Ember fallback). The test methods themselves are JUnit-only, but `JociTubeLook.kt` imports Compose `Color` / `ColorScheme` (`darkColorScheme`, `lightColorScheme`). It cannot be compiled on this plain JVM harness without Android/Compose libraries, so the class was skipped.
- **ExampleUnitTest** and **ExampleInstrumentedTest** were out of scope. The instrumented test needs Android.

## Fixes

None. No product code or test was changed.

## Next suggested step

Extract the look-id mapping (`fromPersistedId` and aliases) from `JociTubeLook` into a small Android-free Kotlin file so those five tests can run on the same JVM harness, still before any app build.

## Addendum — look-id mapping on the JVM harness

Same day, later run on `feat/sd-manager`. The look ids, aliases, and `fromPersistedId` mapping were moved to Android-free `JociTubeLookId.kt` in the same package. `JociTubeLook.kt` still holds the Compose color schemes and delegates mapping to `JociTubeLookId`. `JociTubeLookTest` now calls `JociTubeLookId`. Mapping behaviour is unchanged.

**34 tests run, 34 passed, 0 failed, 0 product-logic fixes.**

- PlaylistPrefixingTest — 11 passed
- LowEndPlayerCheckTest — 18 passed
- JociTubeLookTest — 5 passed (`defaultLookIsEmber`, `fromPersistedIdMapsCanonicalIds`, `fromPersistedIdIsCaseInsensitiveAndTrims`, `fromPersistedIdMapsDocumentedAliases`, `fromPersistedIdFallsBackToEmber`)

The Compose `JociTubeLook` color-scheme methods and their call sites were not compiled on this harness.
