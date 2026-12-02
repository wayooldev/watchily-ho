## Purpose

Defines Settings parity (locale, country, providers, profile) and real Android push registration/delivery for the Watchily phone app, with additive backend contracts.

## ADDED Requirements

### Requirement: Settings persist profile preferences
A signed-in user MUST be able to set language, country, display name, and streaming providers and persist them through the same Watchily API contracts the PWA uses.

#### Scenario: Save providers
- **WHEN** the user selects providers and saves
- **THEN** subsequent loads MUST reflect the saved selection

### Requirement: Push registration is additive and real
The system MUST support registering an Android device push token (FCM) via an additive API and delivering a test notification while the app is in background, without breaking older clients that only use the local stub.

#### Scenario: Test push in background
- **WHEN** a registered device has a valid FCM token and the server sends a test push
- **THEN** the device MUST receive a notification with the app in background
