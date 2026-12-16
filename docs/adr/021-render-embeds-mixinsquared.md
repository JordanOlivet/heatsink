# ADR-021 — Render embeds MixinSquared too, for the handlers merged on the client

**Date**: 2026-12-16 · **Status**: accepted · **Amends**: ADR-008, whose MixinSquared was Tick's alone, and ADR-020, which kept it in Tick's jar

R-23 found Cobblemon's handler `cobblemon$overrideItemModel`, merged into `ItemRenderer.render`, asking for a 2D item model that ModernFix bakes again on each draw (1.65 % of the render thread). That handler runs on the client only, so its patch is Render's (ADR-001), and a merged handler is reached through MixinSquared alone (ADR-008).

- **Render embeds MixinSquared**, as Tick does: the same release (`mixinsquared_version=0.3.4` in `mods/render/gradle.properties`, the one Tick embeds), from the same mirror, `include`d in its jar. Fabric loads the newest copy any mod brings, so the two jars together load one.
- **A Render patch of a handler follows ADR-008's rules**: `@TargetHandler` with `method = "@MixinSquared:Handler"`, its mixin at priority 1500, its injector not required and its landing checked in `postApply`; a call it redirects in the handler is named in intermediary with `remap = false`, as the targeted jar ships it.
- **MixinSquared stays out of Core**: Core calls nothing of it, and taking it there would bring Loom and a Minecraft dependency into Core (ADR-020).
- **A value kept until a reload may outlive the reload by a little**: Cobblemon's kept models are dropped when the model manager's missing model changes, which happens at the first draw after a reload, not at the reload itself. Until then a few dozen models of the last reload stay on the item renderer. ADR-019's rule that a kept value retains nothing is read as: nothing past its owner, and nothing unbounded. A hook on the reload would remove that wait at the price of a second injector in a game class.

Rejected:

- The patch in Tick, which already embeds MixinSquared: ADR-001 splits the mods by side, and removing Render must remove the client's patches.
- MixinSquared in Core: see above.
