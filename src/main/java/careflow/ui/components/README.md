## Dev notes

This folder holds reusable Swing building blocks shared by screens and dialogs.
The package is `careflow.ui.components` (lowercase, matching the folder name) so
imports and IDE package checks agree with the source layout.

Files

- `BackgroundTask<T>`: wraps a long-running `TaskOperation<T>` in a `SwingWorker`;
  runs `onStart` before `execute()`, then reports `onSuccess(value)` or
  `onFailure(exception)` on the EDT and always runs `onFinish`.
- `ConfirmDialog`: `confirm(parent, title, message)` shows a Yes/No warning dialog and
  returns true only when the user confirms.
- `DataTable`: styled read-only `JTable` panel with `addRow`, `clearRows`,
  `getSelectedModelRow`, `getValueAt` and row-sorter support.
- `EmptyState`: centered title/description panel shown when a screen has no records.
- `FormField`: label plus text or password input with `getText`, `getPassword`, `setText`,
  `clear` and access to the underlying `JTextField`.
- `StatusBadge`: colored status label (green/amber/red/blue groups) for workflow states.
- `Toast`: temporary non-blocking notification window (`show`, `success`, `error`) that
  positions itself near the bottom of the owner window and disposes on a timer.

for a background operation (`BackgroundTask`) this is how it works

```
   new BackgroundTask<>(onStart, operation, onSuccess, onFailure, onFinish)
                |
             start()
                |
        onStart.run() on caller thread
                |
        SwingWorker.execute() -> doInBackground() -> operation.run()
                |
             done() on the Event Dispatch Thread
                |
       +--------+-------------------+
       | success: onSuccess(value)  |
       | failure: onFailure(error)  |
       +--------+-------------------+
                |
            onFinish.run()
```

Notes

- These components rely on `Theme` constants/colors from `careflow.ui.theme`.
- Keep the folder name lowercase (`components`); Windows is case-insensitive but Git and
  IDEs on other platforms treat `Components` and `components` as different paths, which
  makes every file appear to have a package error.
