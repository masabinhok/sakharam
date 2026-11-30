# scooty-photos

Images placed here (`.jpg`, `.jpeg`, `.png`, `.webp`) are bundled into the app
as the default scooter photos. They're copied into `assets/default_scooty/` at
build time. The first file alphabetically becomes the default cover.

The images themselves are git-ignored. If this folder is empty, the app shows
a drawn placeholder instead.
