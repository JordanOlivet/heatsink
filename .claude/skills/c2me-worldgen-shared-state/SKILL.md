---
name: c2me-worldgen-shared-state
description: Use when a C2ME worldgen race or freeze is suspected.
category: debugging
---

# Worldgen state shared across C2ME threads

Under C2ME, chunks are generated on several threads. A chunk whose generation throws is never finished, so any thread that later asks for it waits forever: the symptom is a silent freeze, not a crash.

1. Read each worldgen feature class that a `place` method runs. A write to an instance or static field between the test of a spot and the placement is a race between two chunks. Check subclasses too: an override of `place` escapes a lock placed on the base class.
2. Fix with a lock on the feature around `place`, applied to each unlocked class only while it keeps the shape the patch was written against. Or keep the state in locals when the code allows it.
3. Inside a chunk-generation event, answer a block read outside the build height with air before asking the level, so that no read waits for the chunk in progress.
4. Reproduce the freeze at its spot before trusting the fix, with the fix removed and then added. A freeze that still appears with the fix means another shared field or another chunk read is left.
