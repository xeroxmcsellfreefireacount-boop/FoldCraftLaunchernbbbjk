# XEROX Engine integration plan

## Phase A — Android shell (current starter)
Native launcher, SAF file selection, game metadata, per-title configuration and JNI boundary.

## Phase B — Runtime source audit
Obtain and audit the Android app source and the `gladio` / `vortek` source trees that are referenced as submodules by the uploaded repository. Map the original app's:
- container model and filesystem layout;
- Wine prefix creation and lifecycle;
- Box64/Box86 process launch and environment variables;
- graphics driver installation and selection;
- audio and input plumbing;
- component archive extraction/version management.

## Phase C — Embed runtime, not a second app
Port runtime services into XEROX's application process or isolated native service. Reuse compatible upstream components with license notices. Keep XEROX as the only launcher/UI. Do not start an external Winlator activity.

## Phase D — GPU and compatibility matrix
Test at least Mali-G52 (Helio G85) and Mali-G57 (Helio G99) separately, recording Android version, Vulkan version/extensions, driver path, RAM, game version, renderer, logs and outcome. Never force Turnip on Mali.

## Phase E — game launch lifecycle
Persist a document URI, stage the selected EXE and required sibling files into an app-controlled game prefix when needed, configure the environment, start the runtime, stream logs, handle exit/crash and restore XEROX UI.

## Current hard blocker
The uploaded archive's `.gitmodules` declares `app`, `gladio`, and `vortek` as submodules, but their folders are empty in this ZIP. The runtime payload archives are not a substitute for the Android app and native integration source. No truthful implementation can yet launch Windows EXEs from this archive alone.
