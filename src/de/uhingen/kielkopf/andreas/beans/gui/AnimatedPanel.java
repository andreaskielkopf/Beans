package de.uhingen.kielkopf.andreas.beans.gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Map.Entry;
import java.util.Set;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.DelayQueue;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.LockSupport;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

import de.uhingen.kielkopf.andreas.beans.data.DelayedPair;

/**
 * Ein Swing-{@code JPanel}, das eine geordnete Sammlung von Objekten ({@code T}) visuell darstellt und sie animiert über das Panel bewegt.
 * Positionen werden dynamisch basierend auf der Objektebene und Panelebene berechnet, mit automatischem Umbruch.
 * Farben und Namen können über die Interfaces {@link hasColors} und {@link hasName} bereitgestellt werden.
 * Animation und verzögerte Deletionen laufen in virtuellen Threads, um den UI-Thread nicht zu blockieren.
 *
 * @author Andreas Kielkopf
 * @param <T> Objekte, die dargestellt werden sollen (muss {@code Comparable<T>} implementieren)
 */
public class AnimatedPanel<T extends Comparable<T>> extends JPanel {
   private static final long                                   serialVersionUID =6254515647851855442L;
   /** Animation läuft nur bei Bedarf und wird einmal pro Aufruf gestartet */
   private Thread                                              animator;
   private Thread                                              deleter;
   /** Geordnete Map von Objekt zu Zielposition und aktueller Koordinaten */
   final ConcurrentSkipListMap<T, Pair<Long, Point>>           allItems         =new ConcurrentSkipListMap<>();
   /** Delegat für das Rendering */
   private JLabel                                              delegate;
   /** Queue für verzögerte Deletionen */
   private final DelayQueue<DelayedPair<T, Pair<Long, Point>>> deleteQueue      =new DelayQueue<>();
   // {
   // /**
   // * Dieser spezielle Iterator sorgt dafür, dass die gelöschten Elemente ans Ende der Liste wandern, und dabei nach Ablaufzeitpunkt
   // * sortiert werden
   // */
   // public Iterator<DelayedPair<T, AnimatedPanel<T>.Pair<Long, Point>>> iterator() {
   // List<DelayedPair<T, Pair<Long, Point>>> snapshot=new ArrayList<>(this);
   // snapshot.sort(Comparator.reverseOrder());
   // return snapshot.iterator();
   // }
   // };
   /** Set für selektierte Objekte */
   ConcurrentSkipListSet<T>                                    selectedItems    =null;
   private final int                                           h                =500;
   /** Horizontaler Abstand zwischen Elementen */
   final int                                                   hgap             =3;                            // <->
   /** Angehommene Zeilenhöhe */
   public int                                                  rowHeight        =100;
   private final AtomicLong                                    msAnimation      =new AtomicLong(25);
   private int                                                 msDelete         =25000;
   /** Shadow-JLabel für Ebenenberechnung */
   private JLabel                                              shadow;
   /** Vertikaler Abstand zwischen Zeilen */
   final int                                                   vgap             =3;
   private int                                                 vHeight          =h;
   private final int                                           w                =500;
   /** Gespeicherte Panelebene */
   int                                                         oWidth           =w;
   /** Verfügbare Panelebene */
   int                                                         vWidth           =w;
   private JLabel                                              lblNewLabel;
   /** Alternativer Hintergrund für Elemente außerhalb der sichtbare Zone */
   public Color                                                outsideBackground=null;                         // Color.lightGray;
   /** Alternativer Vordergrund für Elemente außerhalb der sichtbare Zone */
   public Color                                                outsideForeground=null;                         // Color.darkGray;
   /**
    * Create the panel.
    */
   public AnimatedPanel() {
      init();
   }
   /**
    * Einfaches Paar von zwei Objekten eines vorgegebenen Typs
    *
    * @author Andreas Kielkopf
    * @param <T1> Erstes Element
    * @param <T2> Zweites Element
    */
   class Pair<T1, T2> {
      @SuppressWarnings("null") private T1 a=(T1) null;
      @SuppressWarnings("null") private T2 b=(T2) null;
      /**
       * @param a_ Erstes Element
       * @param b_ Zweites Element
       */
      Pair(final T1 a_, final T2 b_) {
         setA(a_);
         setB(b_);
      }
      /**
       * @return Erstes Element
       */
      T1 getA() {
         return a;
      }
      /**
       * @return Zweites Element
       */
      T2 getB() {
         return b;
      }
      /**
       * @param a_ Set erstes Element
       */
      void setA(final T1 a_) {
         if (a_ instanceof final T1 t1)
            a=t1;
      }
      /**
       * @param b_ Set zweites Element
       */
      void setB(final T2 b_) {
         if (b_ instanceof final T2 t2)
            b=t2;
      }
      @Override
      public String toString() {
         final StringBuilder sb=new StringBuilder();
         sb.append(a).append(" ").append(b);
         return sb.toString();
      }
   }

