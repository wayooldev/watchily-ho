## Purpose

Lets Watchily clients open the installed streaming provider app on Android/TV when the user chooses Watch now, using Android-capable links from the availability API with a safe web fallback.

## ADDED Requirements

### Requirement: Sources expose Android watch links when available
Title sources returned by the Watchily API MUST include an Android-capable watch URL field when the upstream availability provider supplies one (e.g. Watchmode `android_url`), in addition to the existing web URL.

#### Scenario: Watchmode android link present
- **WHEN** title sources are fetched for a title and Watchmode provides `android_url` for a subscription source
- **THEN** the API response includes that value on the corresponding source (e.g. `androidUrl`) alongside the web URL

#### Scenario: Upstream has only web URL
- **WHEN** title sources are fetched and only a web URL exists for a source
- **THEN** the API still returns the web URL and MAY omit or null the Android-specific field

### Requirement: Watch now prefers native app intent
On Android TV, selecting Watch now for a provider MUST attempt to open the provider’s native app via the Android watch link / resolved intent when possible.

#### Scenario: Netflix installed
- **WHEN** the user selects Watch now for Netflix and an Android link or resolvable intent exists and Netflix is installed
- **THEN** the Netflix app opens to the title (or provider deep link) rather than only a generic browser page

### Requirement: Fallback to browser or web URL
If no Android link exists, no app handles the intent, or launch fails, the client MUST fall back to opening the web watch URL in a browser or TV web view path appropriate to the device.

#### Scenario: App not installed
- **WHEN** the user selects Watch now and the provider app is not installed
- **THEN** the client opens the web URL fallback instead of failing silently

### Requirement: Region routing unchanged
Availability for regions such as MX MUST continue to use the same Watchily API region/availability routing (including Streaming Availability where configured); enriching Android links MUST NOT bypass that routing.

#### Scenario: MX sources
- **WHEN** sources are requested with region MX
- **THEN** sources follow the existing MX/SA routing rules and still may include Android links when the chosen upstream provides them
