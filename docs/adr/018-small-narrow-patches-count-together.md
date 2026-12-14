# ADR-018 — Small narrow patches count, and are measured together

**Date**: 2026-12-14 · **Status**: accepted · **Amends**: ADR-011, on what keeps a narrow patch

ADR-011 kept a narrow patch only when the profile showed it removing at least 1 % of its thread. R-13 and R-21 showed where that line leads: most of what is left in Wildcrest's profiles is spread over many handlers and methods at 0.3 to 3 % each, of which one patch removes a part. Each falls under the line alone, while together they would weigh several percent of a thread. The line set aside, one by one, the gains that add up (the author, 2026-12-14).

What keeps a narrow patch now:

- It removes at least 0.3 % of its thread in a measured scene that its journal names, read in a profile as ADR-011 says.
- Its parity is exact (ADR-012): the same answer and the same effects as the code it replaces, shown by its tests.
- It costs little to keep: one `Patch` entry with its shape (ADR-007), its logic in a plain class with its unit tests.

The small patches of one release are measured together: one profiled game before and one after the release's jar, back to back, and their sum is read in the profile, the bench not regressing, as ADR-006 says. Each patch's journal still gives the share it removes alone, from the profile after.

Unchanged: a replaced algorithm or a rewritten subsystem keeps ADR-011's rule, a gain in the bench beyond its noise, two games on each side; and a subject still opens on ADR-011's 5 % line for its subsystem.

Rejected:

- Keeping the 1 % line: the shares left in the profiles are mostly under it, and their sum is not small.
- No line at all: a patch that removes less than the profile's noise cannot be shown to remove anything, and each patch is code to keep against the targeted mod's next versions.
- Measuring each small patch in a game of its own: a profiled game per patch of 0.3 % costs more time than the patch, and one game barely separates such a share from the noise; the release's sum is what the profile reads well.
