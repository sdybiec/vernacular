# Problem reports (design)

This note describes how an application built with Vernacular helps its users report a problem, and its developers find and fix it.
Stage 1 is built: see [Reporting a problem](developers/application/workbench.md#reporting-a-problem). The names in the later stages are placeholders.

## Why

An unexpected error in an Eclipse application is written to a log file, and usually nothing else happens. The user sees that something didn't
work, and the developer hears "it didn't work". A wrong value on the screen leaves no trace at all. What a developer needs is
the error, the exact version, and what the user had just done. The user should be able to pass that on in a minute, without finding a
log file, and without passing on what is nobody else's business.

## What it must hold to

1. **Nothing leaves the computer unless the user sends it**, that report, that time. There is no setting that sends reports by itself.
2. **The user sees all of it first**, can change any of it, and can leave any part out. What is saved, copied or sent is what was shown.
3. **What the application gathers by itself has no values from the model.** Recent actions say `Set Book.title`, not the title.
   Error messages are the exception: they can hold anything, so they are shown first like the rest.
4. **It never gets in the way.** An error puts a line in the status line, not a dialog. The report's window doesn't block the others.
5. **It works offline**, and when the application is in a bad state: a part that can't be gathered says so, and the rest is still there.
6. **Reporting never causes a problem.** What listens for errors doesn't throw or log.

## What a report has

| Part | Has | Included at first |
|---|---|---|
| Heading | Reference, application and version, time | Always |
| What happened | The user's own words | If there are any |
| Errors | The session's errors, one per fingerprint, with how often and when, the message and the stack trace | Yes |
| Recent actions | The last 50: changes by type and feature, undo and redo, the workbench's commands by ID, and opening and saving | Yes |
| State | What kind of model is open, whether it has unsaved changes, and which views and editors are | Yes |
| System | Operating system, Java, memory, screen zoom | Yes |
| Installed bundles | Names and versions, which name the exact build | Yes |
| Error log | The end of the log file, which can cover earlier sessions | **No**: it can hold names and paths, and the session's errors are there already |
| The application's own | Whatever its contributors add | The contributor says |

The user's home folder is written `~` everywhere, since its path usually has the user's name.

**The reference**, such as `P-261230-7KQ4XM2D`, names one report. It is made on the user's computer, so it can be read out over the telephone before
anything is sent. Its last part is random, so it also serves as the key that makes sending twice harmless.

**The fingerprint** says that two reports are about the same error. It is a short hash of the exception's innermost cause: its class and its first
five methods, without line numbers, messages or the compiler's numbers for lambdas. So it stays the same from one build to the next unless the code
around the error moves. Two different faults can share one, and one fault can have several: it proposes groups, and people correct them.

## Stage 1: The report file (built)

- All of it is in a bundle of its own, `com.humanfactor.emf.vernacular.report`, for applications with no Vernacular model too. What concerns a
  `ModelDocument` stays in `app.report` and `app.ui`.
- `ProblemLog` keeps the session's errors, grouped by fingerprint. `RecentActions` keeps the last actions.
- `ProblemReport` is the report, in parts. `ReportContributor`s add, replace or remove parts.
- `ProblemReports`, in the workbench, listens to the platform's log and shows the status line's note.
- **Help > Report a Problem...** shows the report, to be saved as a text file or copied.

Errors that code shows in a dialog but doesn't log aren't noticed. Each is a small fix where it is shown: log it too.

## Stage 2: What the application knows

- **Private features (built).** A feature marked private in the model file, once. Any part made from the model leaves its value out, and the values
  that the open model has for it are masked in error messages, the log and the application's own parts, as `[Person.lastName]`. Errors are masked
  once more as the model closes, since nothing knows its values afterward.
- **Attachments** (built). `ModelCopy` makes a copy of the model, never included at first, with private values replaced by invented ones unless the user
  chooses otherwise. The report is then saved as a zip. An application adds it with `ProblemReport.attach`.
- **Holding back (built).** An application can say "not now", for instance while it measures time. The note then waits.

Masking finds a value only as the open model has it, in whole words. It misses one that was changed since, is in an older session's log or was
written another way, and leaves single letters and numbers of up to three digits alone. It makes the preview shorter to check, and doesn't replace it.

## Stage 3: Sending (built)

A **Send** button beside Save and Copy, in applications that name a server with `ProblemReports.setServer`. Without one there is no button.

```text
 application                         report server                     issue tracker
 -----------                         -------------                     -------------
 report shown, user presses Send
 kept in the outbox  ──PUT /reports/P-…──▶ checks, stores
                     ◀── 201, or 200 ────  groups by fingerprint ────▶ opens or updates
 removed from outbox                                                   one issue per group
 "Sent. Reference P-…"
                     ──GET /reports/P-…──▶ "fixed in 1.4.2"  ◀──────── issue closed
```

### In the application (Vernacular)

- **The outbox** (`ReportOutbox`). Send writes the report to a folder in the workspace, then tries. A report that can't be sent is tried again at the next start and
  every few minutes, for 30 days, then only kept. The user can see what waits, and delete it.
- **`PUT` with the reference in the address**, so a lost answer and a second try make one report.
- **JSON, with a version number** (`ProblemReport.toJson`, described below): the heading, the parts as shown, and for each error its fingerprint, exception classes and methods *without*
  messages. The server makes issues from those only.
- **No key.** Anything in a program that everybody has can be read out of it. The server treats every report as from a stranger.
- **HTTPS only**, and no redirect is followed.
- **What became of it.** The application asks once a day, for 90 days, about each report it sent, and says "The problem you reported is fixed in 1.4.2" once,
  unless that version or a later one is running.
- **Who reads it.** The window links to the server's page `about`, which says who reads a report and how long it is kept.

### The exchange

`PUT /reports/<reference>` with

```json
{"form": 1, "reference": "P-261230-7KQ4XM2D", "application": "Librarian", "version": "1.4.1", "time": "2026-12-30T16:12:09-05:00",
 "parts": [{"id": "whatHappened", "title": "What happened", "text": "..."}],
 "errors": [{"fingerprint": "0a1b2c3d", "count": 2, "exceptions": [{"type": "java.lang.IllegalStateException", "methods": ["org.example.Desk.lend"]}]}],
 "attached": [{"name": "copy.library", "title": "Copy of the library", "invented": true, "content": "<gzip, as Base64>"}]}
```

The innermost exception is the last. An error is only there if the part with the errors is included and still has its fingerprint.

| Answer | Means | The outbox |
|---|---|---|
| `201`, `200` | Taken; was already there, and isn't changed | Is done |
| `400`, `413`, `415`, `422`, with a `message` | It can never be taken | Keeps it, and shows the message |
| Anything else, such as `429` and `503` | Not now | Waits for `Retry-After`, or five minutes |

`GET /reports/<reference>` answers `{"state": "received"}`, `{"state": "fixed", "fixedIn": "1.4.2"}`, or `404`.

### The server (the application's own)

Vernacular defines the exchange above and has no server of its own. A server that takes reports:

- **Takes only what fits**: so many megabytes, valid JSON of a known version, a well-formed reference. It never opens or runs what it gets.
- **Limits strangers**: so many reports an hour from an address and a day in all, answered with `429` and `Retry-After`, which the outbox obeys.
  At most so many *new* issues a day; after that reports are only stored.
- **Groups** by application and fingerprint. A report with several errors belongs to each group, and one with none is a group by itself.
- **Keeps the report itself**, and puts in the issue only the exception, the methods, the versions, the counts and the references. The user's
  words, the messages and any attachment stay on the server, so an issue holds nothing personal and the tracker's readers can be other people
  than the reports' readers.
- **Writes to the tracker from a queue**, with a token that can only write issues in one repository. Reports are taken while the tracker is down.
- **Reopens an issue** when its error is reported from a version newer than the one that fixed it, and not when it comes from an older one.
- **Forgets**: reports are deleted after 90 days, attachments after 30, and any report at once when its sender asks by its reference.

### Why not

| Instead | Why not |
|---|---|
| Mail | Needs a mail program that is set up, can't attach reliably, and nothing groups it |
| Issues made by the application | Needs an account for every user, or a key in the program |
| A crash-reporting service | Quick to have, with good grouping, but the data goes to another company, and to one more place to delete it from. The server could forward to one later |
| Sending by itself | Finds more problems, but breaks the first rule |

## Stage 4: Freezes and crashes (built)

`SessionWatch` has a thread of its own and a folder for each session in the workspace.

- **A freeze**: the thread asks the display thread to answer once a second. After ten seconds without an answer it writes down what every thread is doing.
  Once the windows answer again, the freeze is logged like any other error, with what the display thread was doing as its stack trace, so it has a
  fingerprint and gets a note, and the report has a part **Freeze** with every thread. Java's own methods at the top of the trace are left out there:
  every wait for a lock begins with the same ones.
- **A crash**: a normal end deletes the session's folder. One that is left, and that no running program has locked, is a session that didn't end normally.
  The next start says so in the status line, and the report has a part **Last session**: the last actions, the errors, the freeze if it ended in one,
  and where Java crashed if it wrote a crash file.
- **What isn't a freeze**: the start of the application, and a time in which the watching thread stood still too, because the computer slept.
- **What isn't a crash**: signing out, or another program with the same workspace that still runs. A computer that lost power looks like a crash. So does
  a program that somebody ended by force, which is worth a report too.
- **Private values**: errors are kept without messages, since the next session doesn't know what was private in them. Of Java's crash file only the
  heading and the methods are taken.
- **Not in development**: started from the IDE, a breakpoint is like a freeze, and the Terminate button like a crash.

## Open questions

1. Should the reports of one application's old versions stop being taken at some point?
2. Is one tracker enough, or should an error in Vernacular's own code be offered to Vernacular's issues? Methods would tell them apart.
