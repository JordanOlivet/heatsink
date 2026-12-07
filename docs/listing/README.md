# Store listings

The texts and pictures of the Modrinth and CurseForge pages, kept here so both stores say the same thing and a change is reviewed like any other.

```
docs/listing/
  render/description.md      the page's body, Markdown
  render/summary.txt         the short description (256 characters at most on Modrinth)
  tick/...                   the same for Heatsink: Tick, before its first release
docs/art/icons/              the icons: <mod_id>-512.png for the stores, drawn by make_icons.py
```

## Rules

- A listing states only what the released version does. What is planned goes under "Not there yet", never in the feature list; a fix that ships moves out of it with the release.
- A mod with no release yet (Heatsink: Tick) has a page all the same, because the stores ask for one when the project is created. It says what the mod is for, the project stays unlisted, and the text is brought to this rule at its first release.
- A figure quotes a measure recorded in a journal of `docs/journal/`, with its conditions; a claim names what shows it.
- The texts speak of the targeted mods' behavior only, as a player sees it or a profile shows it: never of their code's names, nor of how it was read.
- "Compatibility" lists only the versions a release was run with.
- Edit a store only after the user has validated the text.

## Publishing

The versions are published by the release workflows (ADR-009). The pages' texts by hand on both stores until a script is needed: the summary in the project's settings, `description.md` pasted in the description editor (CurseForge: switch it to Markdown first), the icon `docs/art/icons/<mod_id>-512.png`.

## Fields set once in each project's settings

| Field | Heatsink: Render | Heatsink: Tick |
|---|---|---|
| CurseForge project | `1859555` | `1859558` |
| Modrinth project | `oOFDyL1D` | `t5tXiRVy` |
| Modrinth categories | Optimization, Utility | Optimization, Utility |
| CurseForge categories | Performance; Utility & QoL (to check in the form) | Performance; Server Utility (to check in the form) |
| Environment | client required, server unsupported | server required, client optional (single player installs it on the client) |
| License | LGPL-3.0-only | LGPL-3.0-only |
| Source, issues | the repository; its issue tracker | the repository; its issue tracker |
| Dependencies | none (FancyMenu and JourneyMap are what it improves, not requirements) | none |
| Modrinth: "Contains AI-generated content" | set: the code is written with Claude | set |
