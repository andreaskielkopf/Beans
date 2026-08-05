Ein Hilfsprogramm, das jedem Java programm mit gui einige nützliche Hilfen bereitstellt
# restore(jframe)
All inclusiv-Lösung mit setzen des Titels und restore der Position
## restorePos(jframe)
Speichert die Position des jframe beim Beenden des Programms, und stellt sie beim Programmstart wieder her. Dazu wird ein shutdown-hook eingerichtet.
#### getNode(), getNode(jframe)
Erstellt einen Node in den Preferences, der zur main-klasse dieses Programms (oder zum übergebenen jframe) gehört. Dieser Node darf vom gesamten Programm genutzt werden.
#### setHook(jframe)
Ein Shutdown-Hook, der die aktuelle Position beim schließen des Frame im "node" speichert.
## setTitle(jframe)
Setzt den Titel des Jframe auf den Namen der Hauptklasse und das Jardatum#
#### getFullName()
Berechnet den vollen Namen der main-class (jeweils getrennt durch "."). Dazu wird ein Stacktrace zurückverfolgt, und bei der main-class angehalten.
#### getSimplename()
Berechnet aus dem fullname den namen der main-class
#### getDateTime()
liefert Datum und Uhrzeit der JAR-Datei und schneidet das auf 16 Zeichen
##### getJareEntry()
JAR-Eintrag für die Manifest-Datei. Deren Datum wird gesetzt, wenn die JAR-Datei neu erzeugt wird.
##### getJarePath()
Berechnet den Pfad zur JAR-Datei, wenn das Programm aus einer JAR gestartet wurde