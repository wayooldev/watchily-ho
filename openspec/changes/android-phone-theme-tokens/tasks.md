## 1. Theme package

- [x] 1.1 Finish `ui/theme/` (`Color.kt`, `Type.kt`, `Shape.kt`, `Spacing.kt`, `Theme.kt` with `dynamicColor = false` default) and remove/replace `BingelyTheme.kt`; verify package compiles conceptually (imports resolve).
- [x] 1.2 Wire `MainActivity` to `WatchilyTheme` and verify app entry uses brand schemes.

## 2. Tokenize UI

- [x] 2.1 Replace `BingelyColors` / hardcoded colors, shapes, and spacing in components (`BingelyTopBar`, posters, chips, platform strip, actions) with theme tokens; verify no `Color(0x` outside `ui/theme/`.
- [x] 2.2 Replace hardcodes in screens (Welcome, Library, Search, Title, Lists, List detail, Settings, Pair) the same way; verify rg finds zero `Color(0x` / literal theme spacing outside theme.

## 3. Insets and previews

- [x] 3.1 Apply safe drawing / Scaffold insets for edge-to-edge; verify content clears status/nav bars.
- [x] 3.2 Add light + dark `@Preview` for each primary screen; verify previews compile.

## 4. Verification

- [x] 4.1 Run `.\gradlew.bat :app:assembleDebug`, `lintDebug`, `testDebugUnitTest` and fix until green.
