# FJF Toolkit

![FJF Toolkit main window](docs/images/main-window.png)

FJF Toolkit is an all-in-one modding toolkit for **Saint Seiya: The Sanctuary** on PlayStation 2.

## Download

[Download the latest Windows release](https://github.com/Pxgamer13/FJF-Toolkit/releases/latest)

The Windows portable version includes its own Java Runtime, so no Java installation is required.

## Features

- Compress files using the CMPS format.
- Decompress `.cmps`, `.bin` and `.tpl` files.
- Extract FJF containers.
- Rebuild extracted FJF structures.
- Open and edit structured `.txt` and `.bin` game text files.
- Intelligent drag-and-drop file detection.
- Apply the Spanish character compatibility patch.
- Restore patched Spanish characters while editing text.
- Update the game ELF buffer table using `AFSDATA.AFS`.

## Usage

### Compress or decompress files

Use the corresponding action in the main window and select the file to process.

### Extract an FJF container

Select an `.fjf`, `.fje` or compatible `.bin` file.

The toolkit extracts its contents and generates the required `type.hep` metadata.

### Rebuild an extracted file

Select the `type.hep` file from the extracted folder.

Enable the Spanish character patch before rebuilding when working with the Spanish localization.

### Edit game text

Open a supported `.txt` or `.bin` file with the integrated game text editor.

The editor supports:

- Editing individual entries.
- Adding and deleting entries.
- Reordering entries.
- Multiline text.
- Saving as a new file.
- Replacing the current file.

### Patch the game ELF buffer table

Select the game ELF.

The toolkit searches for:

```text
DATA/AFSDATA.AFS
```

and calculates the buffer sizes from the AFS header before updating the ELF table.

## Requirements

### Windows release

- Windows 10 or Windows 11
- 64-bit system
- No separate Java installation required

### Building from source

- JDK 17 or later
- Maven

Build with:

```bash
mvn clean package
```

Run the generated JAR with:

```bash
java -jar target/FJF-Toolkit-1.0.0.jar
```

## Version

Current version: **1.0.0**

## Credits

Developed by **Pxgamer13**

Special thanks to **HiroTex**

## Disclaimer

This is an unofficial fan-made modding tool.

It is not affiliated with or endorsed by Bandai Namco, Toei Animation, or the owners of Saint Seiya.

No copyrighted game files are included.
