# Sugar Client (Fabric, Minecraft 1.21.11)

## Bauen ohne Installation (GitHub)
1. Auf github.com ein neues Repository anlegen.
2. Den Inhalt dieses Ordners hochladen, auch den Ordner `.github`.
3. Unter *Actions* den Lauf *build* öffnen und unten `sugar-client` herunterladen.
4. Die Datei `sugar-client-1.0.0.jar` in den Ordner `mods` legen, dazu die Fabric API.

## Bauen mit IntelliJ IDEA
Ordner öffnen, Gradle-Import abwarten, dann im Gradle-Fenster *Tasks > build > build*.
Die Datei liegt danach in `build/libs`.

## Bedienung
Rechte Umschalttaste öffnet das Menü, änderbar in den Minecraft-Tastenbelegungen.
Alle Daten liegen in `config/sugarmenu.json`.
