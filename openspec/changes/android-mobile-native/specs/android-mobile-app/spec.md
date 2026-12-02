## Purpose

Native Android phone application that delivers Watchily’s authenticated product experience with mobile-appropriate navigation, consuming the same Watchily HTTP APIs as the web app.

## ADDED Requirements

### Requirement: Signed-out welcome then authentication entry
The phone app MUST show a compact branded welcome when the user is signed out, with clear actions to sign in or sign up. It MUST NOT require browsing library content while signed out.

#### Scenario: Cold start signed out
- **WHEN** the user opens the app without an active session
- **THEN** the app shows a welcome surface with Watchily branding and entry points to sign in and sign up

#### Scenario: Signed-in cold start
- **WHEN** the user opens the app with a valid session
- **THEN** the app opens the library home without requiring the welcome screen

### Requirement: Library as authenticated home
After sign-in, the app MUST use the user’s library as the primary home experience, consistent with the web app’s post-login destination.

#### Scenario: Post-login destination
- **WHEN** the user successfully signs in
- **THEN** the app navigates to the library home

### Requirement: Primary navigation destinations
The app MUST provide navigation to Library, Search, Lists, and Settings as first-class destinations, plus stack navigation to title detail and list detail.

#### Scenario: Bottom navigation destinations
- **WHEN** the user is signed in on the phone shell
- **THEN** they can reach Library, Search, Lists, and Settings from primary navigation

#### Scenario: Title detail
- **WHEN** the user selects a title from library, search, or a list
- **THEN** the app opens a title detail surface backed by Watchily title APIs

### Requirement: Lists parity
The app MUST allow the signed-in user to view lists, open a list’s items, create a list, and add or remove titles on lists via Watchily list APIs.

#### Scenario: View and open lists
- **WHEN** the signed-in user opens Lists
- **THEN** the app shows their lists and can open a list to show its items

#### Scenario: Mutate list membership
- **WHEN** the signed-in user adds or removes a title on a list
- **THEN** the change is persisted through the Watchily lists API and reflected in the UI

### Requirement: Search and discovery
The app MUST allow searching titles and viewing popular/discovery content equivalent to the web search/popular surfaces the product exposes to signed-in users.

#### Scenario: Search query
- **WHEN** the signed-in user submits a search query
- **THEN** the app shows matching titles from the Watchily search API

### Requirement: Settings parity
The app MUST allow the user to manage profile-related settings available on web for phone users, including country and streaming provider selection, plus access to account session controls.

#### Scenario: Update providers
- **WHEN** the signed-in user updates selected streaming providers in Settings
- **THEN** the selection is saved via Watchily profile provider APIs

### Requirement: Watch now opens provider when possible
From title availability/sources, the app MUST attempt to open the native provider experience when a viable Android deep link or intent is available, and MUST fall back to opening the web URL in a browser when not.

#### Scenario: Native provider available
- **WHEN** the user chooses Watch now and an Android deep link or installable provider intent is available
- **THEN** the app launches that provider experience

#### Scenario: Fallback to browser
- **WHEN** the user chooses Watch now and no viable native deep link exists
- **THEN** the app opens the HTTPS source URL in a browser

### Requirement: No direct database access
The phone app MUST obtain all user and catalog data through Watchily HTTP APIs and MUST NOT embed database credentials or query Neon/Postgres directly.

#### Scenario: Data access path
- **WHEN** the app loads personalized library or profile data
- **THEN** the request goes to Watchily `/api/*` endpoints only
