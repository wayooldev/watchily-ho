import { describe, expect, test } from "vitest";
import {
  installHintKind,
  isIosInstallSurface,
  isMobileInstallSurface,
  isTvInstallEnvironment,
  shouldShowInstallPrompt,
} from "./install-prompt-logic";

const androidUa =
  "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36";
const iphoneUa =
  "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Mobile/15E148 Safari/604.1";
const desktopUa =
  "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

describe("install prompt visibility", () => {
  test("shows on mobile even before the native install event", () => {
    expect(
      shouldShowInstallPrompt({
        standalone: false,
        tv: false,
        dismissed: false,
        mobile: true,
        canNativePrompt: false,
      }),
    ).toBe(true);
  });

  test("hides on desktop until the browser offers install", () => {
    expect(
      shouldShowInstallPrompt({
        standalone: false,
        tv: false,
        dismissed: false,
        mobile: false,
        canNativePrompt: false,
      }),
    ).toBe(false);
    expect(
      shouldShowInstallPrompt({
        standalone: false,
        tv: false,
        dismissed: false,
        mobile: false,
        canNativePrompt: true,
      }),
    ).toBe(true);
  });

  test("hides when already installed, dismissed, or on TV", () => {
    expect(
      shouldShowInstallPrompt({
        standalone: true,
        tv: false,
        dismissed: false,
        mobile: true,
        canNativePrompt: true,
      }),
    ).toBe(false);
    expect(
      shouldShowInstallPrompt({
        standalone: false,
        tv: false,
        dismissed: true,
        mobile: true,
        canNativePrompt: true,
      }),
    ).toBe(false);
    expect(
      shouldShowInstallPrompt({
        standalone: false,
        tv: true,
        dismissed: false,
        mobile: true,
        canNativePrompt: true,
      }),
    ).toBe(false);
  });
});

describe("install prompt surfaces", () => {
  test("detects Android and iPhone as mobile", () => {
    expect(
      isMobileInstallSurface({
        userAgent: androidUa,
        viewportWidth: 390,
        tv: false,
      }),
    ).toBe(true);
    expect(
      isMobileInstallSurface({
        userAgent: iphoneUa,
        viewportWidth: 390,
        tv: false,
      }),
    ).toBe(true);
    expect(
      isMobileInstallSurface({
        userAgent: desktopUa,
        viewportWidth: 1280,
        tv: false,
      }),
    ).toBe(false);
  });

  test("keeps TV out of the install banner", () => {
    expect(
      isTvInstallEnvironment({
        userAgent: "Mozilla/5.0 (Web0S; Linux/SmartTV)",
        pathname: "/",
        deviceParam: null,
      }),
    ).toBe(true);
    expect(
      isMobileInstallSurface({
        userAgent: androidUa,
        viewportWidth: 390,
        tv: true,
      }),
    ).toBe(false);
  });

  test("uses platform hints when the native prompt is unavailable", () => {
    expect(isIosInstallSurface({ userAgent: iphoneUa })).toBe(true);
    expect(
      installHintKind({ userAgent: iphoneUa, canNativePrompt: false }),
    ).toBe("ios");
    expect(
      installHintKind({ userAgent: androidUa, canNativePrompt: false }),
    ).toBe("android-manual");
    expect(
      installHintKind({ userAgent: androidUa, canNativePrompt: true }),
    ).toBe("native");
  });
});
