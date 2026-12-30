# Android-Only Development Workflow

## 1. Constraint

The project is developed from an Android phone. Do not assume a desktop IDE, local terminal, ADB, or Android Studio is available.

## 2. Planned tools

- Google AI Studio Build: generate and iterate on the native Android project, subject to the currently available Android workflow.
- GitHub mobile/web: inspect repository, branches, commits, and files.
- Supabase Dashboard: manage the backend only after the project and schema are approved.
- ChatGPT mobile: plan work, explain concepts, review generated code, and prepare test cases.

## 3. Verify the toolchain before relying on it

At P0, confirm:
- Android app generation option is visible in Google AI Studio.
- Kotlin and Jetpack Compose are actually used in the generated project.
- A preview/emulator is available in the mobile browser.
- The project can be exported or synchronized to the intended GitHub repository.
- Generated files can be reviewed and changed from the phone.
- A build artifact can be installed on the physical Android device using a supported workflow.

Do not claim that a feature works on the phone until it has been tested on the user's device. If a step requires desktop-only Android Studio or ADB, identify the limitation and find a supported alternative before proceeding.

## 4. Safe GitHub workflow

- Keep main as the stable baseline.
- Use a short-lived feature or documentation branch for each coherent change.
- Review the diff before merging.
- Use descriptive commits.
- Do not commit credentials, signing keys, local configuration secrets, or private user data.
- Keep generated source and documentation in separate, understandable changes where practical.

## 5. Prompting workflow

Each AI Studio prompt should:
1. State the exact phase and task.
2. Name the permitted files or scope.
3. State the stack and architecture constraints.
4. Prohibit backend changes unless explicitly requested.
5. Request a summary of files changed and why.
6. Request build/test results and clearly distinguish verified results from assumptions.
7. Avoid asking for multiple phases in one prompt.

## 6. Device testing checklist

- App launches on the physical device.
- Screens remain usable on the phone's screen size.
- Keyboard does not hide form fields or submit actions.
- Back navigation behaves predictably.
- Network loss produces a clear error state.
- No sensitive values appear in screenshots or logs.
- App can be reopened and session behavior is understood.

## 7. Limitations to track

Browser-based build tools may have constraints around emulator performance, downloading/installing APKs, background build duration, file editing, and Git synchronization. Record the exact observed limitation and date rather than assuming a capability.
