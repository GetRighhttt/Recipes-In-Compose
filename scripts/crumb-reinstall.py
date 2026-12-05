#!/usr/bin/env python3
"""Build and cleanly reinstall Crumbtrail on physical Android and iOS devices."""

import argparse
import json
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile

PROJECT = Path("/Users/stefanbayne/StudioProjects/RecipeCompose")
ANDROID_PACKAGE = "com.example.recipe_app_compose"
IOS_BUNDLE = "com.getrighhttt.recipecompose"


def run(arguments, capture=False):
    return subprocess.run(
        [str(argument) for argument in arguments],
        cwd=PROJECT,
        check=True,
        text=True,
        stdout=subprocess.PIPE if capture else None,
    ).stdout


def device_json(arguments):
    with tempfile.TemporaryDirectory(prefix="crumb-device-") as folder:
        output = Path(folder) / "result.json"
        run(["xcrun", "devicectl", *arguments, "--json-output", output], capture=True)
        return json.loads(output.read_text())["result"]


def select_android(adb, requested):
    lines = run([adb, "devices", "-l"], capture=True).splitlines()[1:]
    devices = [
        line.split()[0]
        for line in lines
        if len(line.split()) > 1
        and line.split()[1] == "device"
        and not line.startswith("emulator-")
    ]
    return choose_device(devices, requested, "--android-device", "Android")


def select_ios(requested):
    devices = device_json(["list", "devices"])["devices"]
    candidates = []
    for device in devices:
        hardware = device.get("properties", {}).get("hardware", device.get("hardwareProperties", {}))
        if hardware.get("reality") == "physical" and hardware.get("platform") == "iOS":
            candidates.append(hardware.get("udid", device["identifier"]))
    return choose_device(candidates, requested, "--ios-device", "iOS")


def choose_device(devices, requested, option, platform):
    if requested:
        if requested not in devices:
            raise RuntimeError(f"{requested} isn't an available physical {platform} device.")
        return requested
    if len(devices) != 1:
        available = ", ".join(devices) or "none"
        raise RuntimeError(f"Specify {option} SERIAL. Physical {platform} devices found: {available}")
    return devices[0]


def prepare_android(args, build_folder):
    adb = shutil.which("adb")
    if not adb:
        adb = str(Path.home() / "Library/Android/sdk/platform-tools/adb")
    if not Path(adb).is_file():
        raise RuntimeError("adb wasn't found. Add Android SDK platform-tools to PATH.")
    device = select_android(adb, args.android_device)
    run([PROJECT / "gradlew", ":app:assembleDebug", "--max-workers=2"])
    apk = build_folder / "crumbtrail.apk"
    shutil.copy2(PROJECT / "app/build/outputs/apk/debug/app-debug.apk", apk)
    return adb, device, apk


def prepare_ios(args):
    device = select_ios(args.ios_device)
    run([
        "xcodebuild", "-project", PROJECT / "iosApp/iosApp.xcodeproj",
        "-scheme", "iosApp", "-configuration", "Debug",
        "-destination", f"id={device}", "-derivedDataPath", args.ios_build_dir,
        "-allowProvisioningUpdates", "-jobs", "2", "build",
    ])
    app = args.ios_build_dir / "Build/Products/Debug-iphoneos/iosApp.app"
    if not app.is_dir():
        raise RuntimeError(f"Built iOS app wasn't found at {app}")
    apps = device_json(["device", "info", "apps", "--device", device])["apps"]
    installed = any(app.get("bundleIdentifier") == IOS_BUNDLE for app in apps)
    return device, app, installed


def reinstall_android(prepared):
    adb, device, apk = prepared
    command = [adb, "-s", device]
    installed = run([*command, "shell", "pm", "path", ANDROID_PACKAGE], capture=True)
    if "package:" in installed:
        run([*command, "uninstall", ANDROID_PACKAGE])
    run([*command, "install", apk])
    run([*command, "shell", "am", "start", "-n", f"{ANDROID_PACKAGE}/.SplashScreenActivity"])
    print("Android is ready. Onboarding starts on launch.", flush=True)


def reinstall_ios(prepared):
    device, app, installed = prepared
    if installed:
        run(["xcrun", "devicectl", "device", "uninstall", "app", "--device", device, IOS_BUNDLE])
    run(["xcrun", "devicectl", "device", "install", "app", "--device", device, app])
    run(["xcrun", "devicectl", "device", "process", "launch", "--device", device, IOS_BUNDLE])
    print("iPhone is ready. Onboarding starts on launch.", flush=True)


def main():
    global PROJECT
    parser = argparse.ArgumentParser(
        description="Build, delete, reinstall, and open Crumbtrail for fresh onboarding. "
        "Deletes the selected app's saved dishes, stamps, and preferences.",
        epilog="Examples: crumb-reinstall android | crumb-reinstall ios | crumb-reinstall both\n"
        "Unlock your phones first. 'mac' is an alias for the iPhone build from this Mac.",
        formatter_class=argparse.RawDescriptionHelpFormatter,
    )
    parser.add_argument("platform", choices=["android", "ios", "mac", "both"])
    parser.add_argument("--android-device", help="adb device serial when multiple phones are connected")
    parser.add_argument("--ios-device", help="physical iPhone UDID when multiple phones are paired")
    parser.add_argument("--project", type=Path, default=PROJECT, help="RecipeCompose checkout")
    parser.add_argument(
        "--ios-build-dir", type=Path,
        default=Path.home() / "Library/Caches/Crumbtrail/Reinstall",
        help="persistent Xcode build cache",
    )
    args = parser.parse_args()
    PROJECT = args.project.expanduser().resolve()
    args.ios_build_dir = args.ios_build_dir.expanduser().resolve()
    if not (PROJECT / "gradlew").is_file():
        parser.error(f"No RecipeCompose checkout at {PROJECT}")
    print("Clean reinstall will delete Crumbtrail data on the selected devices.", flush=True)
    with tempfile.TemporaryDirectory(prefix="crumb-reinstall-") as folder:
        android = prepare_android(args, Path(folder)) if args.platform in ("android", "both") else None
        ios = prepare_ios(args) if args.platform in ("ios", "mac", "both") else None
        # Finish all requested builds before removing either installed app.
        if android:
            reinstall_android(android)
        if ios:
            reinstall_ios(ios)


if __name__ == "__main__":
    try:
        main()
    except (RuntimeError, subprocess.CalledProcessError, OSError, KeyError) as error:
        print(f"Clean reinstall stopped: {error}", file=sys.stderr)
        sys.exit(1)
    except KeyboardInterrupt:
        print("\nClean reinstall interrupted.", file=sys.stderr)
        sys.exit(130)
