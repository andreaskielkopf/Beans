/**
 *
 */
package de.uhingen.kielkopf.andreas.beans.gui;

import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import javax.swing.JFrame;

/**
 * Positionioere den Frame immer da wo er beim letzten Mal war
 *
 * @author Andreas Kielkopf
 *
 */
public class FrameHelper {
   private static Preferences node;
   private static String      fullName;
   private static String      simpleName;
   private static Path        jarPath;
   private static String      FRAME_X="frame_X", FRAME_Y="frame_Y", FRAME_W="frame_W", FRAME_H="frame_H";
   /**
    * Preferences die gemeinsam genutzt werden dürfen.
    * 
    * Preferences passend zu main-class des programms (Bei Programmende werden sie automatisch gespeichert)
    * 
    * @return node
    */
   static public Preferences getNode() {
      if (node == null)
         node=Preferences.userRoot().node(getFullName().replace('.', '/'));
      return node;
   }
   /**
    * Preferences die gemeinsam genutzt werden dürfen.
    * 
    * Preferences passend zu class des jframes (Bei Programmende werden sie automatisch gespeichert)
    * 
    * @param jframe
    *           der übergeben wurde
    * @return node
    */
   static public Preferences getNode(JFrame jframe) {
      if (node == null && jframe instanceof JFrame jf && !jf.getClass().getSimpleName().equals("JFrame"))
         node=Preferences.userNodeForPackage(jf.getClass());
      return getNode();
   }
   /**
    * @return Name der Main-Klasse
    */
   static public String getFullName() {
      if (fullName == null) {
         final var first=FrameHelper.class.getName().split("\\.")[0] + ".";
         for (final StackTraceElement e:List.of(Thread.currentThread().getStackTrace()))
            if (e.getClassName() instanceof final String s && s.startsWith(first))
               fullName=s;
      }
      return fullName;
   }
   /**
    * @return SimpleName der Main-Klasse
    */
   static public String getSimpleName() {
      if (simpleName == null)
         simpleName=List.of(fullName.split("\\.")).getLast();
      return simpleName;
   }
   /**
    * Setzt vernünftige Werte in die Titelzeile des Frame.
    * 
    * Name der Main-Klasse und Erzeugungsdatum der JAR-Datei (aus einem manifest-Eintrag)
    * 
    * @param jframe
    */
   static public void setTitle(JFrame jframe) {
      if (jframe instanceof JFrame jf)
         jf.setTitle(new StringBuilder(getSimpleName()).append(" ")
                  .append(getDateTime() instanceof final String dt && !dt.isBlank() ? dt : "durch Eclipse gestartet")
                  .toString());
   }
   static private void setHook(JFrame jf) {
      if (node != null)
         jf.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
               try {
                  node.putInt(FRAME_X, jf.getX());
                  node.putInt(FRAME_Y, jf.getY());
                  node.putInt(FRAME_W, jf.getWidth());
                  node.putInt(FRAME_H, jf.getHeight());
                  node.sync();
               } catch (final BackingStoreException _) { /* ignore */ } // super.windowClosing(e);
               jf.dispose();
            }
         });
   }
   /**
    * Sichert den Platz den der Frame zueletzt benutzt hat, und stellt ihn beim Neustart dort wieder hin
    *
    * @param jframe
    *           der in seinem angestammten Platz erscheinen soll
    */
   static public void restorePos(JFrame jframe) {
      if (jframe instanceof JFrame jf) {
         getNode();
         final var x=node.getInt(FRAME_X, jf.getX());
         final var y=node.getInt(FRAME_Y, jf.getY());
         final var w=node.getInt(FRAME_W, jf.getWidth());
         final var h=node.getInt(FRAME_H, jf.getHeight());
         for (final GraphicsDevice gd:GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices()) {
            final Rectangle r1=new Rectangle(x, y, w, h);
            if (gd.getDefaultConfiguration().getBounds().contains(r1))
               jf.setBounds(r1);
            else {
               final Rectangle r0=new Rectangle(x + 2, y, w - 4, h - 2);
               if (gd.getDefaultConfiguration().getBounds().contains(r0))
                  jf.setBounds(r0);
            }
         }
         setHook(jf);
      }
   }
   /**
    * Setzt den Titel, und aktiviert das Speichern der Position
    * 
    * @param jframe
    */
   static public void restore(JFrame jframe) {
      setTitle(jframe);
      restorePos(jframe);
   }
   /**
    * @return teste ob wir aus Eclipse heraus arbeiten
    */
   public static boolean inEclipse() {
      return !(getJarEntry() instanceof JarEntry);
   }
   /**
    * @return DateTime zu der das Programm in die JAR-Datei verpackt wurde
    */
   public static String getDateTime() {
      return getJarEntry() instanceof final JarEntry j ? getDateTime(j.getTimeLocal(), 16) : "";
   }
   private static String getDateTime(LocalDateTime ldt, int n) {
      return ldt.toString().replace('T', ' ').substring(0, n);
   }
   /**
    * Holt den JAR-Entry für die Manifestdatei
    * 
    * @return
    */
   private static JarEntry getJarEntry() {
      if (getJarPath() instanceof final Path jp && jp.toString() instanceof String s
               && (s.endsWith(".jar") | !s.contains(".")))
         try (JarFile f=new JarFile(jp.toFile())) {
            return f.getJarEntry("META-INF/MANIFEST.MF");
         } catch (NullPointerException | IOException e) {
            System.err.println(e);
         }
      return null;
   }
   /**
    * Versucht den Pfad zur JAR-Datei zu ermitteln
    * 
    * @return
    */
   private static Path getJarPath() {
      if (jarPath == null) {
         final var fhc=FrameHelper.class;
         try {
            jarPath=Paths.get(fhc.getProtectionDomain().getCodeSource().getLocation().toURI());
         } catch (NullPointerException | URISyntaxException e) {
            System.err.println(e);
            if (fhc.getResource('/' + fhc.getName().replace('.', '/') + ".class") instanceof final URL url) {
               final var s=url.toString();
               // System.out.println(url);
               // Beispiel: "jar:file:/path/to/app.jar!/com/example/Main.class" oder "file:/.../classes/com/..."
               if (s.startsWith("jar:"))
                  jarPath=Paths.get(URI.create(s.substring(4).split("!")[0]));
               // else
               // if (s.startsWith("file:")) {
               // läuft aus Klassenverzeichnis (IDE); evtl. Pfad zum Klassenordner verwenden
               // }
            }
         }
      }
      return jarPath;
   }
}
