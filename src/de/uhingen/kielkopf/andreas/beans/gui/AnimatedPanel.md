Ein Panel, das ein Reihe von Objekten ohne speziellen Layoutmanager darstellt.
Jedes Objekt wird durch ein Label repräsentiert, dessen Text und Farbe vom Objekt gesteuert werden.
 Das Objekt sollte dazu das Interface hasName implementieren
 
## interface hasName
#### String getName()
Liefert den Namen des Objekts der im Label dargestellt wird (alternativ wird toString() des Objekts dargestellt)
### interface hasColors()
#### Color getForeground(boolean isSelected)
#### Color getBackground(boolean isSelected)
Liefert die aktuell für die Darstellung des Labels zu verwendenden Farben für Vordergrund(Schrift) und Hintergrund. Die Farbe kann davon abhängig gemacht werden, ob das Objekt selected ist oder nicht. (siehe SelectableAnimatedPanel)

## class Pair<T1, T2>
Ein veränderbares Paar von Objekten. Wird hier benutzt, um eine Position in einer Reihenfolge(Long) mit einer Position im Panel(Point(x,y)) zu verknüpfen.
Aus der Reihenfolge ergibt sich eine Zielposition die angestrebt wird. Der Point gibt die aktuelle Position an an der das Label gerade steht.

### animate()
Bewegt alle Objekte die in allItems enthalten sind reihum in Richtung auf ihre Zielposition. Dabei ändert sich die Zielposition mit jdem Element etwas weiter nch rechts im panel, und schleißlich in die jeweils nächste Zeile.
Zuletzt werden die zum löschen markierten Elemente aus deletedItems nicht einfach ausgeblendet, sondern für einige Zeit ans Ende der Liste verschoben. Um sie hervorzuheben werden sie invers dargestellt.

### paintChild(...), paintChildren()
Passt den Text und die Farben des Delegate an die erfordernisse des Objekts an, und zeichnet den Label dann an die angegebene Position. Wenn ein Label den rechten oder linken Rand überschreitet, wird es 2x gezeichnet, so dass es scheinbar gleichzeitig nach rechts über den Rand verschwinden kann, und links über den Rand wieder reinkommt.
### add(T t), addAll(..), delete(T t), deleteAll(..)
Fügt ein neues Element in die Reihenfolge der darzustellenden Objekte ein. Das Objekt wird in der Map allItems eingeordnet, und muss deswegen comparable sein.
Dann wird das Objekt in der Darstellung des Panels bei 0,0 eingeblendet. Schließlich wird es zug um zug zu seiner endgültigen Position bewegt. Wenn es gelöscht wird, färbt es sich um, und wird ans Ende der Liste bewegt, wo es schließlich verschwindet.
Die Zeiten für Animation und verschwinden sind einstellbar

