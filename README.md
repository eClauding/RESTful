# RESTful Tracker

RESTful Tracker is a Burp Suite extension that keeps a single row for every unique
endpoint seen while testing, so an API surface can be reviewed without
duplicating the same request over and over. It is a Java/Montoya API port of
the [Progress](https://github.com/dariusztytko/progress-burp) extension.

An endpoint is unique by **target + method + path**, where target is
`protocol://host:port`. Query strings are ignored.

## Features

- Captures responses from **Proxy**, **Repeater** and **Target**.
- Six statuses: Blocked, Done, Ignored, In progress, New and Postponed.
- Status filters and a capturing toggle.
- Status is changed from the context menu.
- Optional regex **path patterns** that group concrete paths (for example
  `/article/123/comments`) into one logical endpoint.
- Duplicate handling that preserves the previous status.
- Exclude paths by file extension and responses by status code.
- Optionally capture only in-scope requests.
- Send selected endpoints to **Repeater**, **Intruder** or **Scanner**.
- Logger tab with columns **#**, **Host**, **Path**, **Method** and **Status**,
  above side-by-side native Request/Response editors.
- Captured endpoints, patterns and settings are stored in the current Burp project.

## Requirements

- Burp Suite with the Montoya API (built against `2026.7`).
- Java 21 for building. Burp supplies the Montoya API at runtime.

## Build

```bash
cd /home/mahmoud/Burpsuite/RESTful
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew clean jar
```

The extension is written to `build/libs/RESTful.jar`. Gson is bundled; the
Montoya API is deliberately not bundled because Burp provides it.

## Install

1. Open **Extensions -> Installed** in Burp Suite.
2. Click **Add**, choose **Java** as the extension type.
3. Select `build/libs/RESTful.jar`.
4. Burp lists the extension as **RESTful Tracker** and adds a **RESTful** tab.

## Usage

### Logger tab

- Browse captured endpoints. The table shows **#**, **Host**, **Path**,
  **Method** and **Status**, and sits above the Request and Response editors.
- Right-click a row for:
  - **Add pattern** - create a regex from the selected item's path.
  - **Delete** - delete selected rows.
  - **Send to** - Repeater, Intruder or Scanner.
  - **Set status** - change the status of selected rows.

### Patterns tab

Patterns match the path from the beginning (Java `Matcher.lookingAt()`) and
also require the same target and method. They are created from the Logger
context menu and deleted from this tab. Adding a pattern removes other items
that match it, except for the item it was created from.

### Settings tab

Styled like GraphQLTracker's Settings tab: one white block containing every
setting, with no section cards or notes. The **Save settings** button spans the
full width of the block.

- enable/disable capturing
- set excluded path extensions and response status codes
- choose the source tools and whether to process only in-scope requests
- choose visible statuses
- toggle duplicate overwriting and the automatic **In progress** status

Press **Save settings** to apply filter/capture changes to the Logger tab. A
**Settings saved** confirmation is shown after saving.

## Persistence

Everything is stored inside the current Burp project through
`api.persistence().extensionData()`:

- settings (filters, capture options and column widths)
- captured items, including their request and response
- path patterns and the next item/pattern ids

There is no external data file or database. Item/pattern changes are written
with a short debounce, and pending changes are flushed when the extension
unloads or the store closes. Saving the Burp project keeps the data for the
next session; reloading the extension reads it back from the project.

## Project layout

```text
src/main/java/burpsuite/restful/
  RestfulExtension.java          # BurpExtension entry point
  capture/EndpointCaptureHandler.java
  core/                          # Item, Settings, PathPattern, DataStore
  service/ToolSender.java        # Repeater / Intruder / Scanner
  ui/                            # Logger tab, tables, Settings, viewer
```

## Notes

- No JDBC driver, native library or external data file is required.
- Path patterns use Java regular expressions. Anchoring is explicit, so `^` is
  optional but harmless.
- This project is self-contained; it does not depend on the Python extension.
