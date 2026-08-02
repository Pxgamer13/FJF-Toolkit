# FJF Toolkit

![Version](https://img.shields.io/badge/version-1.1.0-blue)
![Platform](https://img.shields.io/badge/platform-Windows-success)
![Java](https://img.shields.io/badge/Java-17-orange)
![Release](https://img.shields.io/github/v/release/Pxgamer13/FJF-Toolkit?label=release)

![FJF Toolkit main window](docs/images/main-window.png)

FJF Toolkit is an **all-in-one modding toolkit** for **Saint Seiya: The Sanctuary (PlayStation 2)**.

## Download

➡ **[Download the latest Windows release](https://github.com/Pxgamer13/FJF-Toolkit/releases/latest)**

The Windows version already includes its own Java Runtime, so **no Java installation is required**.

---

## Features

- Compress files using the CMPS format.
- Decompress `.cmps`, `.bin` and `.tpl` files.
- Extract FJF containers.
- Rebuild extracted FJF structures.
- Open and edit structured `.txt` and `.bin` game text files.
- Intelligent Drag & Drop support.
- Subtitle reordering (Move Up / Move Down).
- Automatic restoration of patched Spanish characters while editing.
- Optional Spanish Patch when saving or replacing subtitle files.
- Spanish character compatibility patch.
- Automatic ELF buffer patching using `AFSDATA.AFS`.
- Improved compatibility with original game text files.

---

## Usage

### Compress / Decompress

Select the desired operation and choose the file to process.

### Extract FJF

Open any supported `.fjf`, `.fje` or compatible `.bin` container.

### Rebuild

Select the generated `type.hep` file from the extracted folder.

### Game Text Editor

Supports:

- Open `.txt` and `.bin` subtitle files
- Multiline editing
- Insert / Delete subtitles
- Move subtitles up and down
- Save As
- Replace Current File
- Optional Spanish Patch when saving
- Automatic restoration of Spanish characters from patched files

### Patch Game ELF Buffer

Select the game ELF.

The toolkit automatically searches for:

```text
DATA/AFSDATA.AFS
```

and updates the internal buffer table using the AFS header.

---

## What's New in v1.1.0

- Added optional Spanish Patch directly from the subtitle editor.
- Improved compatibility with original game subtitle files.
- Better handling of malformed subtitle entries.
- Improved subtitle editor usability.
- Improved diagnostics showing the file that caused patching errors.
- Various bug fixes and stability improvements.

---

## Requirements

### Windows Release

- Windows 10 / Windows 11 (64-bit)
- No Java installation required

### Build from Source

- JDK 17+
- Maven

```bash
mvn clean package
```

Run:

```bash
java -jar target/FJF-Toolkit-1.1.0.jar
```

---

## Roadmap

### Completed

- [x] CMPS Compression
- [x] CMPS Decompression
- [x] FJF Extraction
- [x] FJF Rebuild
- [x] Game Text Editor
- [x] Drag & Drop
- [x] Spanish Character Patch
- [x] Automatic ELF Buffer Patch

---

## Version

**Current Version:** **1.1.0**

---

## Credits

Developed by **Pxgamer13**

Special thanks to **HiroTex**

---

## Disclaimer

This is an unofficial fan-made modding tool for Saint Seiya: The Sanctuary (PS2).

It is not affiliated with or endorsed by Bandai Namco, Toei Animation or the Saint Seiya copyright holders.

No copyrighted game assets are distributed with this project.
