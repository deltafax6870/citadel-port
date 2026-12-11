# Citadel for Minecraft 26.1.2

Unofficial runtime migration targeting Minecraft **26.1.2**, **NeoForge 26.1.2.122**, and **Java 25**. Original creator: [AlexModGuy and contributors](https://github.com/AlexModGuy/Citadel). Upstream copyright and license terms remain applicable; see [LICENSES/UPSTREAM.md](LICENSES/UPSTREAM.md).

The complete production source compiles and packages. Dedicated-server startup, client world rendering, native item components, entity attachments, legacy entity-tag migration, saved-data codecs, recipe preview transport, palette processing, video texture ownership, and post-processing lifecycle have isolated runtime checks. Lectern book components and world data also pass a real save/reopen test. This is an experimental port; dependent mods need their own compatibility validation.

## Build

Use Java 25 and the bundled Gradle wrapper:

```sh
./gradlew build
```

The production artifact is written to `build/libs`. Test fixtures are excluded from production packaging, and packaging is prohibited while the isolated verification profile is enabled.

## Runtime API changes

Minecraft now extracts render state before submitting deferred rendering work. Citadel's rendering events expose native render states and submission objects rather than the removed immediate-rendering APIs. `BasicEntityModel` remains Citadel's procedural model API; consumers that need a native entity model must supply a render-state adapter. Native block model parts and the item-model codec replace the removed `BakedModel` and custom item-renderer interfaces.

Entity data uses lazy, persistent, synchronized NeoForge attachments. Existing `CitadelData` entity tags migrate on load; modern attachment data takes precedence. World data uses a reusable native saved-data codec and can migrate the old world-data file without deleting it.

Guidebooks request resolved recipe previews from the server. Server-only serializers are represented by presentation data; shared special recipes can retain their serializer-backed behavior. The cache is bounded and cleared when connections or server recipes change. Cosmetic preference updates are restricted to the sending player's allowed cosmetic fields and preserve server-owned attachment data.

## Reproducible validation

The opt-in verification profile includes a disposable dedicated server and client. Keep all generated worlds, runtime configuration, screenshots, diagnostics, and raw benchmark records local. The dedicated profile requires an explicit loopback bind and ephemeral port in its private `server.properties`.

```sh
./gradlew -PportVerify runPortServer
./gradlew -PportVerify runPortClient
./gradlew -PportVerify -PportCheckPhase=write runPortServer
./gradlew -PportVerify -PportCheckPhase=reopen runPortServer
```

To validate the actual production binary, build it without the verification profile, then add `-PportPackagedCheck` to either isolated runtime task. These checks assert that production classes came from a JAR. Runtime profiles must be prepared in `.local` before running; they are intentionally excluded from version control.

The palette fixture compares the original linear-search algorithm, adapted to the target image API, against the optimized native-image lookup. It verifies identical output, warms up both variants, alternates measurement order, and records elapsed time and Java allocations. This microbenchmark does not measure whole-game memory or FPS. The lookup trades additional temporary allocation for lower processing time.

### Deferred part geometry

The native rendering API supports extracting visible model parts through `PartRenderCapture`. The consumer snapshots each supplied pose immediately, then replays only static cube geometry with `BasicModelPart.renderGeometry`; animation transforms, child traversal and visibility are evaluated during extraction. This keeps live entity references out of deferred draw commands. Ordinary vertex consumers retain the immediate rendering path.

`verifyPartCapture` compares native immediate and deferred vertices after modifying the model's transforms, scale and visibility. It covers basic and advanced parts, parent/child scaling, normals, colors, overlay and light attributes. The normal `check` lifecycle includes these assertions; runtime verification fixtures cannot be packaged as the production library.
