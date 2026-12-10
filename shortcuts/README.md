# Keyboard shortcuts — use cases

A standalone Spring Boot demo of Flow's keyboard shortcut API:
`Shortcuts.addShortcutListener`, `ClickNotifier#addClickShortcut`,
`Focusable#addFocusShortcut` and the options of `ShortcutRegistration`
(`listenOn`, `resetFocusOnActiveElement`, browser default and propagation).
The first six views are shortcuts that act on the whole view, such as saving
the work in progress. The last four belong to one field or component and must
not get in the way of typing. Each view has a log of what the server saw.
Where the API falls short is recorded in [API-GAPS.md](API-GAPS.md).

| # | View | What it shows |
| - | ---- | ------------- |
| UC1 | Save while typing | Ctrl+S / Cmd+S saves the text area being edited without leaving it. A checkbox turns off `resetFocusOnActiveElement()` to show that the server then saves the text from before the last edit. |
| UC2 | Save a form | Ctrl+S clicks a Save button that is enabled only while the form has unsaved changes; invalid input is not saved. |
| UC3 | Edit in a dialog | The view's Delete and Ctrl+S stay quiet while an edit dialog with its own Enter and Escape is open. |
| UC4 | Undo, not in fields | Ctrl+Z undoes changes on a tag board. Page-wide, it also takes Ctrl+Z away from a text field; with `listenOn(board)` the field keeps its own undo. |
| UC5 | Single-key shortcuts | "/" focuses search and "N" adds an item, without swallowing the same characters typed into a field. Uses a workaround; a checkbox switches to Flow's API alone. |
| UC6 | Same keys, other panels | Ctrl+Enter archives in the inbox, sends in the reply panel and adds a note anywhere else; only one runs per key press. |
| UC7 | Help for one field | F1 or Ctrl+? shows help for the focused field and Escape hides it, without touching the value, cursor or focus. |
| UC8 | Toggle while typing | Alt+C and Alt+W toggle search options, Page Up and Page Down step a quantity by 10, next to a page-wide Ctrl+S. |
| UC9 | Keys in a grid | Delete removes the selected row and F2 edits it; in the inline editor, Delete edits text, Enter keeps and Escape cancels. |
| UC10 | Enter sends | In a chat box Enter sends and Shift+Enter starts a new line; in the search field Enter searches. |

## Run

```
./mvnw -pl common install -DskipTests
./mvnw -pl shortcuts spring-boot:run
```

Open <http://localhost:8080/>.
