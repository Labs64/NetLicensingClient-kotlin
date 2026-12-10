---
name: prose-rules
description: Use when writing or reviewing prose of the NetLicensing Kotlin client - README, KDoc comments, commit messages, PR descriptions and GitHub release notes.
---

# Prose rules: NetLicensing Kotlin client

These add to the general writing standard (for example the humanizer skill); they win where they differ.

- Clear, plain and short: no fluff, no marketing, no emoji. Say what the code does and what the reader does next.
- Every claim matches the code and the live API. A comment that names an error id, a default, a role or a status
  must have been checked against a response or the spec (`x-netlicensing-roles` lists who may call what).
- README: one example per task. Compile every Kotlin block (paste it into a temporary test file and run
  `mvn -pl NetLicensingClient test-compile`) and run the ones that can run against the demo account before
  publishing. Link only wiki pages that answer 200; check them (several plausible names, such as
  `validation-services`, answer 404).
- Release notes go into the GitHub release of the version, not a CHANGELOG file and not the README. Sections:
  "New", "Fixed", "Behaviour change". Under "Behaviour change", say what callers must do.
- Commit subjects: imperative, under about 70 characters, no ticket prefix. The body says what changes for a
  caller and why.
- KDoc: one sentence for the summary; say what is thrown and when (`@throws ServiceException with error id
  NotFoundException (HTTP 400) when ...`).
