<img src="./.github/assets/logo.svg" alt="TVyomi logo" width="80"/>

# TVyomi

An unofficial fork of [Aniyomi](https://github.com/aniyomiorg/aniyomi) made for Android TV and a remote control.

TVyomi is not affiliated with or supported by the Aniyomi project. Please report problems here, not to them.

## What's different

* Shows up on the Android TV home screen with its own banner and icon
* Home screen with Continue watching, Unwatched episodes and Recently added rows
* Clear outline around whatever the remote is focusing, everywhere in the app
* Player driven by the remote (see below)
* Optional 4 to 8 digit PIN lock, as most TVs have no system lock
* Starts in incognito mode, which can be turned off in Settings → Security and privacy
* Manga and reader screens are hidden

## Remote controls in the player

| Button | Controls hidden | Controls visible |
| --- | --- | --- |
| OK | Pause or play, and show the controls | Press the focused button |
| Left / Right | Seek, hold to keep seeking | Move between buttons, or seek on the seek bar |
| Up / Down | Show the controls | Move between buttons |
| Back | Leave the player | Hide the controls |
| Play/Pause, Rewind, Fast forward | As labelled | As labelled |
| Next / Previous, Channel up / down | Next or previous episode | Same |
| Menu / Info | More options | |
| Subtitles | Subtitle tracks | Subtitle tracks |

## Installing

Every push is built by GitHub Actions. Open the latest run under **Actions**, download **TVyomi-apks**, unzip it and
sideload `TVyomi-universal.apk` onto the TV. Pushing a tag such as `v1.0.0` also publishes the APKs as a release.

## Credits and license

Built on the work of the Aniyomi, Mihon and Tachiyomi contributors, and mpvKt for the player controls.

Licensed under the [Apache License 2.0](./LICENSE), like the projects it is based on. The files changed from Aniyomi are
listed in this repository's git history.

TVyomi hosts no content and has no affiliation with any content provider.