   /**
    * Das Objekt kann einen kurzen Namen für die Anzeige liefern
    *
    * @author Andreas Kielkopf
    */
   public interface hasName {
      /**
       * @return Kurzer Name des Objekts
       */
      String getName();
   }

   /**
    * Das Objekt kann Farben für Vorder- und Hintergrund bereitstellen
    *
    * @author Andreas Kielkopf
    */
   public interface hasColors {
      /**
       * @param isSelected Selektionsstatus
       * @return Farbe für Vordergrund
       */
      Color getForeground(boolean isSelected);
      /**
       * @param isSelected Selektionsstatus
       * @return Farbe für Hintergrund
       */
      Color getBackground(boolean isSelected);
   }
   /**
    * Animiert die Objekte in einem virtuellen Thread.
    * Startet einen virtuellen Thread, der sich fortsetzt, bis alle Objekte an ihre Zielposition gelangen.
    * In jedem Iterationsschritt werden die Objekte iteriert und bei Erreichen ihrer Zielposition aus der Map entfernt.
    * repaint() wird aufgerufen, um den geänderten Zustand anzuzeigen.
    * Das Programm endet, wenn keine Objekte mehr bewegt werden müssen.
    */
   private void animate() {
      if (animator == null || !animator.isAlive())
         animator=Thread.ofVirtual().name(getClass().getSimpleName() + " Animate").start(() -> {
            var count=0;// System.out.println("Animate started");
            do {
               count=0;
               LockSupport.parkNanos(msAnimation.get() * 1_000_000);
               for (final Entry<T, Pair<Long, Point>> e:allItems.entrySet())
                  if (e.getValue() instanceof final Pair<Long, Point> value && move(value))
                     count++;
               final var snapshot=new ArrayList<>(deleteQueue);
               snapshot.sort(Comparator.reverseOrder());
               for (final DelayedPair<T, Pair<Long, Point>> delayedPair:snapshot)
                  if (delayedPair.p() instanceof final Pair<Long, Point> value && move(value))
                     count++;
               if (count > 0)
                  repaint(getMsAnimation());
            } while (count > 0); // System.out.println("Animate stopped");
         });
   }
   /** Berechnet die Zielposition basierend auf Objektebene und Panelebene */
   private long calculate(final JLabel sdw2, final long pos_start, final T t, final Pair<Long, Point> p) {
      var pos=pos_start;
      if (t instanceof final T key) { // Set Text für ebenenberechnung
         sdw2.setText(key instanceof final hasName k ? k.getName() : key.toString());
         // um die Breite zu erfahren
         final var lWidth=sdw2.getPreferredSize().width;
         final var rest=(int) (pos % vWidth);
         if (rest + lWidth >= vWidth) {// Zeilenumbruch innerhalb des Labels
            pos+=vWidth - rest; // an den Anfang der nächsten Zeile
            p.setA(pos);
            pos+=lWidth + hgap;
         } else {
            p.setA(pos);
            pos=rest + lWidth >= vWidth ? // Zeilenumbruch nach dem Label
                     vWidth * (pos / vWidth + 1) : //
                     pos + lWidth + hgap;
         }
      }
      return pos;
   }
   /**
    * Initialisiert das Panel mit Standardgrößen und einem leeren Delegat-JLabel.
    */
   private void init() {
      setPreferredSize(new Dimension(w, h));
      add(getLblNewLabel());
   }
   /**
    * Berechnet die nächste animierte Position und bewegt das Objekt dorthin.
    *
    * @param pair Zielposition und aktuelle Koordinaten
    * @return {@code true}, wenn eine Bewegung stattgefunden hat
    */
   private boolean move(final Pair<Long, Point> pair) {
      final long lpos=pair.getA();
      final var p=pair.getB();
      final var x=(p.x + vWidth) % vWidth;
      final var spalte=(int) (lpos % vWidth);
      var ax=spalte - x;
      final var zeile=(int) (lpos / vWidth * rowHeight + vgap);
      final var ay=zeile - p.y;
      if (ax == 0 && ay == 0) // Keine Bewegung nötig
         return false;
      final var vwh=vWidth * 7 / 16;// Maximaler Schrittweite für diagonale Bewegung
      if (ax > vwh)
         ax-=vWidth;
      else
         if (ax < -vwh)
            ax+=vWidth;
      if (speed2(ax, ay) instanceof final Point p2)
         p.move((p.x + p2.x + vWidth) % vWidth, p.y + p2.y);
      return true;
   }
   /**
    * Berechnet eine akzeptable Bewegungsrate basierend auf der Distanz.
    *
    * @param x Horizontale Distanz
    * @param y Vertikale Distanz
    * @return Point mit Schrittweite
    */
   private static Point speed2(final int x, final int y) {
      final var px=x >= 0;
      final var py=y >= 0;
      final var ax=px ? x : -x;
      final var ay=py ? y : -y;
      final var s=ax + ay;
      if (s == 0)
         return new Point(0, 0);
      final var e=32 - Integer.numberOfLeadingZeros(s);
      final var ey=(int) ((ay + ay + 1L) * e / (s + s));
      final var ex=e - ey;
      return new Point(px ? ex : -ex, py ? ey : -ey);
   }
   /**
    * Rendert ein einzelnes Objekt an seiner berechneten Position.
    *
    * @param g2d     Grafikkontext
    * @param t       Darzustellendes Objekt
    * @param pair    Zielposition und aktuelle Koordinaten
    * @param deleted {@code true}, wenn das Element deaktive/entfernt ist (invertierte Farben)
    */
   private void paintChild(final Graphics2D g2d, final T t, final Pair<Long, Point> pair, final boolean deleted) {
      if (t instanceof final T k) {
         final var d=getDelegate();
         d.setText(k instanceof final hasName hn ? hn.getName() : k.toString()); /// Text setzen
         if (k instanceof final hasColors kc) {
            final var s=selectedItems == null ? false : selectedItems.contains(k);
            final var f=kc.getForeground(s) instanceof final Color c ? c : Color.BLACK;
            final var b=kc.getBackground(s) instanceof final Color c ? c : Color.WHITE;
            d.setForeground(deleted ? b : f);
            d.setBackground(deleted ? f : b);
         }
         final var point=pair.getB();
         final var x=(point.x + vWidth) % vWidth;
         final var y=point.y;
         final var di=d.getPreferredSize();
         if (y >= 0 && y <= vHeight)
            if (x + di.width < vWidth) // Label ist ganz im Fenster
               SwingUtilities.paintComponent(g2d, d, this, x, y, di.width, di.height);
            else {
               if (outsideBackground instanceof final Color bg)
                  d.setBackground(bg);
               if (outsideForeground instanceof final Color fg)
                  d.setForeground(fg);
               // rechts aussen
               SwingUtilities.paintComponent(g2d, d, this, x, y, di.width, di.height);
               // und linksaussen (geht gleichzeitig)
               SwingUtilities.paintComponent(g2d, d, this, x - vWidth, y, di.width, di.height);
            }
      }
   }
   /**
    * Berechnet die relative Position für jedes Element anhand seiner Breite.
    */
   private void recalculateChildren() {
      Long lpos=0L;
      if (getShadow() instanceof final JLabel sdw)
         synchronized (sdw) {
            for (final Entry<T, Pair<Long, Point>> e:allItems.entrySet())
               lpos=calculate(sdw, lpos, e.getKey(), e.getValue());
            final var snapshot=new ArrayList<>(deleteQueue);
            snapshot.sort(Comparator.reverseOrder());
            for (final DelayedPair<T, Pair<Long, Point>> dp:snapshot)
               lpos=calculate(sdw, lpos, dp.o(), dp.p());
         }
      animate();
   }
   /**
    * @param t Element zum Hinzufügen
    */
   public void add(final T t) {
      if (allItems.get(t) instanceof final AnimatedPanel<T>.Pair<Long, Point> e) // Position beibehalten, aber T austauschen
         allItems.put(t, e);
      else
         if (new Pair<>(vWidth / 2L, new Point(hgap + vWidth, vgap)) instanceof final Pair<Long, Point> pair) {
            allItems.put(t, pair);
            SwingUtilities.invokeLater(() -> invalidate());
         }
   }
   /**
    * @param values Füg alle Elemente aus der Collection hinzu
    */
   public void addAll(final Collection<T> values) {
      var changed=false;
      for (final T t:values)
         if (!allItems.containsKey(t)
                  && new Pair<>(vWidth / 2L, new Point(hgap + vWidth, vgap)) instanceof final Pair<Long, Point> pair) {
            allItems.put(t, pair);
            changed=true;
         }
      if (changed)
         SwingUtilities.invokeLater(() -> invalidate());
   }
   /**
    * @return Set mit allen Elementen
    */
   public Set<T> getAll() {
      return Collections.unmodifiableSet(allItems.keySet());
   }
   /**
    * @param t Element zum Entfernen
    */
   public void delete(final T t) {
      if (t instanceof T && allItems.containsKey(t)) {
         deleteQueue.offer(new DelayedPair<>(getMsDelete(), t, allItems.remove(t))); // am aktuellen Punkt starten
         SwingUtilities.invokeLater(() -> invalidate());// Farbe & Posistion hat sich geändert
         if (deleter == null || !deleter.isAlive())
            deleter=Thread.ofVirtual().name(getClass().getSimpleName() + " Deleter").start(() -> {
               try {
                  while (!deleteQueue.isEmpty()) { // halte den Thread am Leben bis alle weg sind
                     final var i=deleteQueue.take();
                     if (selectedItems instanceof final ConcurrentSkipListSet<T> si)
                        si.remove(i.o());
                     SwingUtilities.invokeLater(() -> invalidate());// Objekt wurde entfernt
                  }
               } catch (final InterruptedException _) { /* */ }
            });
      }
   }
   /**
    * Löscht nach und nach alle Elemente aus der Ansicht
    */
   public void deleteAll() {
      for (final T t:getAll())
         delete(t);
   }
   /**
    * Dieses JLabel wird zum Zeichnen verwendet
    *
    * @return Delegat-JLabel
    */
   public JLabel getDelegate() {
      if (delegate == null) {
         delegate=new JLabel("Delegate");         
         delegate.setFont(new Font("Noto Sans", Font.PLAIN, 15));
         delegate.setBorder(new EmptyBorder(0, 5, 0, 5));
         delegate.setOpaque(true);
      }
      return delegate;
   }
   /**
    * @return msAnimation
    */
   public long getMsAnimation() {
      return msAnimation.get();
   }
   /**
    * @return msDelet
    */
   public int getMsDelete() {
      return msDelete;
   }
   /**
    * Dieses JLabel wird zur Größenberechnung im Hintergrund verwendet
    *
    * @return Shadow-JLabel
    */
   public JLabel getShadow() {
      if (shadow == null) {
         shadow=new JLabel(getDelegate().getText());
         shadow.setBorder(getDelegate().getBorder());
         shadow.setFont(getDelegate().getFont());
      }
      return shadow;
   }
   /**
    * @param msAnimation_ Zeit für jeden Bewegungsschtep
    */
   public void setMsAnimation(final int msAnimation_) {
      msAnimation.set(msAnimation_);
   }
   /**
    * @param msDelete_ Zeit nachdem das Objekt verschwindet
    */
   public void setMsDelete(final int msDelete_) {
      msDelete=msDelete_;
   }
   /**
    * Zeichne alle Objekte durch das Delegat an ihrer vorgesehen Position
    */
   @Override
   protected void paintChildren(final Graphics g) {
      if (g instanceof final Graphics2D g2d) {
         final var j=getInsets();
         /// Ebeneänderungen erfordern Neukalkulation
         vWidth=getWidth() - hgap - hgap - j.left - j.right;
         if (oWidth != vWidth)
            recalculateChildren();
         oWidth=vWidth;// nur merken damit wir nicht ständig alles neu berechnen
         vHeight=getHeight() - vgap - vgap + j.top - j.bottom;
         rowHeight=getDelegate().getPreferredSize().height + vgap;
         g2d.translate(hgap + j.left, vgap + j.top);
         for (final Entry<T, Pair<Long, Point>> e:allItems.entrySet())
            paintChild(g2d, e.getKey(), e.getValue(), false); // aktive Elemente
         for (final DelayedPair<T, Pair<Long, Point>> dp:deleteQueue)
            paintChild(g2d, dp.o(), dp.p(), true); // gelöschte Elemente invers darstellen
      }
   }
   @Override
   public void invalidate() {
      oWidth=0; // Ändert die oWidth um ein recalculateChildren() beim neuzeichnen zu erzwingen
      super.invalidate();
      repaint();
   }
   /**
    * Zusammenfassung der Interfaces für animierte Objekte
    */
   public interface AnimatedObject extends hasColors, hasName {/* zusammenfassung von 2 Interfaces */}
   private JLabel getLblNewLabel() {
      if (lblNewLabel == null) {
         lblNewLabel=new JLabel("New label");
         lblNewLabel.setBorder(new EmptyBorder(0, 5, 0, 5));
      }
      return lblNewLabel;
   }
}
