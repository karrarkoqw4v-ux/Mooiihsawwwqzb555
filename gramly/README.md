# Gramly

Native Android social photo-sharing app written in Kotlin with Jetpack Compose.
No WebView, no HTML/CSS/JS.

Features: sign up / login / password reset (PBKDF2-hashed passwords in SQLite), feed, stories,
explore + search, reels pager, create post/reel/story from the gallery, likes, comments,
saves, follow/unfollow, profiles, edit profile, direct messages, activity notifications,
dark mode, private account, Arabic RTL interface.

Build: push to GitHub; the workflow `.github/workflows/android-apk.yml` produces the
`Gramly-release-apk` artifact (signed, installable).
