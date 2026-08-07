package de.uhingen.kielkopf.andreas.beans.gui;

import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Collections;
import java.util.Map.Entry;
import java.util.NavigableSet;
import java.util.Set;
import java.util.concurrent.ConcurrentSkipListSet;

import javax.swing.JLabel;

/**
 * @author Andreas Kielkopf
 * @param <T>
 *           generic Objekttyp
 *
 */
public class SelectableAnimatedPanel<T extends Comparable<T>> extends AnimatedPanel<T> {
   private static final long serialVersionUID=-4599832467502738974L;
   /**
    * AnimatedPanel das selection erlaubt
    */
   public SelectableAnimatedPanel() {
      selectedItems=new ConcurrentSkipListSet<>();
      addMouseListener(new MouseAdapter() {
         @Override
         public void mousePressed(MouseEvent e) {
            mP(e);
         }
         private void mP(MouseEvent e) {
            e.translatePoint(-getInsets().left - hgap, -getInsets().top - vgap);
            final var p=e.getPoint();
            Entry<T, AnimatedPanel<T>.Pair<Long, Point>> treffer=null;
            if (getShadow() instanceof final JLabel sdw)
               synchronized (sdw) {
                  for (final Entry<T, AnimatedPanel<T>.Pair<Long, Point>> entry:allItems.entrySet())
                     if (entry.getValue().getB() instanceof final Point b)
                        if (p.y >= b.y && p.y <= b.y + rowHeight && p.x >= b.x)
                           if (!(treffer instanceof final Entry<T, AnimatedPanel<T>.Pair<Long, Point>> tr)
                                    || tr.getValue() instanceof final Pair<Long, Point> tp
                                             && tp.getB() instanceof final Point tpb && b.x >= tpb.x)
                              if (entry.getKey() instanceof final T key) {
                                 sdw.setText(key instanceof final hasName hn ? hn.getName() : key.toString());
                                 if (p.x < b.x + sdw.getPreferredSize().width)
                                    treffer=entry;
                              }
               }
            if (treffer instanceof final Entry<T, AnimatedPanel<T>.Pair<Long, Point>> tr
                     && tr.getKey() instanceof final T key) {
               if (!selectedItems.add(key)) // hinzufügen oder entfernen
                  selectedItems.remove(key);
               if (key instanceof Selectable s) // optional
                  Thread.ofVirtual().name(getClass().getSimpleName() + " Selector").start(() -> {
                     s.setSelected(selectedItems.contains(key));
                  });
               e.consume();
               repaint(100);
            }
         }
      });
   }
   /**
    * Ergibt das Set mit allen selected Values
    *
    * @return Set mit den selected Values
    */
   public NavigableSet<T> getSelectedValues() {
      return Collections.unmodifiableNavigableSet(selectedItems);
   }
   /**
    * Setzt das Set mit allen selected Values
    * 
    * @param values
    *           values die als selected markiert werden
    * 
    */
   public void setSelectedValues(Set<T> values) {
      selectedItems.clear();
      selectedItems.addAll(values);
   }
   interface Selectable {
      /**
       * @param selected
       *           Gibt die Selection optional an das Objekt weiter
       */
      void setSelected(boolean selected);
   }
}
