## Purpose

Defines how the Android phone app is packaged for sideload testing and prepared for Google Play distribution without treating Expo/EAS as the release path.

## ADDED Requirements

### Requirement: Distinct application id
The phone app MUST use application id `com.watchily.android` and MUST NOT reuse the legacy Expo application id `com.watchily.mobile`.

#### Scenario: Package identity
- **WHEN** a release or debug package is built
- **THEN** its application id is `com.watchily.android`

### Requirement: Sideloadable release artifact
The project MUST be able to produce a signed release APK (or installable artifact) suitable for sideload QA outside of Play.

#### Scenario: Release build for QA
- **WHEN** a maintainer runs the documented release build
- **THEN** an installable release artifact is produced for sideload installation on a test device

### Requirement: Signing secrets outside version control
Release signing keystores and passwords MUST NOT be committed to the git repository.

#### Scenario: Repo hygiene
- **WHEN** the repository is inspected for signing materials
- **THEN** keystore binaries and plaintext signing passwords are absent from tracked files

### Requirement: Play readiness checklist
The change MUST document Play Console prerequisites for Internal testing (package name, signing, privacy/Data safety pointers) so production listing work can follow without rediscovering basics.

#### Scenario: Maintainer can start Internal testing
- **WHEN** a maintainer follows the distribution documentation produced by this change
- **THEN** they have the package identity, build command, and checklist needed to upload to Play Internal testing

### Requirement: Expo client removed
The legacy Expo app under `apps/mobile` MUST be removed from the repository as part of this change, and project docs MUST NOT present Expo or EAS as the official mobile client path.

#### Scenario: No Expo app tree
- **WHEN** this change is completed
- **THEN** `apps/mobile` is gone and docs/rules point to `apps/android` / native clients only
